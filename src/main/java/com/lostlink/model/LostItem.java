package com.lostlink.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Concrete Class: LostItem
 * Extends Item, representing items reported lost by students.
 */
public class LostItem extends Item {

    public LostItem() {
        super();
        this.reportType = "LOST";
    }

    public LostItem(Integer itemId, Integer userId, String itemName, String description,
                    String category, String brand, String colour, String location,
                    LocalDate reportDate, String imagePath, String status, LocalDateTime createdAt) {
        super(itemId, userId, itemName, description, category, brand, colour, location,
              reportDate, "LOST", imagePath, status, null, createdAt);
    }

    @Override
    public boolean isClaimable() {
        // Lost items cannot be claimed by others; only found items can be claimed
        return false;
    }

    @Override
    public String getDisplayBadge() {
        return "LOST";
    }

    @Override
    public String getItemType() {
        return "LOST";
    }
}

