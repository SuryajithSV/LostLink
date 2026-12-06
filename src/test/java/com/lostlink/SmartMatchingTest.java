package com.lostlink;

import com.lostlink.model.Claim;
import com.lostlink.model.FoundItem;
import com.lostlink.model.LostItem;
import com.lostlink.model.Match;
import com.lostlink.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the Smart Matching Engine scoring, automatic DB match persistence,
 * duplicate claim guard, and linked match/lost-item recovery on claim approval.
 */
@SpringBootTest
public class SmartMatchingTest {

    @Autowired
    private LostLinkService lostLinkService;

    @Test
    @DisplayName("Verify Weighted Smart Matching Algorithm Scoring")
    void testSmartMatchingEngineScoring() {
        LostItem lost = new LostItem();
        lost.setItemName("Casio fx-991CW Calculator");
        lost.setCategory("Electronics");
        lost.setBrand("Casio");
        lost.setColour("Black");
        lost.setLocation("Central Library 2nd Floor");
        lost.setReportDate(LocalDate.now().minusDays(1));
        lost.setDescription("Black scientific calculator with yellow sticker");

        FoundItem strongFound = new FoundItem();
        strongFound.setItemName("Casio fx-991CW Calculator");
        strongFound.setCategory("Electronics");
        strongFound.setBrand("Casio");
        strongFound.setColour("Black");
        strongFound.setLocation("Central Library 2nd Floor");
        strongFound.setReportDate(LocalDate.now());
        strongFound.setDescription("Found black scientific calculator on library desk");

        SmartMatchingEngine.MatchResult strongResult = SmartMatchingEngine.evaluateMatch(lost, strongFound);
        assertTrue(strongResult.score() >= 85, "Strong match should score >= 85, got: " + strongResult.score());
        assertFalse(strongResult.reasons().isEmpty());

        FoundItem unrelated = new FoundItem();
        unrelated.setItemName("Red Umbrella");
        unrelated.setCategory("Clothing & Accessories");
        unrelated.setBrand("Puma");
        unrelated.setColour("Red");
        unrelated.setLocation("Sports Complex");
        unrelated.setReportDate(LocalDate.now());
        unrelated.setDescription("Foldable red umbrella near bleachers");

        SmartMatchingEngine.MatchResult lowResult = SmartMatchingEngine.evaluateMatch(lost, unrelated);
        assertTrue(lowResult.score() < SmartMatchingEngine.MIN_MATCH_THRESHOLD,
                "Unrelated item should score below threshold, got: " + lowResult.score());
    }

    @Test
    @DisplayName("Verify Auto-Match Persistence, Duplicate Claim Guard, and Linked Recovery")
    void testAutoMatchClaimAndApproval() throws IOException {
        User suryajith = lostLinkService.findByEmail("suryajith@lostlink.edu").orElseThrow();
        User nitin = lostLinkService.findByEmail("nitin@lostlink.edu").orElseThrow();
        User admin = lostLinkService.findByEmail("admin@lostlink.edu").orElseThrow();

        LostItem lost = lostLinkService.reportLostItem(
                suryajith.getUserId(),
                "Dell 65W USB-C Adapter",
                "Black Dell laptop power adapter lost near seminar hall podium",
                "Electronics",
                "Dell",
                "Black",
                "Tech Park Seminar Hall",
                LocalDate.now().minusDays(1),
                null
        );

        FoundItem found = lostLinkService.reportFoundItem(
                nitin.getUserId(),
                "Dell 65W USB-C Laptop Adapter",
                "Black Dell Type-C charger left near seminar hall podium",
                "Electronics",
                "Dell",
                "Black",
                "Tech Park Seminar Hall",
                LocalDate.now(),
                "Tech Park Security Counter",
                null
        );

        List<Match> matches = lostLinkService.getMatchesForStudent(suryajith.getUserId());
        Match matched = matches.stream()
                .filter(m -> m.getLostItemId().equals(lost.getItemId()) && m.getFoundItemId().equals(found.getItemId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Smart match should be persisted automatically"));

        assertTrue(matched.getMatchScore() >= 75);

        Claim claim = lostLinkService.submitClaim(
                suryajith.getUserId(),
                found.getItemId(),
                matched.getMatchId(),
                "Has white Velcro cable strap and faint SP initials"
        );
        assertNotNull(claim.getClaimId());

        // Duplicate pending claim guard
        assertThrows(IllegalStateException.class, () ->
                lostLinkService.submitClaim(suryajith.getUserId(), found.getItemId(), matched.getMatchId(), "Duplicate"));

        // Approve claim and verify both lost and found items become RECOVERED
        lostLinkService.approveClaim(claim.getClaimId(), admin.getUserId(), "Verified strap and initials");

        assertEquals("RECOVERED", lostLinkService.getItemById(found.getItemId()).orElseThrow().getStatus());
        assertEquals("RECOVERED", lostLinkService.getItemById(lost.getItemId()).orElseThrow().getStatus());

        // Attempting to reject or re-approve an already finalized claim must fail
        assertThrows(IllegalStateException.class, () ->
                lostLinkService.rejectClaim(claim.getClaimId(), admin.getUserId(), "Late rejection attempt"));
        assertEquals("RECOVERED", lostLinkService.getItemById(found.getItemId()).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("Verify PENDING-Only Claim Transition Guard on Reject -> Approve")
    void testRejectThenApproveBlocked() throws IOException {
        User sham = lostLinkService.findByEmail("sham@lostlink.edu").orElseThrow();
        User nitin = lostLinkService.findByEmail("nitin@lostlink.edu").orElseThrow();
        User admin = lostLinkService.findByEmail("admin@lostlink.edu").orElseThrow();

        FoundItem found = lostLinkService.reportFoundItem(
                nitin.getUserId(),
                "HP Laptop Charger",
                "Black HP 45W adapter found in Lab 1",
                "Electronics",
                "HP",
                "Black",
                "Tech Park Lab 1",
                LocalDate.now(),
                "Tech Park Security Desk",
                null
        );

        Claim claim = lostLinkService.submitClaim(sham.getUserId(), found.getItemId(), "Guessing maybe mine");
        lostLinkService.rejectClaim(claim.getClaimId(), admin.getUserId(), "Proof insufficient");

        assertThrows(IllegalStateException.class, () ->
                lostLinkService.approveClaim(claim.getClaimId(), admin.getUserId(), "Cannot approve rejected claim"));
        assertEquals("ACTIVE", lostLinkService.getItemById(found.getItemId()).orElseThrow().getStatus());
    }
}
