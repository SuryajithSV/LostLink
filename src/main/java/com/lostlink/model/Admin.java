package com.lostlink.model;

import java.time.LocalDateTime;

/**
 * Concrete Class: Admin
 * Demonstrates Inheritance and Method Overriding.
 */
public class Admin extends User {

    private String adminLevel = "CAMPUS_ADMIN";

    public Admin() {
        super();
        this.role = "ROLE_ADMIN";
    }

    public Admin(Integer userId, String name, String email, String passwordHash,
                 String department, String phone, LocalDateTime createdAt) {
        super(userId, name, email, passwordHash, "ROLE_ADMIN", department, "ADMIN-01", phone, createdAt);
    }

    @Override
    public String getDashboardRedirect() {
        return "/admin";
    }

    public String getAdminLevel() {
        return adminLevel;
    }

    public void setAdminLevel(String adminLevel) {
        this.adminLevel = adminLevel;
    }
}

