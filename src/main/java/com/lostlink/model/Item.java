package com.lostlink.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;

/**
 * SYLLABUS MODULE 1 & 2 DEMONSTRATION:
 * 1. Abstraction: Abstract base class Item.
 * 2. Encapsulation: Protected fields with public getters/setters.
 * 3. Static Members: Static category array and static thread-safe item counter.
 * 4. Dynamic Method Dispatch: Abstract methods isClaimable(), getDisplayBadge(), getItemType().
 * 5. Comparable Interface: Natural ordering by reportDate (latest first).
 * 6. Comparator Interface: Explicit Comparators (BY_NAME, BY_DATE) for custom sorting.
 */
public abstract class Item implements Comparable<Item> {

    // 1. STATIC MEMBERS (Syllabus Module 1)
    public static final String[] DEFAULT_CATEGORIES = {
        "Electronics", "ID Cards", "Books & Study Material", "Keys", "Wallets & Bags", "Personal Belongings"
    };
    private static int totalItemsReported = 0;

    public static synchronized int incrementItemCounter() {
        return ++totalItemsReported;
    }

    public static synchronized int getTotalItemsReported() {
        return totalItemsReported;
    }

    // 2. COMPARATOR INTERFACE IMPLEMENTATIONS (Syllabus Module 2)
    public static final Comparator<Item> BY_NAME = (i1, i2) -> {
        if (i1 == null || i1.getItemName() == null) return 1;
        if (i2 == null || i2.getItemName() == null) return -1;
        return i1.getItemName().compareToIgnoreCase(i2.getItemName());
    };

    public static final Comparator<Item> BY_DATE = (i1, i2) -> {
        if (i1 == null || i1.getReportDate() == null) return 1;
        if (i2 == null || i2.getReportDate() == null) return -1;
        return i2.getReportDate().compareTo(i1.getReportDate()); // Descending (newest first)
    };

    // Protected fields accessible to subclasses (LostItem, FoundItem)
    protected Integer itemId;
    protected Integer userId;
    protected String itemName;
    protected String description;
    protected String category;
    protected String brand;
    protected String colour;
    protected String location;
    protected LocalDate reportDate;
    protected String reportType; // "LOST" or "FOUND"
    protected String imagePath;
    protected String status; // "ACTIVE", "CLAIMED", "RECOVERED", "WITHDRAWN"
    protected String storageLocation;
    protected LocalDateTime createdAt;

    // Transient helper fields for UI display
    protected String reporterName;
    protected String reporterEmail;
    protected String reporterPhone;

    public Item() {
    }

    public Item(Integer itemId, Integer userId, String itemName, String description,
                String category, String brand, String colour, String location,
                LocalDate reportDate, String reportType, String imagePath,
                String status, String storageLocation, LocalDateTime createdAt) {
        this.itemId = itemId;
        this.userId = userId;
        this.itemName = itemName;
        this.description = description;
        this.category = category;
        this.brand = brand;
        this.colour = colour;
        this.location = location;
        this.reportDate = reportDate;
        this.reportType = reportType;
        this.imagePath = imagePath;
        this.status = status;
        this.storageLocation = storageLocation;
        this.createdAt = createdAt;
    }

    // Abstract methods demonstrating Dynamic Method Dispatch (Runtime Polymorphism)
    public abstract boolean isClaimable();
    public abstract String getDisplayBadge();
    public abstract String getItemType();

    /**
     * Polymorphic description display: LostItem exposes description; FoundItem overrides
     * to mask sensitive identifying details in public listings.
     */
    public String getPublicDescription() {
        return description;
    }

    /**
     * Visual category icon helper for rich UI rendering.
     */
    public String getCategoryIcon() {
        if (category == null) return "📦";
        String c = category.toLowerCase();
        if (c.contains("electronic")) return "💻";
        if (c.contains("id") || c.contains("document")) return "🪪";
        if (c.contains("wallet") || c.contains("purse")) return "👛";
        if (c.contains("key")) return "🔑";
        if (c.contains("book") || c.contains("stationery")) return "📚";
        if (c.contains("bottle") || c.contains("tumbler")) return "🧴";
        if (c.contains("cloth") || c.contains("bag") || c.contains("accessor")) return "🎒";
        return "📦";
    }

    /**
     * Comparable implementation: Order newest items first (Natural Ordering).
     */
    @Override
    public int compareTo(Item other) {
        if (other == null || other.reportDate == null) {
            return -1;
        }
        if (this.reportDate == null) {
            return 1;
        }
        // Descending order (latest date first)
        int dateCompare = other.reportDate.compareTo(this.reportDate);
        if (dateCompare != 0) {
            return dateCompare;
        }
        if (this.itemId != null && other.itemId != null) {
            return other.itemId.compareTo(this.itemId);
        }
        return 0;
    }

    // Getters and Setters
    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getColour() {
        return colour;
    }

    public void setColour(String colour) {
        this.colour = colour;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    public String getReportType() {
        return reportType;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStorageLocation() {
        return storageLocation;
    }

    public void setStorageLocation(String storageLocation) {
        this.storageLocation = storageLocation;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }

    public String getReporterEmail() {
        return reporterEmail;
    }

    public void setReporterEmail(String reporterEmail) {
        this.reporterEmail = reporterEmail;
    }

    public String getReporterPhone() {
        return reporterPhone;
    }

    public void setReporterPhone(String reporterPhone) {
        this.reporterPhone = reporterPhone;
    }
}

