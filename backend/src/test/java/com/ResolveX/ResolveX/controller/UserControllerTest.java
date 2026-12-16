package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import com.ResolveX.ResolveX.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private UserController userController;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void clearUsers() {
        userRepository.deleteAll();
    }

    @AfterEach
    void cleanUpUsers() {
        userRepository.deleteAll();
    }

    @Test
    void adminCanDisableAnotherUser() {
        User administrator = createUser("admin@example.test", UserRole.ADMIN);
        User target = createUser("user@example.test", UserRole.USER);

        ResponseEntity<?> response = userController.updateUserStatus(
                target.getId(),
                Map.of("enabled", false),
                authentication(administrator.getEmail())
        );

        assertEquals(200, response.getStatusCode().value());
        assertFalse(userRepository.findById(target.getId()).orElseThrow().isEnabled());
    }

    @Test
    void administratorCannotDisableTheirOwnAccount() {
        User administrator = createUser("admin@example.test", UserRole.ADMIN);

        ResponseEntity<?> response = userController.updateUserStatus(
                administrator.getId(),
                Map.of("enabled", false),
                authentication(administrator.getEmail())
        );

        assertEquals(403, response.getStatusCode().value());
        assertTrue(userRepository.findById(administrator.getId()).orElseThrow().isEnabled());
    }

    @Test
    void lastActiveAdministratorCannotBeDisabled() {
        User administrator = createUser("admin@example.test", UserRole.ADMIN);

        ResponseEntity<?> response = userController.updateUserStatus(
                administrator.getId(),
                Map.of("enabled", false),
                authentication("another-admin@example.test")
        );

        assertEquals(403, response.getStatusCode().value());
        assertTrue(userRepository.findById(administrator.getId()).orElseThrow().isEnabled());
    }

    @Test
    void concurrentAdministratorDisablesCannotDisableAllAdministrators() throws Exception {
        User firstAdmin = createUser("first-admin@example.test", UserRole.ADMIN);
        User secondAdmin = createUser("second-admin@example.test", UserRole.ADMIN);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch requestsReady = new CountDownLatch(2);
        CountDownLatch startRequests = new CountDownLatch(1);

        try {
            List<Future<ResponseEntity<?>>> responses = new TransactionTemplate(transactionManager)
                    .execute(status -> {
                        assertEquals(
                                2,
                                userRepository.findEnabledUsersByRoleForUpdate(UserRole.ADMIN).size()
                        );

                        Future<ResponseEntity<?>> firstRequest = executor.submit(() -> {
                            requestsReady.countDown();
                            awaitLatch(startRequests, "Timed out waiting to start request.");
                            return userController.updateUserStatus(
                                    secondAdmin.getId(),
                                    Map.of("enabled", false),
                                    authentication(firstAdmin.getEmail())
                            );
                        });
                        Future<ResponseEntity<?>> secondRequest = executor.submit(() -> {
                            requestsReady.countDown();
                            awaitLatch(startRequests, "Timed out waiting to start request.");
                            return userController.updateUserStatus(
                                    firstAdmin.getId(),
                                    Map.of("enabled", false),
                                    authentication(secondAdmin.getEmail())
                            );
                        });

                        awaitLatch(requestsReady, "Timed out waiting for disable requests.");
                        startRequests.countDown();
                        LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(200));
                        assertFalse(firstRequest.isDone());
                        assertFalse(secondRequest.isDone());

                        return List.of(firstRequest, secondRequest);
                    });

            List<ResponseEntity<?>> results = List.of(
                    responses.get(0).get(5, TimeUnit.SECONDS),
                    responses.get(1).get(5, TimeUnit.SECONDS)
            );
            assertEquals(1, results.stream()
                    .filter(response -> response.getStatusCode().value() == 200)
                    .count());
            assertEquals(1, results.stream()
                    .filter(response -> response.getStatusCode().value() == 403)
                    .count());
            assertEquals(
                    1,
                    userRepository.findAll().stream()
                            .filter(user -> user.getRole() == UserRole.ADMIN && user.isEnabled())
                            .count()
            );
        } finally {
            startRequests.countDown();
            executor.shutdownNow();
        }
    }

    private User createUser(String email, UserRole role) {
        User user = new User(email, email, "test-password", role);
        return userRepository.saveAndFlush(user);
    }

    private Authentication authentication(String email) {
        return new UsernamePasswordAuthenticationToken(
                email,
                "test",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
    }

    private void awaitLatch(CountDownLatch latch, String failureMessage) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException(failureMessage);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(failureMessage, exception);
        }
    }
}
