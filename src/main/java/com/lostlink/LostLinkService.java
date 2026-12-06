package com.lostlink;

import com.lostlink.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * =========================================================================
 * LOSTLINK CONSOLIDATED CORE SERVICE (25CS2831 Java Programming Lab)
 * =========================================================================
 * Consolidates all database operations, business workflows, collections,
 * and background thread dispatches into a single, clean, easy-to-explain
 * service.
 * 
 * Demonstrates Syllabus Requirements:
 * - Module 1: OOP & Dynamic Method Dispatch (LostItem vs FoundItem, Student vs
 * Admin)
 * - Module 2: Collections (ArrayList, LinkedList FIFO claims queue, HashMap
 * statistics)
 * - Module 4: Databases & JDBC (JdbcTemplate, raw SQL queries,
 * PreparedStatement '?')
 * - Module 5: Thread Basics (spawns LostLinkThreadWorker on actions)
 */
@Service
public class LostLinkService implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Value("${lostlink.demo:false}")
    private boolean demoEnabled;

    public boolean isDemoEnabled() {
        return demoEnabled || environment.acceptsProfiles(Profiles.of("demo"));
    }

    @Value("${lostlink.upload.dir:uploads}")
    private String uploadDir;

    @Autowired
    public LostLinkService(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder, Environment environment) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    // =========================================================================
    // 1. ROW MAPPERS (Polymorphic Database-to-Object Mapping)
    // =========================================================================

    private final RowMapper<Item> itemRowMapper = (rs, rowNum) -> {
        String reportType = rs.getString("report_type");
        Item item;
        if ("FOUND".equalsIgnoreCase(reportType)) {
            FoundItem found = new FoundItem();
            found.setStorageLocation(rs.getString("storage_location"));
            item = found;
        } else {
            item = new LostItem();
        }

        item.setItemId(rs.getInt("item_id"));
        item.setUserId(rs.getInt("user_id"));
        item.setItemName(rs.getString("item_name"));
        item.setDescription(rs.getString("description"));
        item.setCategory(rs.getString("category"));
        item.setBrand(rs.getString("brand"));
        item.setColour(rs.getString("colour"));
        item.setLocation(rs.getString("location"));

        Date sqlDate = rs.getDate("report_date");
        if (sqlDate != null)
            item.setReportDate(sqlDate.toLocalDate());

        item.setReportType(reportType != null ? reportType.toUpperCase() : "LOST");
        item.setImagePath(rs.getString("image_path"));
        item.setStatus(rs.getString("status"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null)
            item.setCreatedAt(ts.toLocalDateTime());

        try {
            item.setReporterName(rs.getString("reporter_name"));
            item.setReporterEmail(rs.getString("reporter_email"));
            item.setReporterPhone(rs.getString("reporter_phone"));
        } catch (SQLException ignored) {
        }
        return item;
    };

    private final RowMapper<User> userRowMapper = (rs, rowNum) -> {
        String role = rs.getString("role");
        User user = "ROLE_ADMIN".equalsIgnoreCase(role) ? new Admin() : new Student();
        user.setUserId(rs.getInt("user_id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(role);
        user.setDepartment(rs.getString("department"));
        user.setRollNumber(rs.getString("roll_number"));
        user.setPhone(rs.getString("phone"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null)
            user.setCreatedAt(ts.toLocalDateTime());
        return user;
    };

    private final RowMapper<Claim> claimRowMapper = (rs, rowNum) -> {
        Claim claim = new Claim();
        claim.setClaimId(rs.getInt("claim_id"));
        int matchId = rs.getInt("match_id");
        if (!rs.wasNull())
            claim.setMatchId(matchId);
        claim.setFoundItemId(rs.getInt("found_item_id"));
        claim.setClaimantId(rs.getInt("claimant_id"));
        claim.setProofDescription(rs.getString("proof_description"));
        claim.setStatus(rs.getString("status"));
        claim.setReviewComments(rs.getString("review_comments"));

        int reviewedBy = rs.getInt("reviewed_by");
        if (!rs.wasNull())
            claim.setReviewedBy(reviewedBy);

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null)
            claim.setCreatedAt(ts.toLocalDateTime());

        try {
            claim.setClaimantName(rs.getString("claimant_name"));
            claim.setClaimantEmail(rs.getString("claimant_email"));
            claim.setClaimantPhone(rs.getString("claimant_phone"));
            claim.setFoundItemName(rs.getString("found_item_name"));
            claim.setFoundItemCategory(rs.getString("found_item_category"));
            claim.setFoundItemLocation(rs.getString("found_item_location"));
            claim.setFoundItemStorageLocation(rs.getString("found_item_storage_location"));
        } catch (SQLException ignored) {
        }
        return claim;
    };

    private final RowMapper<Match> matchRowMapper = (rs, rowNum) -> {
        Match m = new Match();
        m.setMatchId(rs.getInt("match_id"));
        m.setLostItemId(rs.getInt("lost_item_id"));
        m.setFoundItemId(rs.getInt("found_item_id"));
        m.setMatchScore(rs.getInt("match_score"));
        m.setMatchStatus(rs.getString("match_status"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null)
            m.setCreatedAt(ts.toLocalDateTime());

        m.setLostUserId(rs.getInt("lost_user_id"));
        m.setLostUserName(rs.getString("lost_user_name"));
        m.setLostItemName(rs.getString("lost_item_name"));
        m.setLostItemCategory(rs.getString("lost_item_category"));
        m.setLostItemBrand(rs.getString("lost_item_brand"));
        m.setLostItemColour(rs.getString("lost_item_colour"));
        m.setLostItemLocation(rs.getString("lost_item_location"));
        Date ld = rs.getDate("lost_report_date");
        if (ld != null)
            m.setLostItemDate(ld.toLocalDate());
        m.setLostItemImagePath(rs.getString("lost_image_path"));

        m.setFoundUserId(rs.getInt("found_user_id"));
        m.setFoundUserName(rs.getString("found_user_name"));
        m.setFoundItemName(rs.getString("found_item_name"));
        m.setFoundItemCategory(rs.getString("found_item_category"));
        m.setFoundItemBrand(rs.getString("found_item_brand"));
        m.setFoundItemColour(rs.getString("found_item_colour"));
        m.setFoundItemLocation(rs.getString("found_item_location"));
        m.setFoundItemStorageLocation(rs.getString("found_storage_location"));
        Date fd = rs.getDate("found_report_date");
        if (fd != null)
            m.setFoundItemDate(fd.toLocalDate());
        m.setFoundItemImagePath(rs.getString("found_image_path"));
        m.setFoundItemStatus(rs.getString("found_status"));

        // Hydrate masked description and match reason breakdown using OOP &
        // SmartMatchingEngine
        LostItem lItem = new LostItem();
        lItem.setItemName(m.getLostItemName());
        lItem.setDescription(rs.getString("lost_description"));
        lItem.setCategory(m.getLostItemCategory());
        lItem.setBrand(m.getLostItemBrand());
        lItem.setColour(m.getLostItemColour());
        lItem.setLocation(m.getLostItemLocation());
        lItem.setReportDate(m.getLostItemDate());

        FoundItem fItem = new FoundItem();
        fItem.setItemName(m.getFoundItemName());
        fItem.setDescription(rs.getString("found_description"));
        fItem.setCategory(m.getFoundItemCategory());
        fItem.setBrand(m.getFoundItemBrand());
        fItem.setColour(m.getFoundItemColour());
        fItem.setLocation(m.getFoundItemLocation());
        fItem.setReportDate(m.getFoundItemDate());

        m.setFoundItemMaskedDescription(fItem.getPublicMaskedDescription());
        m.setMatchReasons(SmartMatchingEngine.evaluateMatch(lItem, fItem).reasons());
        return m;
    };

    private final RowMapper<Notification> notificationRowMapper = (rs, rowNum) -> {
        Notification n = new Notification();
        n.setNotificationId(rs.getInt("notification_id"));
        n.setUserId(rs.getInt("user_id"));
        n.setMessage(rs.getString("message"));
        n.setLinkUrl(rs.getString("link_url"));
        n.setRead(rs.getBoolean("is_read"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null)
            n.setCreatedAt(ts.toLocalDateTime());
        return n;
    };

    private final RowMapper<RecoveryHistory> recoveryRowMapper = (rs, rowNum) -> {
        RecoveryHistory rh = new RecoveryHistory();
        rh.setRecoveryId(rs.getInt("recovery_id"));
        rh.setClaimId(rs.getInt("claim_id"));
        rh.setItemId(rs.getInt("item_id"));
        Timestamp ts = rs.getTimestamp("recovered_at");
        if (ts != null)
            rh.setRecoveredAt(ts.toLocalDateTime());
        rh.setVerifiedBy(rs.getInt("verified_by"));
        try {
            rh.setItemName(rs.getString("item_name"));
            rh.setClaimantName(rs.getString("claimant_name"));
            rh.setVerifierName(rs.getString("verifier_name"));
        } catch (SQLException ignored) {
        }
        return rh;
    };

    // =========================================================================
    // 2. USER AUTHENTICATION & MANAGEMENT
    // =========================================================================

    public Optional<User> findByEmail(String email) {
        if (email == null)
            return Optional.empty();
        String sql = "SELECT * FROM users WHERE LOWER(email) = LOWER(?)";
        try {
            User user = jdbcTemplate.queryForObject(sql, userRowMapper, email.trim());
            return Optional.ofNullable(user);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)",
                Integer.class,
                email.trim());
        return count != null && count > 0;
    }

    public User registerStudent(String name, String email, String password,
            String department, String rollNumber, String phone) {
        if (existsByEmail(email)) {
            throw new IllegalArgumentException("A user with email " + email + " already exists.");
        }

        Student student = new Student();
        student.setName(name);
        student.setEmail(email.trim().toLowerCase());
        student.setPasswordHash(passwordEncoder.encode(password));
        student.setDepartment(department);
        student.setRollNumber(rollNumber);
        student.setPhone(phone);
        student.setRole("ROLE_STUDENT");
        student.setCreatedAt(LocalDateTime.now());

        String sql = "INSERT INTO users (name, email, password_hash, role, department, roll_number, phone, created_at) "
                +
                "VALUES (?, ?, ?, ?, ?, ?, ?, NOW())";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, student.getName());
            ps.setString(2, student.getEmail());
            ps.setString(3, student.getPasswordHash());
            ps.setString(4, student.getRole());
            ps.setString(5, student.getDepartment());
            ps.setString(6, student.getRollNumber());
            ps.setString(7, student.getPhone());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null)
            student.setUserId(key.intValue());

        // Thread Basics: Background audit dispatch
        LostLinkThreadWorker.executeAsync("REGISTER_USER: " + email, email, null);
        return student;
    }

    public List<User> getAllUsers() {
        return jdbcTemplate.query("SELECT * FROM users ORDER BY user_id ASC", userRowMapper);
    }

    public long countUsers() {
        Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        return total != null ? total : 0;
    }

    // Seed demo accounts ONLY when demo mode (lostlink.demo=true or 'demo' profile) is active;
    // otherwise bootstrap admin from env vars if provided.
    @Override
    public void run(String... args) {
        if (isDemoEnabled()) {
            seedDemoUsers();
        } else {
            String adminEmail = System.getenv("LOSTLINK_ADMIN_EMAIL");
            String adminPass = System.getenv("LOSTLINK_ADMIN_PASSWORD");
            if (adminEmail != null && !adminEmail.isBlank() && adminPass != null && !adminPass.isBlank()) {
                if (!existsByEmail(adminEmail)) {
                    createAdminUser("Campus Administrator", adminEmail.trim().toLowerCase(), adminPass,
                            "Campus Administration", "0000000000");
                }
            } else {
                Long adminCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE role = 'ROLE_ADMIN'",
                        Long.class);
                if (adminCount == null || adminCount == 0) {
                    System.out.println("[SECURITY NOTICE] No admin account exists and demo mode is disabled. "
                            + "Set LOSTLINK_ADMIN_EMAIL and LOSTLINK_ADMIN_PASSWORD or start with LOSTLINK_DEMO=true / --spring.profiles.active=demo.");
                }
            }
        }

        // Run initial smart matching scan if active items exist without matches yet
        Long matchCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM matches", Long.class);
        if (matchCount != null && matchCount == 0) {
            runGlobalMatchingScan(false);
        }
    }

    private void seedDemoUsers() {
        if (!existsByEmail("admin@lostlink.edu")) {
            createAdminUser("Campus Administrator", "admin@lostlink.edu", "admin123", "Campus Administration",
                    "044-27515000");
        }
        if (!existsByEmail("suryajith@lostlink.edu")) {
            registerStudent("Suryajith S V", "suryajith@lostlink.edu", "student123", "CSE - IoT (Section B)",
                    "25011102101", "9876543210");
        }
        if (!existsByEmail("sham@lostlink.edu")) {
            registerStudent("Sham Nithish T", "sham@lostlink.edu", "student123", "CSE - IoT (Section B)",
                    "25011102104", "9876543211");
        }
        if (!existsByEmail("nitin@lostlink.edu")) {
            registerStudent("Nitin K Y", "nitin@lostlink.edu", "student123", "CSE", "25011102103", "9876543212");
        }
        if (!existsByEmail("rithvic@lostlink.edu")) {
            registerStudent("Rithvic Raj", "rithvic@lostlink.edu", "student123", "CSE", "25011102105", "9876543213");
        }
    }

    private void createAdminUser(String name, String email, String rawPassword, String department, String phone) {
        Admin admin = new Admin();
        admin.setName(name);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        admin.setDepartment(department);
        admin.setPhone(phone);

        String sql = "INSERT INTO users (name, email, password_hash, role, department, roll_number, phone, created_at) "
                + "VALUES (?, ?, ?, 'ROLE_ADMIN', ?, 'ADMIN-01', ?, NOW())";
        jdbcTemplate.update(sql, admin.getName(), admin.getEmail(), admin.getPasswordHash(), admin.getDepartment(),
                admin.getPhone());
    }

    // 3. ITEM REPORTING & SEARCH (OOP, Comparable & Comparator)
    // =========================================================================

    public Optional<Item> getItemById(Integer itemId) {
        String sql = "SELECT i.*, u.name AS reporter_name, u.email AS reporter_email, u.phone AS reporter_phone " +
                "FROM items i JOIN users u ON i.user_id = u.user_id WHERE i.item_id = ?";
        try {
            Item item = jdbcTemplate.queryForObject(sql, itemRowMapper, itemId);
            return Optional.ofNullable(item);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<Item> getItemsByUser(Integer userId) {
        if (userId == null)
            return Collections.emptyList();
        String sql = "SELECT i.*, u.name AS reporter_name, u.email AS reporter_email, u.phone AS reporter_phone " +
                "FROM items i JOIN users u ON i.user_id = u.user_id WHERE i.user_id = ? " +
                "ORDER BY i.report_date DESC, i.item_id DESC";
        return jdbcTemplate.query(sql, itemRowMapper, userId);
    }

    public List<Item> getAllReports() {
        String sql = "SELECT i.*, u.name AS reporter_name, u.email AS reporter_email, u.phone AS reporter_phone " +
                "FROM items i JOIN users u ON i.user_id = u.user_id ORDER BY i.report_date DESC, i.item_id DESC";
        return jdbcTemplate.query(sql, itemRowMapper);
    }

    public LostItem reportLostItem(Integer userId, String itemName, String description,
            String category, String brand, String colour,
            String location, LocalDate reportDate, MultipartFile imageFile) throws IOException {
        String imagePath = processImageUpload(imageFile);

        LostItem item = new LostItem();
        item.setUserId(userId);
        item.setItemName(itemName);
        item.setDescription(description);
        item.setCategory(category);
        item.setBrand(brand);
        item.setColour(colour);
        item.setLocation(location);
        item.setReportDate(reportDate != null ? reportDate : LocalDate.now());
        item.setImagePath(imagePath);
        item.setStatus("ACTIVE");

        saveItem(item);
        LostLinkThreadWorker.executeAsync("AUDIT_REPORT_LOST: " + itemName, "user-" + userId,
                Item::incrementItemCounter);
        runMatchingForLostItem(item);
        return item;
    }

    public FoundItem reportFoundItem(Integer userId, String itemName, String description,
            String category, String brand, String colour,
            String location, LocalDate reportDate,
            String storageLocation, MultipartFile imageFile) throws IOException {
        String imagePath = processImageUpload(imageFile);

        FoundItem item = new FoundItem();
        item.setUserId(userId);
        item.setItemName(itemName);
        item.setDescription(description);
        item.setCategory(category);
        item.setBrand(brand);
        item.setColour(colour);
        item.setLocation(location);
        item.setReportDate(reportDate != null ? reportDate : LocalDate.now());
        item.setStorageLocation(storageLocation != null ? storageLocation : "Finder custody");
        item.setImagePath(imagePath);
        item.setStatus("ACTIVE");

        saveItem(item);
        LostLinkThreadWorker.executeAsync("AUDIT_REPORT_FOUND: " + itemName, "user-" + userId,
                Item::incrementItemCounter);
        runMatchingForFoundItem(item);
        return item;
    }

    private void saveItem(Item item) {
        String sql = "INSERT INTO items (user_id, item_name, description, category, brand, colour, location, " +
                "report_date, report_type, image_path, status, storage_location, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, item.getUserId());
            ps.setString(2, item.getItemName());
            ps.setString(3, item.getDescription());
            ps.setString(4, item.getCategory());
            ps.setString(5, item.getBrand());
            ps.setString(6, item.getColour());
            ps.setString(7, item.getLocation());
            ps.setDate(8, Date.valueOf(item.getReportDate() != null ? item.getReportDate() : LocalDate.now()));
            ps.setString(9, item.getReportType());
            ps.setString(10, item.getImagePath());
            ps.setString(11, item.getStatus());
            ps.setString(12, item.getStorageLocation());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null)
            item.setItemId(key.intValue());
    }

    public List<Item> searchItems(String keyword, String category, String location, String reportType, LocalDate date) {
        StringBuilder sql = new StringBuilder(
                "SELECT i.*, u.name AS reporter_name, u.email AS reporter_email, u.phone AS reporter_phone ")
                .append("FROM items i JOIN users u ON i.user_id = u.user_id WHERE i.status = 'ACTIVE' ");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND (LOWER(i.item_name) LIKE ? OR LOWER(i.description) LIKE ? OR LOWER(i.brand) LIKE ?) ");
            String term = "%" + keyword.trim().toLowerCase() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }

        if (category != null && !category.trim().isEmpty() && !"ALL".equalsIgnoreCase(category)) {
            sql.append("AND i.category = ? ");
            params.add(category.trim());
        }

        if (location != null && !location.trim().isEmpty()) {
            sql.append("AND LOWER(i.location) LIKE ? ");
            params.add("%" + location.trim().toLowerCase() + "%");
        }

        if (reportType != null && !reportType.trim().isEmpty() && !"ALL".equalsIgnoreCase(reportType)) {
            sql.append("AND i.report_type = ? ");
            params.add(reportType.trim().toUpperCase());
        }

        if (date != null) {
            sql.append("AND i.report_date = ? ");
            params.add(Date.valueOf(date));
        }

        sql.append("ORDER BY i.report_date DESC, i.item_id DESC");
        return jdbcTemplate.query(sql.toString(), itemRowMapper, params.toArray());
    }

    public boolean withdrawItem(Integer itemId, Integer userId) {
        String sql = "UPDATE items SET status = 'WITHDRAWN' WHERE item_id = ? AND user_id = ?";
        boolean updated = jdbcTemplate.update(sql, itemId, userId) > 0;
        if (updated) {
            jdbcTemplate.update(
                    "UPDATE matches SET match_status = 'DISMISSED' WHERE (lost_item_id = ? OR found_item_id = ?) AND match_status = 'SUGGESTED'",
                    itemId, itemId);
        }
        return updated;
    }

    public boolean markItemRecoveredByOwner(Integer itemId, Integer userId) {
        String sql = "UPDATE items SET status = 'RECOVERED' WHERE item_id = ? AND user_id = ?";
        boolean updated = jdbcTemplate.update(sql, itemId, userId) > 0;
        if (updated) {
            jdbcTemplate.update(
                    "UPDATE matches SET match_status = 'DISMISSED' WHERE (lost_item_id = ? OR found_item_id = ?) AND match_status = 'SUGGESTED'",
                    itemId, itemId);
        }
        return updated;
    }

    @Transactional
    public boolean deleteItemByAdmin(Integer itemId) {
        jdbcTemplate.update("DELETE FROM matches WHERE lost_item_id = ? OR found_item_id = ?", itemId, itemId);
        return jdbcTemplate.update("DELETE FROM items WHERE item_id = ?", itemId) > 0;
    }

    private String processImageUpload(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty())
            return null;
        Path dirPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dirPath);

        String originalName = file.getOriginalFilename();
        String extension = (originalName != null && originalName.contains("."))
                ? originalName.substring(originalName.lastIndexOf("."))
                : ".jpg";
        String uniqueFilename = UUID.randomUUID().toString() + extension;
        Path targetPath = dirPath.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/" + uniqueFilename;
    }

    // =========================================================================
    // 4. CLAIMS & FIFO VERIFICATION QUEUE (LinkedList & Transactions)
    // =========================================================================

    private static final String CLAIM_BASE_SELECT = "SELECT c.*, i.item_name AS found_item_name, i.category AS found_item_category, "
            +
            "i.location AS found_item_location, i.storage_location AS found_item_storage_location, " +
            "u.name AS claimant_name, u.email AS claimant_email, u.phone AS claimant_phone " +
            "FROM claims c " +
            "JOIN items i ON c.found_item_id = i.item_id " +
            "JOIN users u ON c.claimant_id = u.user_id ";

    public Claim submitClaim(Integer claimantId, Integer foundItemId, String proofDescription) {
        return submitClaim(claimantId, foundItemId, null, proofDescription);
    }

    @Transactional
    public Claim submitClaim(Integer claimantId, Integer foundItemId, Integer matchId, String proofDescription) {
        Item item = getItemById(foundItemId)
                .orElseThrow(() -> new IllegalArgumentException("Target found item not found."));

        if (!"ACTIVE".equalsIgnoreCase(item.getStatus())) {
            throw new IllegalStateException(
                    "This item is no longer available for claims (Status: " + item.getStatus() + ").");
        }
        if (item.getUserId().equals(claimantId)) {
            throw new IllegalArgumentException("You cannot claim an item that you reported found yourself.");
        }
        if (hasPendingClaim(claimantId, foundItemId)) {
            throw new IllegalStateException("You already have a pending claim under review for this item.");
        }

        Claim claim = new Claim();
        claim.setClaimantId(claimantId);
        claim.setFoundItemId(foundItemId);
        claim.setMatchId(matchId);
        claim.setProofDescription(proofDescription);
        claim.setStatus("PENDING");

        String sql = "INSERT INTO claims (match_id, found_item_id, claimant_id, proof_description, status, created_at) "
                +
                "VALUES (?, ?, ?, ?, 'PENDING', NOW())";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            if (matchId != null) {
                ps.setInt(1, matchId);
            } else {
                ps.setNull(1, java.sql.Types.INTEGER);
            }
            ps.setInt(2, claim.getFoundItemId());
            ps.setInt(3, claim.getClaimantId());
            ps.setString(4, claim.getProofDescription());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null)
            claim.setClaimId(key.intValue());

        if (matchId != null) {
            jdbcTemplate.update("UPDATE matches SET match_status = 'CLAIMED' WHERE match_id = ?", matchId);
        }

        // Notify finder
        sendNotification(item.getUserId(), "A student submitted an ownership claim for: " + item.getItemName(),
                "/items/my-reports");

        // Thread Basics
        LostLinkThreadWorker.executeAsync("SUBMIT_CLAIM: Item #" + foundItemId, "claimant-" + claimantId, null);
        return claim;
    }

    public boolean hasPendingClaim(Integer claimantId, Integer foundItemId) {
        if (claimantId == null || foundItemId == null)
            return false;
        Integer cnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM claims WHERE claimant_id = ? AND found_item_id = ? AND status = 'PENDING'",
                Integer.class, claimantId, foundItemId);
        return cnt != null && cnt > 0;
    }

    public int countPendingClaimsForItem(Integer foundItemId) {
        if (foundItemId == null)
            return 0;
        Integer cnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM claims WHERE found_item_id = ? AND status = 'PENDING'",
                Integer.class, foundItemId);
        return cnt != null ? cnt : 0;
    }

    public List<Claim> getClaimsByStudent(Integer claimantId) {
        return jdbcTemplate.query(CLAIM_BASE_SELECT + "WHERE c.claimant_id = ? ORDER BY c.created_at DESC",
                claimRowMapper, claimantId);
    }

    /**
     * MODULE 2 SYLLABUS: LinkedList for FIFO Queue.
     */
    public LinkedList<Claim> getPendingClaimsQueue() {
        List<Claim> list = jdbcTemplate
                .query(CLAIM_BASE_SELECT + "WHERE c.status = 'PENDING' ORDER BY c.created_at ASC", claimRowMapper);
        return new LinkedList<>(list);
    }

    @Transactional
    public void approveClaim(Integer claimId, Integer adminId, String comments) {
        Claim claim;
        try {
            claim = jdbcTemplate.queryForObject(CLAIM_BASE_SELECT + "WHERE c.claim_id = ?", claimRowMapper, claimId);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }

        if (!"PENDING".equalsIgnoreCase(claim.getStatus())) {
            throw new IllegalStateException(
                    "Only PENDING claims can be approved (Current status: " + claim.getStatus() + ").");
        }

        // 1. Atomically transition PENDING -> APPROVED before updating items or recovery history
        int updated = jdbcTemplate.update(
                "UPDATE claims SET status = 'APPROVED', reviewed_by = ?, review_comments = ? WHERE claim_id = ? AND status = 'PENDING'",
                adminId, comments, claimId);
        if (updated != 1) {
            throw new IllegalStateException("Claim #" + claimId + " has already been reviewed.");
        }

        // 2. Mark found item RECOVERED only if still ACTIVE (any failure rolls back claim approval)
        int recovered = jdbcTemplate.update(
                "UPDATE items SET status = 'RECOVERED' WHERE item_id = ? AND status = 'ACTIVE'",
                claim.getFoundItemId());
        if (recovered != 1) {
            throw new IllegalStateException("Item is no longer available.");
        }

        // 3. If linked to a smart match, mark the match CLAIMED and linked lost item
        // RECOVERED
        if (claim.getMatchId() != null) {
            jdbcTemplate.update("UPDATE matches SET match_status = 'CLAIMED' WHERE match_id = ?", claim.getMatchId());
            try {
                Integer lostItemId = jdbcTemplate.queryForObject(
                        "SELECT lost_item_id FROM matches WHERE match_id = ?", Integer.class, claim.getMatchId());
                if (lostItemId != null) {
                    jdbcTemplate.update("UPDATE items SET status = 'RECOVERED' WHERE item_id = ? AND status = 'ACTIVE'",
                            lostItemId);
                }
            } catch (EmptyResultDataAccessException ignored) {
            }
        }
        jdbcTemplate.update(
                "UPDATE matches SET match_status = 'DISMISSED' WHERE found_item_id = ? AND match_status = 'SUGGESTED'",
                claim.getFoundItemId());

        // 4. Reject other pending claims for this item
        jdbcTemplate.update(
                "UPDATE claims SET status = 'REJECTED', reviewed_by = ?, review_comments = 'Item awarded to verified claimant.' "
                        +
                        "WHERE found_item_id = ? AND claim_id != ? AND status = 'PENDING'",
                adminId, claim.getFoundItemId(), claimId);

        // 5. Record Recovery History
        jdbcTemplate.update(
                "INSERT INTO recovery_history (claim_id, item_id, recovered_at, verified_by) VALUES (?, ?, NOW(), ?)",
                claimId, claim.getFoundItemId(), adminId);

        // 6. Notify claimant with pickup pass code and custody location
        claim.setStatus("APPROVED");
        String pickupCode = claim.getPickupCode();
        String desk = claim.getFoundItemStorageLocation() != null ? claim.getFoundItemStorageLocation()
                : "Campus Security Desk";
        sendNotification(claim.getClaimantId(),
                "Your claim for '" + claim.getFoundItemName() + "' was APPROVED! Pickup Code: " + pickupCode + " at "
                        + desk + ".",
                "/claims/my-claims");

        LostLinkThreadWorker.executeAsync("APPROVE_CLAIM: #" + claimId, "admin-" + adminId, null);
    }

    @Transactional
    public void rejectClaim(Integer claimId, Integer adminId, String comments) {
        Claim claim;
        try {
            claim = jdbcTemplate.queryForObject(CLAIM_BASE_SELECT + "WHERE c.claim_id = ?", claimRowMapper, claimId);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }
        if (!"PENDING".equalsIgnoreCase(claim.getStatus())) {
            throw new IllegalStateException(
                    "Only PENDING claims can be rejected (Current status: " + claim.getStatus() + ").");
        }

        int updated = jdbcTemplate.update(
                "UPDATE claims SET status = 'REJECTED', reviewed_by = ?, review_comments = ? WHERE claim_id = ? AND status = 'PENDING'",
                adminId, comments, claimId);
        if (updated != 1) {
            throw new IllegalStateException("Claim #" + claimId + " is missing or has already been reviewed.");
        }

        sendNotification(claim.getClaimantId(),
                "Your claim for '" + claim.getFoundItemName() + "' was rejected: " + comments,
                "/claims/my-claims");
        LostLinkThreadWorker.executeAsync("REJECT_CLAIM: #" + claimId, "admin-" + adminId, null);
    }

    // =========================================================================
    // 5. SMART MATCHING ENGINE PERSISTENCE & QUERIES
    // =========================================================================

    private static final String MATCH_BASE_SELECT = "SELECT m.match_id, m.lost_item_id, m.found_item_id, m.match_score, m.match_status, m.created_at, "
            +
            "l.user_id AS lost_user_id, ul.name AS lost_user_name, l.item_name AS lost_item_name, " +
            "l.description AS lost_description, l.category AS lost_item_category, l.brand AS lost_item_brand, " +
            "l.colour AS lost_item_colour, l.location AS lost_item_location, l.report_date AS lost_report_date, " +
            "l.image_path AS lost_image_path, " +
            "f.user_id AS found_user_id, uf.name AS found_user_name, f.item_name AS found_item_name, " +
            "f.description AS found_description, f.category AS found_item_category, f.brand AS found_item_brand, " +
            "f.colour AS found_item_colour, f.location AS found_item_location, f.storage_location AS found_storage_location, "
            +
            "f.report_date AS found_report_date, f.image_path AS found_image_path, f.status AS found_status " +
            "FROM matches m " +
            "JOIN items l ON m.lost_item_id = l.item_id " +
            "JOIN users ul ON l.user_id = ul.user_id " +
            "JOIN items f ON m.found_item_id = f.item_id " +
            "JOIN users uf ON f.user_id = uf.user_id ";

    public int runMatchingForLostItem(LostItem lostItem) {
        if (lostItem == null || lostItem.getItemId() == null)
            return 0;
        List<Item> activeFound = searchItems(null, null, null, "FOUND", null);
        int matchesCreated = 0;
        for (Item found : activeFound) {
            if (found.getUserId().equals(lostItem.getUserId()))
                continue;
            if (evaluateAndSaveMatch(lostItem, found, true)) {
                matchesCreated++;
            }
        }
        return matchesCreated;
    }

    public int runMatchingForFoundItem(FoundItem foundItem) {
        if (foundItem == null || foundItem.getItemId() == null)
            return 0;
        List<Item> activeLost = searchItems(null, null, null, "LOST", null);
        int matchesCreated = 0;
        for (Item lost : activeLost) {
            if (lost.getUserId().equals(foundItem.getUserId()))
                continue;
            if (evaluateAndSaveMatch(lost, foundItem, true)) {
                matchesCreated++;
            }
        }
        return matchesCreated;
    }

    public int runGlobalMatchingScan(boolean sendAlerts) {
        List<Item> activeLost = searchItems(null, null, null, "LOST", null);
        List<Item> activeFound = searchItems(null, null, null, "FOUND", null);
        int foundPairs = 0;
        for (Item lost : activeLost) {
            for (Item found : activeFound) {
                if (lost.getUserId().equals(found.getUserId()))
                    continue;
                if (evaluateAndSaveMatch(lost, found, sendAlerts)) {
                    foundPairs++;
                }
            }
        }
        LostLinkThreadWorker.executeAsync("SMART_MATCH_SCAN: " + foundPairs + " matches", "SYSTEM", null);
        return foundPairs;
    }

    private boolean evaluateAndSaveMatch(Item lost, Item found, boolean notifyUser) {
        SmartMatchingEngine.MatchResult result = SmartMatchingEngine.evaluateMatch(lost, found);
        if (result.score() < SmartMatchingEngine.MIN_MATCH_THRESHOLD) {
            return false;
        }

        Integer existing = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM matches WHERE lost_item_id = ? AND found_item_id = ?",
                Integer.class, lost.getItemId(), found.getItemId());

        if (existing != null && existing > 0) {
            jdbcTemplate.update(
                    "UPDATE matches SET match_score = ? WHERE lost_item_id = ? AND found_item_id = ? AND match_status = 'SUGGESTED'",
                    result.score(), lost.getItemId(), found.getItemId());
            return false;
        }

        jdbcTemplate.update(
                "INSERT INTO matches (lost_item_id, found_item_id, match_score, match_status, created_at) VALUES (?, ?, ?, 'SUGGESTED', NOW())",
                lost.getItemId(), found.getItemId(), result.score());

        if (notifyUser) {
            sendNotification(lost.getUserId(),
                    "Smart Match (" + result.score() + "%)! A found '" + found.getItemName() +
                            "' at " + found.getLocation() + " matches your lost report.",
                    "/matches");
        }
        return true;
    }

    public List<Match> getMatchesForStudent(Integer userId) {
        if (userId == null)
            return Collections.emptyList();
        String sql = MATCH_BASE_SELECT +
                "WHERE l.user_id = ? AND m.match_status != 'DISMISSED' AND l.status = 'ACTIVE' " +
                "ORDER BY m.match_score DESC, m.created_at DESC";
        List<Match> matches = jdbcTemplate.query(sql, matchRowMapper, userId);
        Collections.sort(matches); // Uses Match.compareTo (highest score first)
        return matches;
    }

    public List<Match> getSuggestedMatchesForItem(Integer itemId) {
        if (itemId == null)
            return Collections.emptyList();
        String sql = MATCH_BASE_SELECT +
                "WHERE (m.lost_item_id = ? OR m.found_item_id = ?) AND m.match_status != 'DISMISSED' " +
                "ORDER BY m.match_score DESC";
        return jdbcTemplate.query(sql, matchRowMapper, itemId, itemId);
    }

    public int getSuggestedMatchCount(Integer userId) {
        if (userId == null)
            return 0;
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM matches m JOIN items l ON m.lost_item_id = l.item_id " +
                        "JOIN items f ON m.found_item_id = f.item_id " +
                        "WHERE l.user_id = ? AND m.match_status = 'SUGGESTED' AND l.status = 'ACTIVE' AND f.status = 'ACTIVE'",
                Integer.class, userId);
        return count != null ? count : 0;
    }

    public List<Match> getAllMatches() {
        return jdbcTemplate.query(MATCH_BASE_SELECT + "ORDER BY m.match_score DESC, m.created_at DESC", matchRowMapper);
    }

    public boolean dismissMatch(Integer matchId, Integer userId) {
        String sql = "UPDATE matches m JOIN items l ON m.lost_item_id = l.item_id " +
                "SET m.match_status = 'DISMISSED' WHERE m.match_id = ? AND l.user_id = ?";
        return jdbcTemplate.update(sql, matchId, userId) > 0;
    }

    // =========================================================================
    // 6. NOTIFICATIONS
    // =========================================================================

    public void sendNotification(Integer userId, String message, String linkUrl) {
        jdbcTemplate.update(
                "INSERT INTO notifications (user_id, message, link_url, is_read, created_at) VALUES (?, ?, ?, FALSE, NOW())",
                userId, message, linkUrl);
    }

    public List<Notification> getNotificationsForUser(Integer userId) {
        return jdbcTemplate.query("SELECT * FROM notifications WHERE user_id = ? ORDER BY created_at DESC",
                notificationRowMapper, userId);
    }

    public int getUnreadCount(Integer userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE",
                Integer.class,
                userId);
        return count != null ? count : 0;
    }

    public void markAsRead(Integer notificationId, Integer userId) {
        jdbcTemplate.update("UPDATE notifications SET is_read = TRUE WHERE notification_id = ? AND user_id = ?",
                notificationId, userId);
    }

    public void markAllAsRead(Integer userId) {
        jdbcTemplate.update("UPDATE notifications SET is_read = TRUE WHERE user_id = ?", userId);
    }

    // =========================================================================
    // 7. DASHBOARD & ANALYTICS (HashMap Distribution)
    // =========================================================================

    public List<RecoveryHistory> getRecoveryHistory() {
        String sql = "SELECT rh.*, i.item_name, uc.name AS claimant_name, uv.name AS verifier_name " +
                "FROM recovery_history rh " +
                "JOIN items i ON rh.item_id = i.item_id " +
                "JOIN claims c ON rh.claim_id = c.claim_id " +
                "JOIN users uc ON c.claimant_id = uc.user_id " +
                "JOIN users uv ON rh.verified_by = uv.user_id " +
                "ORDER BY rh.recovered_at DESC";
        return jdbcTemplate.query(sql, recoveryRowMapper);
    }

    /**
     * MODULE 2 SYLLABUS: HashMap for Category Frequency Analytics.
     */
    public Map<String, Object> getDashboardStatistics() {
        Map<String, Object> stats = new HashMap<>();

        Long totalUsers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        Long totalLost = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM items WHERE report_type = 'LOST'",
                Long.class);
        Long totalFound = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM items WHERE report_type = 'FOUND'",
                Long.class);
        Long totalRecovered = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM items WHERE status = 'RECOVERED'",
                Long.class);
        Long pendingClaims = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM claims WHERE status = 'PENDING'",
                Long.class);
        Long approvedClaims = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM claims WHERE status = 'APPROVED'",
                Long.class);
        Long activeMatches = jdbcTemplate
                .queryForObject("SELECT COUNT(*) FROM matches WHERE match_status = 'SUGGESTED'", Long.class);

        stats.put("totalUsers", totalUsers != null ? totalUsers : 0);
        stats.put("totalLost", totalLost != null ? totalLost : 0);
        stats.put("totalFound", totalFound != null ? totalFound : 0);
        stats.put("totalRecovered", totalRecovered != null ? totalRecovered : 0);
        stats.put("pendingClaims", pendingClaims != null ? pendingClaims : 0);
        stats.put("approvedClaims", approvedClaims != null ? approvedClaims : 0);
        stats.put("activeMatches", activeMatches != null ? activeMatches : 0);

        // HashMap category frequency distribution
        List<Item> allItems = getAllReports();
        Map<String, Integer> categoryDistribution = new HashMap<>();
        for (Item item : allItems) {
            String cat = item.getCategory() != null ? item.getCategory() : "Other";
            categoryDistribution.put(cat, categoryDistribution.getOrDefault(cat, 0) + 1);
        }
        stats.put("categoryDistribution", categoryDistribution);
        return stats;
    }
}
