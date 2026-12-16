package com.ResolveX.ResolveX.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@EnabledIfSystemProperty(named = "resolvex.mysql.account.reset", matches = "true")
class MySqlTestAccountResetIntegrationTest {

    private static final String JDBC_URL =
            "jdbc:mysql://127.0.0.1:3306/resolvex_concurrency_test";
    private static final String DATABASE = "resolvex_concurrency_test";
    private static final String TEST_USER = "resolvex_test";
    private static final List<String> TEST_HOSTS = List.of("127.0.0.1", "localhost");
    private static final Set<String> MINIMUM_SCHEMA_PRIVILEGES =
            Set.of("SELECT", "INSERT", "UPDATE", "DELETE", "CREATE");

    @Test
    void resetsOnlyDedicatedTestAccountsAndVerifiesJdbcAuthentication() {
        StageTracker stage = new StageTracker("environment validation");
        List<String> completedMutations = new ArrayList<>();
        boolean mutationStarted = false;
        String adminUsername = requiredEnvironment("RESOLVEX_MYSQL_ADMIN_USERNAME");
        String adminPassword = requiredEnvironment("RESOLVEX_MYSQL_ADMIN_PASSWORD");
        String testPassword = requiredEnvironment("RESOLVEX_MYSQL_TEST_PASSWORD");
        validateTestPassword(testPassword);

        try {
            stage.current = "admin JDBC connection";
            try (Connection adminConnection =
                         DriverManager.getConnection(JDBC_URL, adminUsername, adminPassword)) {
                stage.current = "server identity verification";
                String expectedServerUuid = verifyServerIdentity(adminConnection);

                stage.current = "pre-change account and privilege inspection";
                inspectAccountsAndPrivilegeScopes(adminConnection, stage);

                System.out.println(
                        "Pre-change account inspection passed: both localhost host entries are "
                                + "caching_sha2_password, unlocked, have no global or out-of-scope "
                                + "grants, roles, or proxy privileges."
                );

                for (int index = 0; index < TEST_HOSTS.size(); index++) {
                    String host = TEST_HOSTS.get(index);
                    String accountNumber = Integer.toString(index + 1);

                    mutationStarted = true;
                    stage.current = "REVOKE for test account " + accountNumber;
                    revokePrivileges(adminConnection, host);
                    completedMutations.add("REVOKE account " + accountNumber);

                    stage.current = "GRANT for test account " + accountNumber;
                    grantMinimumPrivileges(adminConnection, host);
                    completedMutations.add("GRANT account " + accountNumber);
                }

                for (int index = 0; index < TEST_HOSTS.size(); index++) {
                    stage.current = "ALTER USER for test account " + (index + 1);
                    alterAccountPassword(
                            adminConnection, TEST_HOSTS.get(index), testPassword
                    );
                    completedMutations.add("ALTER USER account " + (index + 1));
                }

                stage.current = "post-change privilege verification";
                verifyMinimumPrivileges(adminConnection, stage);

                for (int index = 0; index < TEST_HOSTS.size(); index++) {
                    stage.current = "test-user JDBC authentication for account " + (index + 1);
                    verifyJdbcAuthentication(
                            TEST_HOSTS.get(index), testPassword, expectedServerUuid
                    );
                }

                System.out.println(
                        "JDBC authentication verified independently for both test-account host "
                                + "entries; grants are limited to SELECT, INSERT, UPDATE, DELETE, "
                                + "CREATE on the disposable schema."
                );

                stage.current = "admin JDBC connection close";
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "MySQL account reset failed during stage [" + stage.current + "]"
                            + " (SQLState=" + safeSqlState(exception.getSQLState())
                            + ", vendorCode=" + exception.getErrorCode()
                            + "); connection details withheld. "
                            + mutationFailureSummary(mutationStarted, completedMutations)
            );
        } catch (IllegalStateException exception) {
            throw new IllegalStateException(
                    "MySQL account reset stopped during stage [" + stage.current
                            + "]; safety or verification check failed: "
                            + exception.getMessage() + ". "
                            + mutationFailureSummary(mutationStarted, completedMutations)
            );
        }
    }

    private static List<TestAccount> inspectAccountsAndPrivilegeScopes(
            Connection connection,
            StageTracker stage
    ) throws SQLException {
        List<TestAccount> accounts = new ArrayList<>();
        stage.current = "pre-change mysql.user account inspection";
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT User, Host, plugin, account_locked
                FROM mysql.user
                WHERE User = ?
                ORDER BY Host
                """)) {
            statement.setString(1, TEST_USER);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    accounts.add(new TestAccount(
                            result.getString("Host"),
                            result.getString("plugin"),
                            "Y".equalsIgnoreCase(result.getString("account_locked"))
                    ));
                }
            }
        }

        Set<String> actualHosts = new HashSet<>();
        for (TestAccount account : accounts) {
            actualHosts.add(account.host().toLowerCase(Locale.ROOT));
            stage.current = "pre-change mysql.user plugin and lock validation";
            if (!"caching_sha2_password".equals(account.plugin()) || account.locked()) {
                throw new IllegalStateException(
                        "A test account plugin or lock state changed; refusing to alter accounts"
                );
            }
            verifyNoOutOfScopePrivileges(connection, account.host(), stage, "pre-change");
        }

        Set<String> expectedHosts = Set.of("localhost", "127.0.0.1");
        stage.current = "pre-change mysql.user host validation";
        if (!actualHosts.equals(expectedHosts)) {
            throw new IllegalStateException(
                    "Test account host definitions changed; refusing to alter accounts"
            );
        }
        return List.copyOf(accounts);
    }

    private static void verifyNoOutOfScopePrivileges(
            Connection connection,
            String host,
            StageTracker stage,
            String phase
    ) throws SQLException {
        String grantee = "'" + TEST_USER + "'@'" + host + "'";
        if (countAtStage(connection, """
                SELECT COUNT(*)
                FROM information_schema.user_privileges
                WHERE GRANTEE = ? AND PRIVILEGE_TYPE <> 'USAGE'
                """, stage, phase + " information_schema.user_privileges global privileges",
                grantee) != 0
                || countAtStage(connection, """
                SELECT COUNT(*)
                FROM information_schema.schema_privileges
                WHERE GRANTEE = ? AND TABLE_SCHEMA <> ?
                """, stage, phase + " information_schema.schema_privileges out-of-scope grants",
                grantee, DATABASE) != 0
                || countAtStage(connection, """
                SELECT COUNT(*)
                FROM information_schema.table_privileges
                WHERE GRANTEE = ?
                """, stage, phase + " information_schema.table_privileges",
                grantee) != 0
                || countAtStage(connection, """
                SELECT COUNT(*)
                FROM information_schema.column_privileges
                WHERE GRANTEE = ?
                """, stage, phase + " information_schema.column_privileges",
                grantee) != 0
                || countAtStage(connection, """
                SELECT COUNT(*)
                FROM mysql.procs_priv
                WHERE User = ? AND Host = ?
                """, stage, phase + " mysql.procs_priv routine privileges",
                TEST_USER, host) != 0
                || countAtStage(connection, """
                SELECT COUNT(*)
                FROM mysql.role_edges
                WHERE TO_USER = ? AND TO_HOST = ?
                """, stage, phase + " mysql.role_edges",
                TEST_USER, host) != 0
                || countAtStage(connection, """
                SELECT COUNT(*)
                FROM mysql.proxies_priv
                WHERE User = ? AND Host = ?
                """, stage, phase + " mysql.proxies_priv",
                TEST_USER, host) != 0) {
            throw new IllegalStateException(
                    "A test account has privileges outside the permitted scope; refusing changes"
            );
        }
    }

    private static void revokePrivileges(Connection connection, String host)
            throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(
                    "REVOKE ALL PRIVILEGES, GRANT OPTION ON " + DATABASE
                            + ".* FROM " + accountIdentifier(host)
            );
        }
    }

    private static void grantMinimumPrivileges(Connection connection, String host)
            throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(
                    "GRANT SELECT, INSERT, UPDATE, DELETE, CREATE ON "
                            + DATABASE + ".* TO " + accountIdentifier(host)
            );
        }
    }

    private static void alterAccountPassword(
            Connection connection,
            String host,
            String password
    ) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(
                    "ALTER USER " + accountIdentifier(host)
                            + " IDENTIFIED BY '" + password + "'"
            );
        }
    }

    private static void verifyMinimumPrivileges(
            Connection connection,
            StageTracker stage
    ) throws SQLException {
        for (String host : TEST_HOSTS) {
            String grantee = "'" + TEST_USER + "'@'" + host + "'";
            verifyNoOutOfScopePrivileges(connection, host, stage, "post-change");

            Set<String> privileges = new HashSet<>();
            stage.current = "post-change information_schema.schema_privileges exact-set verification";
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT PRIVILEGE_TYPE
                    FROM information_schema.schema_privileges
                    WHERE GRANTEE = ? AND TABLE_SCHEMA = ?
                    """)) {
                statement.setString(1, grantee);
                statement.setString(2, DATABASE);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        privileges.add(result.getString(1).toUpperCase(Locale.ROOT));
                    }
                }
            }

            if (!privileges.equals(MINIMUM_SCHEMA_PRIVILEGES)) {
                throw new IllegalStateException(
                        "The test account privileges do not match the required minimum"
                );
            }
        }
    }

    private static void verifyJdbcAuthentication(
            String host,
            String password,
            String expectedServerUuid
    ) throws SQLException {
        String jdbcUrl = "jdbc:mysql://" + host + ":3306/" + DATABASE;
        try (Connection testConnection =
                     DriverManager.getConnection(jdbcUrl, TEST_USER, password);
             Statement statement = testConnection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT DATABASE(), VERSION(), @@port, CURRENT_USER(), @@server_uuid")) {
            if (!result.next()
                    || !DATABASE.equals(result.getString(1))
                    || !result.getString(2).startsWith("8.0.46")
                    || result.getInt(3) != 3306
                    || !expectedServerUuid.equals(result.getString(5))) {
                throw new IllegalStateException(
                        "The test account did not connect to the expected MySQL target"
                );
            }

            String currentUser = result.getString(4).replace("'", "");
            if (!(TEST_USER + "@" + host).equals(currentUser)) {
                throw new IllegalStateException(
                        "MySQL did not authenticate the expected host-specific test account"
                );
            }
        }
    }

    private static String verifyServerIdentity(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                     SELECT DATABASE(), VERSION(), @@port, @@skip_name_resolve,
                            @@default_storage_engine, @@server_uuid
                     """)) {
            if (!result.next()
                    || !DATABASE.equals(result.getString(1))
                    || !result.getString(2).startsWith("8.0.46")
                    || result.getInt(3) != 3306
                    || result.getInt(4) != 0
                    || !"InnoDB".equalsIgnoreCase(result.getString(5))) {
                throw new IllegalStateException(
                        "MySQL target safety checks failed; refusing to alter accounts"
                );
            }
            return result.getString(6);
        }
    }

    private static long countAtStage(
            Connection connection,
            String sql,
            StageTracker stage,
            String stageName,
            String... values
    ) throws SQLException {
        stage.current = stageName;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < values.length; index++) {
                statement.setString(index + 1, values[index]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    private static String accountIdentifier(String host) {
        return "'" + TEST_USER + "'@'" + host + "'";
    }

    private static void validateTestPassword(String password) {
        if (!password.matches("[A-Za-z0-9_-]{32,128}")) {
            throw new IllegalArgumentException(
                    "Use a newly generated password of 32-128 letters, digits, hyphens, or underscores"
            );
        }
    }

    private static String safeSqlState(String sqlState) {
        return sqlState != null && sqlState.matches("[A-Z0-9]{5}")
                ? sqlState
                : "unknown";
    }

    private static String mutationFailureSummary(
            boolean mutationStarted,
            List<String> completedMutations
    ) {
        if (!mutationStarted) {
            return "No reset mutations were started.";
        }

        String completed = completedMutations.isEmpty()
                ? "none confirmed complete"
                : String.join(", ", completedMutations);
        return "Reset state may be partial; completed statements: " + completed
                + ". The operation at the failing stage may also have applied. "
                + "Inspect account state read-only before any rerun; no automatic retry was made.";
    }

    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required local-only variable is missing: " + name
            );
        }
        return value;
    }

    private record TestAccount(String host, String plugin, boolean locked) {
    }

    private static final class StageTracker {
        private String current;

        private StageTracker(String initialStage) {
            current = initialStage;
        }
    }
}
