package com.lostlink;

import com.lostlink.model.Admin;
import com.lostlink.model.Student;
import com.lostlink.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 3 Test: Verify Java OOP Models, Inheritance, Encapsulation,
 * BCrypt Hashing, and User Registration via LostLinkService.
 */
@SpringBootTest
public class AuthModuleTest {

    @Autowired
    private LostLinkService lostLinkService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<String> createdTestEmails = new ArrayList<>();

    @AfterEach
    void cleanupTestUsers() {
        for (String email : createdTestEmails) {
            jdbcTemplate.update("DELETE FROM users WHERE email = ?", email);
        }
        createdTestEmails.clear();
    }

    @Test
    @DisplayName("Verify OOP Inheritance and Subclass Polymorphism")
    void testOopInheritanceAndPolymorphism() {
        User student = new Student();
        User admin = new Admin();

        // Polymorphic method calls
        assertEquals("/dashboard", student.getDashboardRedirect());
        assertEquals("/admin", admin.getDashboardRedirect());

        assertTrue(student.isStudent());
        assertFalse(student.isAdmin());

        assertTrue(admin.isAdmin());
        assertFalse(admin.isStudent());
    }

    @Test
    @DisplayName("Verify Student Registration and Password Hashing")
    void testStudentRegistration() {
        String testEmail = "testuser_" + System.currentTimeMillis() + "@lostlink.edu";
        createdTestEmails.add(testEmail);

        User registered = lostLinkService.registerStudent(
                "Test Student",
                testEmail,
                "secret123",
                "CSE",
                "CS2026",
                "9998887770"
        );

        assertNotNull(registered.getUserId(), "Registered user must have generated primary key ID");
        assertEquals("ROLE_STUDENT", registered.getRole());

        // Password should be hashed with BCrypt, not plain text
        assertNotEquals("secret123", registered.getPasswordHash());
        assertTrue(passwordEncoder.matches("secret123", registered.getPasswordHash()));

        // Query by email
        Optional<User> found = lostLinkService.findByEmail(testEmail);
        assertTrue(found.isPresent());
        assertEquals("Test Student", found.get().getName());
    }

    @Test
    @DisplayName("Verify Duplicate Email Prevention")
    void testDuplicateEmailPrevention() {
        String testEmail = "dup_" + System.currentTimeMillis() + "@lostlink.edu";
        createdTestEmails.add(testEmail);

        lostLinkService.registerStudent("User One", testEmail, "pass1", "ECE", "EC01", "1234567890");

        // Attempting second registration with identical email must throw IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> {
            lostLinkService.registerStudent("User Two", testEmail, "pass2", "ECE", "EC02", "1234567890");
        });
    }
}
