package com.lostlink;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 2 Test: Verify JDBC Connectivity and Database Initialization.
 */
@SpringBootTest
public class DatabaseConnectionTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Verify MySQL JDBC Connection and Tables")
    void testJdbcConnectionAndTables() {
        assertNotNull(jdbcTemplate, "JdbcTemplate should be autowired and ready");

        // Verify connection with simple aggregate query
        Integer userCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
        assertNotNull(userCount, "User table should exist and query should succeed");

        Integer itemCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM items", Integer.class);
        assertNotNull(itemCount, "Items table should exist and query should succeed");

        assertTrue(userCount >= 0);
        assertTrue(itemCount >= 0);
    }
}

