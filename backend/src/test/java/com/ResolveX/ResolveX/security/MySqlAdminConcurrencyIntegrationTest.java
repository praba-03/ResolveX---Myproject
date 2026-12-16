package com.ResolveX.ResolveX.security;

import com.ResolveX.ResolveX.ResolveXApplication;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import com.ResolveX.ResolveX.repository.UserRepository;
import com.ResolveX.ResolveX.service.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.URI;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

@SpringBootTest(classes = ResolveXApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("mysql-concurrency")
@EnabledIfSystemProperty(named = "resolvex.mysql.integration", matches = "true")
class MySqlAdminConcurrencyIntegrationTest {

    private static final String EXPECTED_DATABASE = "resolvex_concurrency_test";
    private static final String TEST_JWT_SECRET = generateTestJwtSecret();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private final List<Long> createdUserIds = new ArrayList<>();

    @DynamicPropertySource
    static void verifyAndConfigureTestDatabase(DynamicPropertyRegistry registry) {
        TestDatabase target = preflightAndPrepareTestDatabase();
        registry.add("spring.datasource.url", target.url()::toString);
        registry.add("spring.datasource.username", target.username()::toString);
        registry.add("spring.datasource.password", target.password()::toString);
        registry.add("JWT_SECRET", () -> TEST_JWT_SECRET);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        registry.add("spring.sql.init.mode", () -> "never");
    }

    @Test
    void concurrentRequestsCannotDisableBothActiveAdministrators() throws Exception {
        String runId = UUID.randomUUID().toString();
        User firstAdmin = createAdmin("mysql-concurrency-" + runId + "-first@example.test");
        User secondAdmin = createAdmin("mysql-concurrency-" + runId + "-second@example.test");
        MySqlLockSqlInspector.reset();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch requestsReady = new CountDownLatch(2);
        CountDownLatch startRequests = new CountDownLatch(1);

        try {
            Future<Integer> disableFirst = executor.submit(() -> {
                requestsReady.countDown();
                awaitStart(startRequests);
                return disable(secondAdmin.getId(), firstAdmin);
            });
            Future<Integer> disableSecond = executor.submit(() -> {
                requestsReady.countDown();
                awaitStart(startRequests);
                return disable(firstAdmin.getId(), secondAdmin);
            });

            assertTrue(requestsReady.await(10, TimeUnit.SECONDS),
                    "Concurrent request workers did not become ready");
            startRequests.countDown();

            List<Integer> statuses = List.of(
                    disableFirst.get(30, TimeUnit.SECONDS),
                    disableSecond.get(30, TimeUnit.SECONDS)
            );
            assertEquals(1, statuses.stream().filter(status -> status == 200).count());
            assertEquals(1, statuses.stream().filter(status -> status == 403).count());
            assertTrue(MySqlLockSqlInspector.wasLockingReadObserved(),
                    "Hibernate did not issue a FOR UPDATE locking read");

            List<User> remainingUsers = userRepository.findAllById(createdUserIds);
            assertEquals(2, remainingUsers.size());
            assertEquals(1, remainingUsers.stream()
                    .filter(user -> user.getRole() == UserRole.ADMIN && user.isEnabled())
                    .count());

            System.out.println(
                    "MySQL concurrency assertion passed: one disable accepted, one rejected, "
                            + "one enabled test administrator remains; Hibernate emitted FOR UPDATE."
            );
        } finally {
            startRequests.countDown();
            executor.shutdownNow();
        }
    }

    @AfterEach
    void removeOnlyUsersCreatedByThisTest() {
        if (createdUserIds.isEmpty()) {
            return;
        }

        userRepository.deleteAllById(createdUserIds);
        userRepository.flush();
        assertTrue(userRepository.findAllById(createdUserIds).isEmpty(),
                "Synthetic test users were not fully cleaned up");
    }

    private User createAdmin(String email) {
        User saved = userRepository.saveAndFlush(new User(
                "Concurrency Test Administrator",
                email,
                passwordEncoder.encode(UUID.randomUUID().toString()),
                UserRole.ADMIN
        ));
        createdUserIds.add(saved.getId());
        return saved;
    }

    private int disable(Long targetId, User actor) throws Exception {
        MockHttpServletRequestBuilder request = patch("/api/users/{id}/status", targetId)
                .header("Authorization", "Bearer " + jwtService.generateToken(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"enabled\":false}");

        return mockMvc.perform(request).andReturn().getResponse().getStatus();
    }

    private static void awaitStart(CountDownLatch startRequests) throws InterruptedException {
        if (!startRequests.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent test start barrier timed out");
        }
    }

    private static TestDatabase preflightAndPrepareTestDatabase() {
        TestDatabase target = new TestDatabase(
                requiredEnvironment("RESOLVEX_MYSQL_TEST_URL"),
                requiredEnvironment("RESOLVEX_MYSQL_TEST_USERNAME"),
                requiredEnvironment("RESOLVEX_MYSQL_TEST_PASSWORD")
        );
        validateTestUrl(target.url());

        try (Connection connection = DriverManager.getConnection(
                target.url(),
                target.username(),
                target.password()
        )) {
            verifyServerIdentity(connection);

            String tableEngine = getUsersTableEngine(connection);
            if (tableEngine != null && !tableEngine.equalsIgnoreCase("InnoDB")) {
                throw new IllegalStateException(
                        "The existing users table is not InnoDB; refusing to write"
                );
            }

            if (tableEngine == null) {
                createUsersTable(connection);
            }

            tableEngine = getUsersTableEngine(connection);
            if (!"InnoDB".equalsIgnoreCase(tableEngine)) {
                throw new IllegalStateException(
                        "The users table engine is not InnoDB; refusing to write"
                );
            }

            verifyUsersTableColumns(connection);
            if (getUserCount(connection) != 0) {
                throw new IllegalStateException(
                        "The isolated test users table is not empty; refusing to write"
                );
            }

            System.out.println(
                    "MySQL preflight passed: database=" + EXPECTED_DATABASE
                            + ", server=8.0.46, endpoint=127.0.0.1:3306, users engine=InnoDB, "
                            + "existing users=0."
            );
            return target;
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Could not verify the isolated MySQL test database; connection details withheld"
            );
        }
    }

    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required test-only environment variable is missing: " + name
            );
        }
        return value;
    }

    private static void validateTestUrl(String jdbcUrl) {
        if (!jdbcUrl.startsWith("jdbc:mysql://")) {
            throw new IllegalArgumentException(
                    "The MySQL integration test requires its dedicated loopback JDBC URL"
            );
        }

        URI uri;
        try {
            uri = URI.create(jdbcUrl.substring("jdbc:".length()));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "The MySQL integration test JDBC URL is malformed"
            );
        }

        if (!"mysql".equalsIgnoreCase(uri.getScheme())
                || !"127.0.0.1".equals(uri.getHost())
                || uri.getPort() != 3306
                || !("/" + EXPECTED_DATABASE).equals(uri.getPath())
                || uri.getRawUserInfo() != null
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new IllegalArgumentException(
                    "The JDBC URL must target only the verified loopback test database"
            );
        }
    }

    private static void verifyServerIdentity(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT DATABASE(), VERSION(), @@port, @@default_storage_engine")) {
            if (!result.next()
                    || !EXPECTED_DATABASE.equals(result.getString(1))
                    || !result.getString(2).startsWith("8.0.46")
                    || result.getInt(3) != 3306
                    || !"InnoDB".equalsIgnoreCase(result.getString(4))) {
                throw new IllegalStateException(
                        "MySQL safety checks failed; refusing to write to the database"
                );
            }
        }
    }

    private static String getUsersTableEngine(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT ENGINE
                FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name = 'users'
                """);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getString(1) : null;
        }
    }

    private static void createUsersTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE users (
                        id BIGINT NOT NULL AUTO_INCREMENT,
                        name VARCHAR(255) NOT NULL,
                        email VARCHAR(255) NOT NULL,
                        password VARCHAR(255) NOT NULL,
                        role VARCHAR(255) NOT NULL,
                        enabled BOOLEAN NOT NULL,
                        created_at DATETIME(6) NOT NULL,
                        PRIMARY KEY (id),
                        UNIQUE KEY uk_users_email (email)
                    ) ENGINE=InnoDB
                    """);
        }
    }

    private static void verifyUsersTableColumns(Connection connection) throws SQLException {
        Set<String> columns = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = 'users'
                """);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                columns.add(result.getString(1).toLowerCase(Locale.ROOT));
            }
        }

        if (!columns.containsAll(Set.of(
                "id", "name", "email", "password", "role", "enabled", "created_at"
        ))) {
            throw new IllegalStateException(
                    "The isolated users table schema is incomplete; refusing to write"
            );
        }
    }

    private static long getUserCount(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM users")) {
            result.next();
            return result.getLong(1);
        }
    }

    private static String generateTestJwtSecret() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    private record TestDatabase(String url, String username, String password) {
    }
}
