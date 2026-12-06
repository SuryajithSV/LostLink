package com.lostlink;

import com.lostlink.model.FoundItem;
import com.lostlink.model.Item;
import com.lostlink.model.LostItem;
import com.lostlink.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 4 Test: Verify Lost and Found Reporting, Database Persistence,
 * Polymorphism (LostItem vs FoundItem), and /items/my-reports query resolution.
 */
@SpringBootTest
public class ItemModuleTest {

    @Autowired
    private LostLinkService lostLinkService;

    private User testStudent;

    @BeforeEach
    void setup() {
        testStudent = lostLinkService.findByEmail("suryajith@lostlink.edu")
                .orElseGet(() -> lostLinkService.registerStudent("Suryajith S V", "suryajith@lostlink.edu", "student123", "CSE", "25CS101", "9876543210"));
    }

    @Test
    @DisplayName("Verify Lost Item Reporting and Database Persistence")
    void testReportLostItem() throws IOException {
        LostItem lost = lostLinkService.reportLostItem(
                testStudent.getUserId(),
                "Sony WH-1000XM4",
                "Black over-ear headphones with small scratch on right earcup",
                "Electronics",
                "Sony",
                "Black",
                "Central Library 2nd Floor",
                LocalDate.now().minusDays(1),
                null
        );

        assertNotNull(lost.getItemId(), "Item should have auto-generated ID");
        assertEquals("LOST", lost.getReportType());
        assertEquals("ACTIVE", lost.getStatus());
        assertFalse(lost.isClaimable()); // Polymorphic check

        // Verify retrieval for /items/my-reports
        List<Item> myReports = lostLinkService.getItemsByUser(testStudent.getUserId());
        assertFalse(myReports.isEmpty());
        assertTrue(myReports.stream().anyMatch(it -> "Sony WH-1000XM4".equals(it.getItemName())));
        assertTrue(myReports.stream().filter(it -> "Sony WH-1000XM4".equals(it.getItemName())).findFirst().get() instanceof LostItem, "Should be hydrated as LostItem");
    }

    @Test
    @DisplayName("Verify Found Item Reporting with Storage Location & Masking")
    void testReportFoundItem() throws IOException {
        FoundItem found = lostLinkService.reportFoundItem(
                testStudent.getUserId(),
                "Casio Scientific Calculator",
                "Casio fx-991EX with serial number SN884192",
                "Electronics",
                "Casio",
                "Black",
                "Tech Park Lab 3",
                LocalDate.now(),
                "Department Office Desk 4",
                null
        );

        assertNotNull(found.getItemId());
        assertEquals("FOUND", found.getReportType());
        assertEquals("ACTIVE", found.getStatus());
        assertTrue(found.isClaimable()); // Polymorphic check

        // Sensitive details masking check
        assertTrue(found.getPublicMaskedDescription().contains("[Identifying marks masked"));
    }

    @Test
    @DisplayName("Verify Item Withdrawal")
    void testWithdrawItem() throws IOException {
        LostItem lost = lostLinkService.reportLostItem(
                testStudent.getUserId(),
                "Blue Water Bottle",
                "Tupperware steel bottle",
                "Bottles & Tumblers",
                "Tupperware",
                "Blue",
                "Canteen",
                LocalDate.now(),
                null
        );

        boolean withdrawn = lostLinkService.withdrawItem(lost.getItemId(), testStudent.getUserId());
        assertTrue(withdrawn);

        Item retrieved = lostLinkService.getItemById(lost.getItemId()).orElseThrow();
        assertEquals("WITHDRAWN", retrieved.getStatus());
    }
}
