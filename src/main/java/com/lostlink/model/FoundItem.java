package com.lostlink.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Concrete Class: FoundItem
 * Extends Item, representing items reported found by finders.
 * Implements sensitive detail masking to prevent fraudulent claims.
 */
public class FoundItem extends Item {

    public FoundItem() {
        super();
        this.reportType = "FOUND";
    }

    public FoundItem(Integer itemId, Integer userId, String itemName, String description,
                     String category, String brand, String colour, String location,
                     LocalDate reportDate, String imagePath, String status,
                     String storageLocation, LocalDateTime createdAt) {
        super(itemId, userId, itemName, description, category, brand, colour, location,
              reportDate, "FOUND", imagePath, status, storageLocation, createdAt);
    }

    @Override
    public boolean isClaimable() {
        return "ACTIVE".equalsIgnoreCase(this.status);
    }

    @Override
    public String getDisplayBadge() {
        return "FOUND";
    }

    @Override
    public String getItemType() {
        return "FOUND";
    }

    @Override
    public String getPublicDescription() {
        return getPublicMaskedDescription();
    }

    /**
     * Module 3 Requirement: Mask sensitive identifying details (like serial numbers,
     * specific engravings, sticker details) in public listings to prevent fraudulent claims.
     */
    public String getPublicMaskedDescription() {
        if (description == null || description.length() < 30) {
            return description;
        }
        // Expose the first 28 characters, mask subsequent identifying features for public view
        return description.substring(0, Math.min(description.length(), 28)) + "... [Identifying marks masked for verification]";
    }
}

