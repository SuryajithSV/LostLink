package com.lostlink.model;

import java.time.LocalDateTime;

/**
 * Model Class: Claim
 * Represents an ownership claim submitted by a student for a found item.
 */
public class Claim {

    private Integer claimId;
    private Integer matchId;
    private Integer foundItemId;
    private Integer claimantId;
    private String proofDescription;
    private String status; // "PENDING", "APPROVED", "REJECTED"
    private Integer reviewedBy;
    private String reviewComments;
    private LocalDateTime createdAt;

    // Helper fields for UI display
    private String claimantName;
    private String claimantEmail;
    private String claimantPhone;
    private String foundItemName;
    private String foundItemCategory;
    private String foundItemLocation;
    private String foundItemStorageLocation;
    private String foundItemImagePath;
    private String reviewerName;

    public Claim() {
    }

    public Claim(Integer claimId, Integer matchId, Integer foundItemId, Integer claimantId,
                 String proofDescription, String status, Integer reviewedBy,
                 String reviewComments, LocalDateTime createdAt) {
        this.claimId = claimId;
        this.matchId = matchId;
        this.foundItemId = foundItemId;
        this.claimantId = claimantId;
        this.proofDescription = proofDescription;
        this.status = status;
        this.reviewedBy = reviewedBy;
        this.reviewComments = reviewComments;
        this.createdAt = createdAt;
    }

    public boolean isPending() {
        return "PENDING".equalsIgnoreCase(this.status);
    }

    public boolean isApproved() {
        return "APPROVED".equalsIgnoreCase(this.status);
    }

    public boolean isRejected() {
        return "REJECTED".equalsIgnoreCase(this.status);
    }

    // Getters and Setters
    public Integer getClaimId() {
        return claimId;
    }

    public void setClaimId(Integer claimId) {
        this.claimId = claimId;
    }

    public Integer getMatchId() {
        return matchId;
    }

    public void setMatchId(Integer matchId) {
        this.matchId = matchId;
    }

    public Integer getFoundItemId() {
        return foundItemId;
    }

    public void setFoundItemId(Integer foundItemId) {
        this.foundItemId = foundItemId;
    }

    public Integer getClaimantId() {
        return claimantId;
    }

    public void setClaimantId(Integer claimantId) {
        this.claimantId = claimantId;
    }

    public String getProofDescription() {
        return proofDescription;
    }

    public void setProofDescription(String proofDescription) {
        this.proofDescription = proofDescription;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(Integer reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public String getReviewComments() {
        return reviewComments;
    }

    public void setReviewComments(String reviewComments) {
        this.reviewComments = reviewComments;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getClaimantName() {
        return claimantName;
    }

    public void setClaimantName(String claimantName) {
        this.claimantName = claimantName;
    }

    public String getClaimantEmail() {
        return claimantEmail;
    }

    public void setClaimantEmail(String claimantEmail) {
        this.claimantEmail = claimantEmail;
    }

    public String getClaimantPhone() {
        return claimantPhone;
    }

    public void setClaimantPhone(String claimantPhone) {
        this.claimantPhone = claimantPhone;
    }

    public String getFoundItemName() {
        return foundItemName;
    }

    public void setFoundItemName(String foundItemName) {
        this.foundItemName = foundItemName;
    }

    public String getFoundItemCategory() {
        return foundItemCategory;
    }

    public void setFoundItemCategory(String foundItemCategory) {
        this.foundItemCategory = foundItemCategory;
    }

    public String getFoundItemLocation() {
        return foundItemLocation;
    }

    public void setFoundItemLocation(String foundItemLocation) {
        this.foundItemLocation = foundItemLocation;
    }

    public String getFoundItemImagePath() {
        return foundItemImagePath;
    }

    public void setFoundItemImagePath(String foundItemImagePath) {
        this.foundItemImagePath = foundItemImagePath;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public String getFoundItemStorageLocation() {
        return foundItemStorageLocation;
    }

    public void setFoundItemStorageLocation(String foundItemStorageLocation) {
        this.foundItemStorageLocation = foundItemStorageLocation;
    }

    /**
     * Generates a deterministic, verifiable campus security handover code when approved.
     */
    public String getPickupCode() {
        if (!isApproved() || claimId == null) {
            return null;
        }
        int code = 1000 + ((claimId * 137 + (foundItemId != null ? foundItemId * 31 : 0)) % 8999);
        return "LL-" + code;
    }
}

