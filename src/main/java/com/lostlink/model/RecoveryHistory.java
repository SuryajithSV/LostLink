package com.lostlink.model;

import java.time.LocalDateTime;

/**
 * Model Class: RecoveryHistory
 * Audit log recording the successful resolution and handover of a recovered item.
 */
public class RecoveryHistory {

    private Integer recoveryId;
    private Integer claimId;
    private Integer itemId;
    private LocalDateTime recoveredAt;
    private Integer verifiedBy;

    // Helper display fields
    private String itemName;
    private String claimantName;
    private String verifierName;

    public RecoveryHistory() {
    }

    public RecoveryHistory(Integer recoveryId, Integer claimId, Integer itemId,
                           LocalDateTime recoveredAt, Integer verifiedBy) {
        this.recoveryId = recoveryId;
        this.claimId = claimId;
        this.itemId = itemId;
        this.recoveredAt = recoveredAt;
        this.verifiedBy = verifiedBy;
    }

    // Getters and Setters
    public Integer getRecoveryId() {
        return recoveryId;
    }

    public void setRecoveryId(Integer recoveryId) {
        this.recoveryId = recoveryId;
    }

    public Integer getClaimId() {
        return claimId;
    }

    public void setClaimId(Integer claimId) {
        this.claimId = claimId;
    }

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public LocalDateTime getRecoveredAt() {
        return recoveredAt;
    }

    public void setRecoveredAt(LocalDateTime recoveredAt) {
        this.recoveredAt = recoveredAt;
    }

    public Integer getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(Integer verifiedBy) {
        this.verifiedBy = verifiedBy;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getClaimantName() {
        return claimantName;
    }

    public void setClaimantName(String claimantName) {
        this.claimantName = claimantName;
    }

    public String getVerifierName() {
        return verifierName;
    }

    public void setVerifierName(String verifierName) {
        this.verifierName = verifierName;
    }
}

