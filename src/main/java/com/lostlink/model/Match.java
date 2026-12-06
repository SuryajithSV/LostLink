package com.lostlink.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Model Class: Match
 * Represents an automated rule-based similarity match between a LostItem and a FoundItem.
 * Implements Comparable<Match> to rank strongest matches first.
 */
public class Match implements Comparable<Match> {

    private Integer matchId;
    private Integer lostItemId;
    private Integer foundItemId;
    private int matchScore;
    private String matchStatus; // "SUGGESTED", "CLAIMED", "DISMISSED"
    private LocalDateTime createdAt;

    // Lost item display details
    private Integer lostUserId;
    private String lostUserName;
    private String lostItemName;
    private String lostItemCategory;
    private String lostItemBrand;
    private String lostItemColour;
    private String lostItemLocation;
    private LocalDate lostItemDate;
    private String lostItemImagePath;

    // Found item display details
    private Integer foundUserId;
    private String foundUserName;
    private String foundItemName;
    private String foundItemCategory;
    private String foundItemBrand;
    private String foundItemColour;
    private String foundItemLocation;
    private String foundItemStorageLocation;
    private String foundItemMaskedDescription;
    private LocalDate foundItemDate;
    private String foundItemImagePath;
    private String foundItemStatus;

    // Detailed score breakdown explanations
    private List<String> matchReasons = new ArrayList<>();

    public Match() {
    }

    public Match(Integer lostItemId, Integer foundItemId, int matchScore, String matchStatus) {
        this.lostItemId = lostItemId;
        this.foundItemId = foundItemId;
        this.matchScore = matchScore;
        this.matchStatus = matchStatus;
    }

    @Override
    public int compareTo(Match other) {
        if (other == null) return -1;
        int scoreCmp = Integer.compare(other.matchScore, this.matchScore);
        if (scoreCmp != 0) return scoreCmp;
        if (this.createdAt != null && other.createdAt != null) {
            return other.createdAt.compareTo(this.createdAt);
        }
        return 0;
    }

    public String getStrengthLabel() {
        if (matchScore >= 75) return "STRONG MATCH";
        if (matchScore >= 55) return "GOOD MATCH";
        return "POSSIBLE MATCH";
    }

    public String getStrengthBadgeClass() {
        if (matchScore >= 75) return "badge-strong";
        if (matchScore >= 55) return "badge-possible";
        return "badge-low";
    }

    public String getBarFillClass() {
        if (matchScore >= 75) return "fill-strong";
        if (matchScore >= 55) return "fill-possible";
        return "fill-low";
    }

    // Getters and Setters
    public Integer getMatchId() { return matchId; }
    public void setMatchId(Integer matchId) { this.matchId = matchId; }

    public Integer getLostItemId() { return lostItemId; }
    public void setLostItemId(Integer lostItemId) { this.lostItemId = lostItemId; }

    public Integer getFoundItemId() { return foundItemId; }
    public void setFoundItemId(Integer foundItemId) { this.foundItemId = foundItemId; }

    public int getMatchScore() { return matchScore; }
    public void setMatchScore(int matchScore) { this.matchScore = matchScore; }

    public String getMatchStatus() { return matchStatus; }
    public void setMatchStatus(String matchStatus) { this.matchStatus = matchStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Integer getLostUserId() { return lostUserId; }
    public void setLostUserId(Integer lostUserId) { this.lostUserId = lostUserId; }

    public String getLostUserName() { return lostUserName; }
    public void setLostUserName(String lostUserName) { this.lostUserName = lostUserName; }

    public String getLostItemName() { return lostItemName; }
    public void setLostItemName(String lostItemName) { this.lostItemName = lostItemName; }

    public String getLostItemCategory() { return lostItemCategory; }
    public void setLostItemCategory(String lostItemCategory) { this.lostItemCategory = lostItemCategory; }

    public String getLostItemBrand() { return lostItemBrand; }
    public void setLostItemBrand(String lostItemBrand) { this.lostItemBrand = lostItemBrand; }

    public String getLostItemColour() { return lostItemColour; }
    public void setLostItemColour(String lostItemColour) { this.lostItemColour = lostItemColour; }

    public String getLostItemLocation() { return lostItemLocation; }
    public void setLostItemLocation(String lostItemLocation) { this.lostItemLocation = lostItemLocation; }

    public LocalDate getLostItemDate() { return lostItemDate; }
    public void setLostItemDate(LocalDate lostItemDate) { this.lostItemDate = lostItemDate; }

    public String getLostItemImagePath() { return lostItemImagePath; }
    public void setLostItemImagePath(String lostItemImagePath) { this.lostItemImagePath = lostItemImagePath; }

    public Integer getFoundUserId() { return foundUserId; }
    public void setFoundUserId(Integer foundUserId) { this.foundUserId = foundUserId; }

    public String getFoundUserName() { return foundUserName; }
    public void setFoundUserName(String foundUserName) { this.foundUserName = foundUserName; }

    public String getFoundItemName() { return foundItemName; }
    public void setFoundItemName(String foundItemName) { this.foundItemName = foundItemName; }

    public String getFoundItemCategory() { return foundItemCategory; }
    public void setFoundItemCategory(String foundItemCategory) { this.foundItemCategory = foundItemCategory; }

    public String getFoundItemBrand() { return foundItemBrand; }
    public void setFoundItemBrand(String foundItemBrand) { this.foundItemBrand = foundItemBrand; }

    public String getFoundItemColour() { return foundItemColour; }
    public void setFoundItemColour(String foundItemColour) { this.foundItemColour = foundItemColour; }

    public String getFoundItemLocation() { return foundItemLocation; }
    public void setFoundItemLocation(String foundItemLocation) { this.foundItemLocation = foundItemLocation; }

    public String getFoundItemStorageLocation() { return foundItemStorageLocation; }
    public void setFoundItemStorageLocation(String foundItemStorageLocation) { this.foundItemStorageLocation = foundItemStorageLocation; }

    public String getFoundItemMaskedDescription() { return foundItemMaskedDescription; }
    public void setFoundItemMaskedDescription(String foundItemMaskedDescription) { this.foundItemMaskedDescription = foundItemMaskedDescription; }

    public LocalDate getFoundItemDate() { return foundItemDate; }
    public void setFoundItemDate(LocalDate foundItemDate) { this.foundItemDate = foundItemDate; }

    public String getFoundItemImagePath() { return foundItemImagePath; }
    public void setFoundItemImagePath(String foundItemImagePath) { this.foundItemImagePath = foundItemImagePath; }

    public String getFoundItemStatus() { return foundItemStatus; }
    public void setFoundItemStatus(String foundItemStatus) { this.foundItemStatus = foundItemStatus; }

    public List<String> getMatchReasons() { return matchReasons; }
    public void setMatchReasons(List<String> matchReasons) { this.matchReasons = matchReasons; }
}
