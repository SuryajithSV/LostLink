package com.lostlink;

import com.lostlink.model.Claim;
import com.lostlink.model.FoundItem;
import com.lostlink.model.Item;
import com.lostlink.model.LostItem;
import com.lostlink.model.Notification;
import com.lostlink.model.RecoveryHistory;
import com.lostlink.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-To-End System Scenario Test: 1 Admin and 4 Students
 * Students:
 * 1. Suryajith S V (suryajith@lostlink.edu)
 * 2. Sham Nithish (sham@lostlink.edu)
 * 3. Nitin K Y (nitin@lostlink.edu)
 * 4. Rithvic Raj (rithvic@lostlink.edu)
 * Admin:
 * - Campus Administrator (admin@lostlink.edu)
 */
@SpringBootTest
public class EndToEndWorkflowTest {

    @Autowired
    private LostLinkService lostLinkService;

    @Test
    @DisplayName("Verify Complete 1 Admin and 4 Students Workflow Lifecycle")
    void testFourStudentsOneAdminWorkflow() throws IOException {

        // =====================================================================
        // STEP 1: Verify Seeded Accounts (1 Admin + 4 Students)
        // =====================================================================
        User admin = lostLinkService.findByEmail("admin@lostlink.edu")
                .orElseThrow(() -> new AssertionError("Admin account must be seeded"));
        assertEquals("Campus Administrator", admin.getName());
        assertEquals("ROLE_ADMIN", admin.getRole());

        User suryajith = lostLinkService.findByEmail("suryajith@lostlink.edu")
                .orElseGet(() -> lostLinkService.registerStudent("Suryajith S V", "suryajith@lostlink.edu", "student123", "CSE", "25CS101", "9876543210"));
        assertEquals("Suryajith S V", suryajith.getName());

        User sham = lostLinkService.findByEmail("sham@lostlink.edu")
                .orElseGet(() -> lostLinkService.registerStudent("Sham Nithish T", "sham@lostlink.edu", "student123", "CSE", "25011102104", "9876543211"));
        assertTrue(sham.getName().startsWith("Sham Nithish"));

        User nitin = lostLinkService.findByEmail("nitin@lostlink.edu")
                .orElseGet(() -> lostLinkService.registerStudent("Nitin K Y", "nitin@lostlink.edu", "student123", "CSE", "25CS103", "9876543212"));
        assertEquals("Nitin K Y", nitin.getName());

        User rithvic = lostLinkService.findByEmail("rithvic@lostlink.edu")
                .orElseGet(() -> lostLinkService.registerStudent("Rithvic Raj", "rithvic@lostlink.edu", "student123", "CSE", "25CS104", "9876543213"));
        assertEquals("Rithvic Raj", rithvic.getName());

        // =====================================================================
        // STEP 2: Items Reported by Students
        // =====================================================================

        // 1. Suryajith S V reports a lost calculator
        LostItem lostCalc = lostLinkService.reportLostItem(
                suryajith.getUserId(),
                "Casio fx-991CW Calculator",
                "Black scientific calculator with yellow sticker on battery lid",
                "Electronics",
                "Casio",
                "Black",
                "Central Library 2nd Floor",
                LocalDate.now().minusDays(1),
                null
        );
        assertNotNull(lostCalc.getItemId());
        assertEquals("ACTIVE", lostCalc.getStatus());

        // 2. Sham Nithish reports lost wireless earbuds
        LostItem lostBuds = lostLinkService.reportLostItem(
                sham.getUserId(),
                "boAt Airdopes 141 Earbuds",
                "Matte black case, taped stem, serial ending in 419A",
                "Electronics",
                "boAt",
                "Black",
                "Tech Park Lab 2",
                LocalDate.now().minusDays(1),
                null
        );
        assertNotNull(lostBuds.getItemId());
        assertEquals("ACTIVE", lostBuds.getStatus());

        // 3. Nitin K Y reports finding boAt earbuds in Tech Park
        FoundItem foundBuds = lostLinkService.reportFoundItem(
                nitin.getUserId(),
                "boAt Wireless Earbuds Case",
                "Found matte black earbuds near terminal 12 in Tech Park",
                "Electronics",
                "boAt",
                "Black",
                "Tech Park Lab 2",
                LocalDate.now(),
                "Tech Park Security Desk",
                null
        );
        assertNotNull(foundBuds.getItemId());
        assertEquals("ACTIVE", foundBuds.getStatus());
        assertTrue(foundBuds.isClaimable());

        // 4. Rithvic Raj reports finding a Casio calculator in Library
        FoundItem foundCalc = lostLinkService.reportFoundItem(
                rithvic.getUserId(),
                "Casio Scientific Calculator",
                "Casio fx-991CW calculator found near study cubicle 8",
                "Electronics",
                "Casio",
                "Black",
                "Central Library 2nd Floor",
                LocalDate.now(),
                "Library Help Desk",
                null
        );
        assertNotNull(foundCalc.getItemId());
        assertEquals("ACTIVE", foundCalc.getStatus());
        assertTrue(foundCalc.isClaimable());

        // =====================================================================
        // STEP 3: Claims Submitted across Students (Module 2 Collections Queue)
        // =====================================================================

        // Sham Nithish claims Nitin K Y's found earbuds
        Claim claim1 = lostLinkService.submitClaim(
                sham.getUserId(),
                foundBuds.getItemId(),
                "The charging case has taped stem and serial ending in 419A."
        );
        assertNotNull(claim1.getClaimId());
        assertEquals("PENDING", claim1.getStatus());

        // Suryajith S V claims Rithvic Raj's found calculator
        Claim claim2 = lostLinkService.submitClaim(
                suryajith.getUserId(),
                foundCalc.getItemId(),
                "Yellow inspection sticker on back cover with roll number 25CS101 faintly inscribed."
        );
        assertNotNull(claim2.getClaimId());
        assertEquals("PENDING", claim2.getStatus());

        // Verify FIFO Claims Queue (LinkedList) contains both pending claims
        List<Claim> pendingQueue = lostLinkService.getPendingClaimsQueue();
        assertTrue(pendingQueue.size() >= 2, "FIFO queue must hold both claims");
        assertTrue(pendingQueue.stream().anyMatch(c -> c.getClaimId().equals(claim1.getClaimId())));
        assertTrue(pendingQueue.stream().anyMatch(c -> c.getClaimId().equals(claim2.getClaimId())));

        // =====================================================================
        // STEP 4: Admin Approvals & Atomic Transactions (@Transactional)
        // =====================================================================

        // Admin approves Sham's claim
        lostLinkService.approveClaim(
                claim1.getClaimId(),
                admin.getUserId(),
                "Verified serial number 419A matches Sham's warranty registration."
        );

        Item recoveredBuds = lostLinkService.getItemById(foundBuds.getItemId()).orElseThrow();
        assertEquals("RECOVERED", recoveredBuds.getStatus());

        // Admin approves Suryajith's claim
        lostLinkService.approveClaim(
                claim2.getClaimId(),
                admin.getUserId(),
                "Verified yellow sticker and student roll number 25CS101 on back panel."
        );

        Item recoveredCalc = lostLinkService.getItemById(foundCalc.getItemId()).orElseThrow();
        assertEquals("RECOVERED", recoveredCalc.getStatus());

        // =====================================================================
        // STEP 5: Verify Notifications & Recovery History
        // =====================================================================

        // Sham received approval notification
        List<Notification> shamNotifs = lostLinkService.getNotificationsForUser(sham.getUserId());
        assertTrue(shamNotifs.stream().anyMatch(n -> n.getMessage().contains("APPROVED")));

        // Nitin received claim notification for his found item
        List<Notification> nitinNotifs = lostLinkService.getNotificationsForUser(nitin.getUserId());
        assertTrue(nitinNotifs.stream().anyMatch(n -> n.getMessage().contains("claim")));

        // Suryajith received approval notification
        List<Notification> suryajithNotifs = lostLinkService.getNotificationsForUser(suryajith.getUserId());
        assertTrue(suryajithNotifs.stream().anyMatch(n -> n.getMessage().contains("APPROVED")));

        // Rithvic received claim notification for his found item
        List<Notification> rithvicNotifs = lostLinkService.getNotificationsForUser(rithvic.getUserId());
        assertTrue(rithvicNotifs.stream().anyMatch(n -> n.getMessage().contains("claim")));

        // Recovery history contains both approved handovers
        List<RecoveryHistory> history = lostLinkService.getRecoveryHistory();
        assertTrue(history.stream().anyMatch(rh -> rh.getItemId().equals(foundBuds.getItemId())));
        assertTrue(history.stream().anyMatch(rh -> rh.getItemId().equals(foundCalc.getItemId())));

        // =====================================================================
        // STEP 6: Verify Collections & Sorting (Module 2)
        // =====================================================================

        // 1. Comparable: natural chronological sort
        List<Item> itemsToSort = new ArrayList<>(List.of(lostCalc, lostBuds, foundBuds, foundCalc));
        Collections.sort(itemsToSort);
        assertNotNull(itemsToSort.get(0));

        // 2. Comparator: alphabetical sort by item name
        itemsToSort.sort(Item.BY_NAME);
        assertEquals("boAt Airdopes 141 Earbuds", itemsToSort.get(0).getItemName());

        // 3. HashMap: category frequency analytics
        Map<String, Object> summary = lostLinkService.getDashboardStatistics();
        assertNotNull(summary);
        assertTrue(summary.containsKey("categoryDistribution"));
    }
}
