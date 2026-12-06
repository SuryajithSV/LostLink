package com.lostlink;

import com.lostlink.config.CustomUserDetails;
import com.lostlink.model.Claim;
import com.lostlink.model.Item;
import com.lostlink.model.Match;
import com.lostlink.model.Notification;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * =========================================================================
 * LOSTLINK CONSOLIDATED WEB CONTROLLER (25CS2831 Java Programming Lab)
 * =========================================================================
 * Consolidates all web routes and Thymeleaf template view-models into a
 * single, clean, easy-to-explain controller.
 * 
 * Demonstrates:
 * - Module 3: Spring Boot Web MVC (@Controller, @GetMapping, @PostMapping, Model)
 * - Module 2: Collections Sorting (Comparable vs Comparator in /items/browse)
 */
@Controller
public class LostLinkController {

    private final LostLinkService lostLinkService;
    private final Environment environment;

    @Autowired
    public LostLinkController(LostLinkService lostLinkService, Environment environment) {
        this.lostLinkService = lostLinkService;
        this.environment = environment;
    }

    /**
     * Populate live sidebar badges (unread notifications & smart match counts) across all views.
     */
    @ModelAttribute
    public void populateGlobalBadges(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        if (userDetails != null && !"ROLE_ADMIN".equalsIgnoreCase(userDetails.getRole())) {
            model.addAttribute("unreadNotifs", lostLinkService.getUnreadCount(userDetails.getUserId()));
            model.addAttribute("suggestedMatchCount", lostLinkService.getSuggestedMatchCount(userDetails.getUserId()));
        }
    }

    // =========================================================================
    // 1. HOME & AUTHENTICATION ROUTES
    // =========================================================================

    @GetMapping("/health")
    @ResponseBody
    public Map<String, Object> healthCheck() {
        long users = lostLinkService.countUsers();
        return Map.of("status", "UP", "service", "LostLink", "registeredUsers", users);
    }

    @GetMapping("/favicon.ico")
    @ResponseBody
    public org.springframework.http.ResponseEntity<Void> favicon() {
        return org.springframework.http.ResponseEntity.noContent().build();
    }

    @GetMapping("/")
    public String index(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated() && !authentication.getPrincipal().equals("anonymousUser")) {
            return "redirect:/dashboard";
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String showLoginForm(@RequestParam(value = "error", required = false) String error,
                                @RequestParam(value = "logout", required = false) String logout,
                                @RequestParam(value = "registered", required = false) String registered,
                                Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid campus credentials. Please check email and password.");
        }
        if (logout != null) {
            model.addAttribute("successMessage", "You have been safely logged out.");
        }
        if (registered != null) {
            model.addAttribute("successMessage", "Account created successfully! Please sign in.");
        }
        model.addAttribute("demoMode", environment.acceptsProfiles(Profiles.of("demo")));
        return "login";
    }

    @GetMapping("/register")
    public String showRegisterForm() {
        return "register";
    }

    @PostMapping("/register")
    public String handleRegister(@RequestParam("name") String name,
                                 @RequestParam("email") String email,
                                 @RequestParam("password") String password,
                                 @RequestParam(value = "department", required = false) String department,
                                 @RequestParam(value = "rollNumber", required = false) String rollNumber,
                                 @RequestParam(value = "phone", required = false) String phone,
                                 Model model) {
        try {
            lostLinkService.registerStudent(name, email, password, department, rollNumber, phone);
            return "redirect:/login?registered=true";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            model.addAttribute("department", department);
            model.addAttribute("rollNumber", rollNumber);
            model.addAttribute("phone", phone);
            return "register";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Registration failed: " + e.getMessage());
            return "register";
        }
    }

    // =========================================================================
    // 2. DASHBOARDS (Student & Admin)
    // =========================================================================

    @GetMapping("/dashboard")
    public String showStudentDashboard(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        if (userDetails == null) return "redirect:/login";
        if ("ROLE_ADMIN".equalsIgnoreCase(userDetails.getRole())) return "redirect:/admin";

        Integer userId = userDetails.getUserId();
        List<Item> myReports = lostLinkService.getItemsByUser(userId);
        List<Claim> myClaims = lostLinkService.getClaimsByStudent(userId);
        List<Match> myMatches = lostLinkService.getMatchesForStudent(userId);
        int unreadNotifs = lostLinkService.getUnreadCount(userId);

        long activeLost = myReports.stream().filter(i -> "LOST".equalsIgnoreCase(i.getReportType()) && "ACTIVE".equalsIgnoreCase(i.getStatus())).count();
        long activeFound = myReports.stream().filter(i -> "FOUND".equalsIgnoreCase(i.getReportType()) && "ACTIVE".equalsIgnoreCase(i.getStatus())).count();
        long recovered = myReports.stream().filter(i -> "RECOVERED".equalsIgnoreCase(i.getStatus())).count();

        model.addAttribute("user", userDetails);
        model.addAttribute("myReports", myReports);
        model.addAttribute("myClaims", myClaims);
        model.addAttribute("myMatches", myMatches);
        model.addAttribute("unreadNotifs", unreadNotifs);
        model.addAttribute("activeLost", activeLost);
        model.addAttribute("activeFound", activeFound);
        model.addAttribute("totalClaims", myClaims.size());
        model.addAttribute("recovered", recovered);
        return "dashboard";
    }

    @GetMapping("/admin")
    public String adminDashboard(@AuthenticationPrincipal CustomUserDetails userDetails,
                                 @RequestParam(value = "action", required = false) String action,
                                 @RequestParam(value = "error", required = false) String error,
                                 Model model) {
        Map<String, Object> stats = lostLinkService.getDashboardStatistics();

        if ("approved".equalsIgnoreCase(action)) {
            model.addAttribute("successMessage", "Claim approved successfully! Item marked RECOVERED and pickup pass sent to claimant.");
        } else if ("rejected".equalsIgnoreCase(action)) {
            model.addAttribute("successMessage", "Claim rejected. Claimant has been notified with review feedback.");
        } else if ("scanned".equalsIgnoreCase(action)) {
            model.addAttribute("successMessage", "Smart Matching Engine scan completed across all active campus items.");
        } else if ("deleted".equalsIgnoreCase(action)) {
            model.addAttribute("successMessage", "Report removed by campus administrator.");
        }
        if (error != null && !error.isBlank()) {
            model.addAttribute("errorMessage", error);
        }

        model.addAttribute("user", userDetails);
        model.addAttribute("stats", stats);
        model.addAttribute("pendingClaims", lostLinkService.getPendingClaimsQueue());
        model.addAttribute("allReports", lostLinkService.getAllReports());
        model.addAttribute("allMatches", lostLinkService.getAllMatches());
        model.addAttribute("allUsers", lostLinkService.getAllUsers());
        model.addAttribute("recoveryHistory", lostLinkService.getRecoveryHistory());
        return "admin";
    }

    @PostMapping("/admin/run-matching")
    public String adminRunMatching() {
        lostLinkService.runGlobalMatchingScan(true);
        return "redirect:/admin?action=scanned";
    }

    @PostMapping("/admin/items/delete/{id}")
    public String adminDeleteItem(@PathVariable("id") Integer itemId) {
        lostLinkService.deleteItemByAdmin(itemId);
        return "redirect:/admin?action=deleted";
    }

    @PostMapping("/admin/claims/approve")
    public String approveClaim(@RequestParam("claimId") Integer claimId,
                               @RequestParam(value = "comments", defaultValue = "Verified via student ID and physical proof.") String comments,
                               @AuthenticationPrincipal CustomUserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            lostLinkService.approveClaim(claimId, userDetails.getUserId(), comments);
            return "redirect:/admin?action=approved";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin";
        }
    }

    @PostMapping("/admin/claims/reject")
    public String rejectClaim(@RequestParam("claimId") Integer claimId,
                              @RequestParam("comments") String comments,
                              @AuthenticationPrincipal CustomUserDetails userDetails,
                              RedirectAttributes redirectAttributes) {
        try {
            lostLinkService.rejectClaim(claimId, userDetails.getUserId(), comments);
            return "redirect:/admin?action=rejected";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin";
        }
    }

    // =========================================================================
    // 3. ITEM REPORTING, BROWSING & SEARCH
    // =========================================================================

    @GetMapping("/items/report-lost")
    public String showReportLostForm(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        if (userDetails == null) return "redirect:/login";
        model.addAttribute("user", userDetails);
        return "report-lost";
    }

    @PostMapping("/items/report-lost")
    public String handleReportLost(@AuthenticationPrincipal CustomUserDetails userDetails,
                                   @RequestParam("itemName") String itemName,
                                   @RequestParam("description") String description,
                                   @RequestParam("category") String category,
                                   @RequestParam(value = "brand", required = false) String brand,
                                   @RequestParam(value = "colour", required = false) String colour,
                                   @RequestParam("location") String location,
                                   @RequestParam(value = "reportDate", required = false)
                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate,
                                   @RequestParam(value = "image", required = false) MultipartFile image,
                                   Model model) {
        try {
            lostLinkService.reportLostItem(userDetails.getUserId(), itemName, description, category, brand, colour, location, reportDate, image);
            return "redirect:/items/my-reports?reported=lost";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error submitting lost report: " + e.getMessage());
            model.addAttribute("user", userDetails);
            return "report-lost";
        }
    }

    @GetMapping("/items/report-found")
    public String showReportFoundForm(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        if (userDetails == null) return "redirect:/login";
        model.addAttribute("user", userDetails);
        return "report-found";
    }

    @PostMapping("/items/report-found")
    public String handleReportFound(@AuthenticationPrincipal CustomUserDetails userDetails,
                                    @RequestParam("itemName") String itemName,
                                    @RequestParam("description") String description,
                                    @RequestParam("category") String category,
                                    @RequestParam(value = "brand", required = false) String brand,
                                    @RequestParam(value = "colour", required = false) String colour,
                                    @RequestParam("location") String location,
                                    @RequestParam(value = "reportDate", required = false)
                                        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate,
                                    @RequestParam(value = "storageLocation", required = false) String storageLocation,
                                    @RequestParam(value = "image", required = false) MultipartFile image,
                                    Model model) {
        try {
            lostLinkService.reportFoundItem(userDetails.getUserId(), itemName, description, category, brand, colour, location, reportDate, storageLocation, image);
            return "redirect:/items/my-reports?reported=found";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error submitting found report: " + e.getMessage());
            model.addAttribute("user", userDetails);
            return "report-found";
        }
    }

    @GetMapping("/items/browse")
    public String browseItems(@AuthenticationPrincipal CustomUserDetails userDetails,
                              @RequestParam(value = "keyword", required = false) String keyword,
                              @RequestParam(value = "category", required = false) String category,
                              @RequestParam(value = "location", required = false) String location,
                              @RequestParam(value = "reportType", required = false) String reportType,
                              @RequestParam(value = "date", required = false)
                                  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                              @RequestParam(value = "sortBy", required = false) String sortBy,
                              Model model) {
        List<Item> items = lostLinkService.searchItems(keyword, category, location, reportType, date);

        // SYLLABUS MODULE 2: Comparable vs Comparator
        if ("name".equalsIgnoreCase(sortBy)) {
            items.sort(Item.BY_NAME); // Comparator
        } else {
            Collections.sort(items);  // Comparable (newest date first)
        }

        model.addAttribute("user", userDetails);
        model.addAttribute("items", items);
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", category);
        model.addAttribute("location", location);
        model.addAttribute("reportType", reportType);
        model.addAttribute("date", date);
        model.addAttribute("sortBy", sortBy);
        return "browse";
    }

    @GetMapping("/items/my-reports")
    public String viewMyReports(@AuthenticationPrincipal CustomUserDetails userDetails,
                                @RequestParam(value = "reported", required = false) String reported,
                                Model model) {
        if (userDetails == null) return "redirect:/login";

        List<Item> reports = lostLinkService.getItemsByUser(userDetails.getUserId());
        long activeCount = reports.stream().filter(i -> "ACTIVE".equalsIgnoreCase(i.getStatus())).count();
        long recoveredCount = reports.stream().filter(i -> "RECOVERED".equalsIgnoreCase(i.getStatus())).count();
        long lostCount = reports.stream().filter(i -> "LOST".equalsIgnoreCase(i.getReportType())).count();
        long foundCount = reports.stream().filter(i -> "FOUND".equalsIgnoreCase(i.getReportType())).count();

        if ("lost".equalsIgnoreCase(reported)) {
            model.addAttribute("successMessage", "Your Lost Item report has been posted! Our Smart Matching Engine has scanned campus found reports for matches.");
        } else if ("found".equalsIgnoreCase(reported)) {
            model.addAttribute("successMessage", "Thank you! Your Found Item report has been posted and automatically cross-checked against lost reports.");
        } else if ("recovered".equalsIgnoreCase(reported)) {
            model.addAttribute("successMessage", "Item marked as RECOVERED! Glad you found your belonging.");
        }

        model.addAttribute("user", userDetails);
        model.addAttribute("reports", reports);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("recoveredCount", recoveredCount);
        model.addAttribute("lostCount", lostCount);
        model.addAttribute("foundCount", foundCount);
        return "my-reports";
    }

    @GetMapping("/items/{id}")
    public String viewItemDetail(@PathVariable("id") Integer itemId,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 Model model) {
        Optional<Item> itemOpt = lostLinkService.getItemById(itemId);
        if (itemOpt.isEmpty()) return "redirect:/dashboard";

        Item item = itemOpt.get();
        boolean canSeeFullDescription = userDetails != null &&
                ("ROLE_ADMIN".equalsIgnoreCase(userDetails.getRole()) || item.getUserId().equals(userDetails.getUserId()));

        model.addAttribute("user", userDetails);
        model.addAttribute("item", item);
        model.addAttribute("canSeeFullDescription", canSeeFullDescription);
        model.addAttribute("alreadyClaimed", userDetails != null && lostLinkService.hasPendingClaim(userDetails.getUserId(), itemId));
        model.addAttribute("pendingClaimsCount", lostLinkService.countPendingClaimsForItem(itemId));
        model.addAttribute("itemMatches", lostLinkService.getSuggestedMatchesForItem(itemId));
        return "item-detail";
    }

    @PostMapping("/items/withdraw/{id}")
    public String withdrawReport(@PathVariable("id") Integer itemId,
                                 @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails != null) {
            lostLinkService.withdrawItem(itemId, userDetails.getUserId());
        }
        return "redirect:/items/my-reports";
    }

    @PostMapping("/items/mark-recovered/{id}")
    public String markRecoveredByOwner(@PathVariable("id") Integer itemId,
                                       @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails != null) {
            lostLinkService.markItemRecoveredByOwner(itemId, userDetails.getUserId());
        }
        return "redirect:/items/my-reports?reported=recovered";
    }

    // =========================================================================
    // 4. SMART MATCHES & CLAIMS
    // =========================================================================

    @GetMapping("/matches")
    public String viewSmartMatches(@AuthenticationPrincipal CustomUserDetails userDetails,
                                   @RequestParam(value = "scanned", required = false) String scanned,
                                   @RequestParam(value = "dismissed", required = false) String dismissed,
                                   Model model) {
        if (userDetails == null) return "redirect:/login";

        List<Match> matches = lostLinkService.getMatchesForStudent(userDetails.getUserId());
        if ("true".equalsIgnoreCase(scanned)) {
            model.addAttribute("successMessage", "Smart Matching scan complete! Showing the highest-confidence campus matches for your lost belongings.");
        } else if ("true".equalsIgnoreCase(dismissed)) {
            model.addAttribute("successMessage", "Match dismissed. You won't see that pairing again.");
        }

        model.addAttribute("user", userDetails);
        model.addAttribute("matches", matches);
        return "matches";
    }

    @PostMapping("/matches/scan")
    public String scanSmartMatches(@AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) return "redirect:/login";
        lostLinkService.runGlobalMatchingScan(false);
        return "redirect:/matches?scanned=true";
    }

    @PostMapping("/matches/dismiss/{id}")
    public String dismissMatch(@PathVariable("id") Integer matchId,
                               @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails != null) {
            lostLinkService.dismissMatch(matchId, userDetails.getUserId());
        }
        return "redirect:/matches?dismissed=true";
    }

    @GetMapping("/claims/submit")
    public String showClaimForm(@RequestParam("foundItemId") Integer foundItemId,
                                @RequestParam(value = "matchId", required = false) Integer matchId,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                Model model) {
        if (userDetails == null) return "redirect:/login";

        Optional<Item> itemOpt = lostLinkService.getItemById(foundItemId);
        if (itemOpt.isEmpty()) return "redirect:/items/browse";

        model.addAttribute("user", userDetails);
        model.addAttribute("foundItem", itemOpt.get());
        model.addAttribute("matchId", matchId);
        model.addAttribute("alreadyClaimed", lostLinkService.hasPendingClaim(userDetails.getUserId(), foundItemId));
        return "claim-submit";
    }

    @PostMapping("/claims/submit")
    public String handleClaimSubmit(@RequestParam("foundItemId") Integer foundItemId,
                                    @RequestParam(value = "matchId", required = false) Integer matchId,
                                    @RequestParam("proofDescription") String proofDescription,
                                    @AuthenticationPrincipal CustomUserDetails userDetails,
                                    Model model) {
        if (userDetails == null) return "redirect:/login";

        try {
            lostLinkService.submitClaim(userDetails.getUserId(), foundItemId, matchId, proofDescription);
            return "redirect:/claims/my-claims?submitted=true";
        } catch (Exception e) {
            Optional<Item> itemOpt = lostLinkService.getItemById(foundItemId);
            model.addAttribute("user", userDetails);
            itemOpt.ifPresent(item -> model.addAttribute("foundItem", item));
            model.addAttribute("matchId", matchId);
            model.addAttribute("errorMessage", e.getMessage());
            return "claim-submit";
        }
    }

    @GetMapping("/claims/my-claims")
    public String viewMyClaims(@AuthenticationPrincipal CustomUserDetails userDetails,
                               @RequestParam(value = "submitted", required = false) String submitted,
                               Model model) {
        if (userDetails == null) return "redirect:/login";

        List<Claim> claims = lostLinkService.getClaimsByStudent(userDetails.getUserId());
        if ("true".equalsIgnoreCase(submitted)) {
            model.addAttribute("successMessage", "Ownership claim submitted! The campus administrator has been alerted for verification.");
        }

        model.addAttribute("user", userDetails);
        model.addAttribute("claims", claims);
        return "my-claims";
    }

    // =========================================================================
    // 5. NOTIFICATIONS
    // =========================================================================

    @GetMapping("/notifications")
    public String viewNotifications(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        if (userDetails == null) return "redirect:/login";

        List<Notification> notifications = lostLinkService.getNotificationsForUser(userDetails.getUserId());
        int unreadCount = lostLinkService.getUnreadCount(userDetails.getUserId());

        model.addAttribute("user", userDetails);
        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", unreadCount);
        return "notifications";
    }

    @PostMapping("/notifications/mark-read/{id}")
    public String markRead(@PathVariable("id") Integer id,
                           @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails != null) {
            lostLinkService.markAsRead(id, userDetails.getUserId());
        }
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/mark-all-read")
    public String markAllRead(@AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails != null) {
            lostLinkService.markAllAsRead(userDetails.getUserId());
        }
        return "redirect:/notifications";
    }
}

