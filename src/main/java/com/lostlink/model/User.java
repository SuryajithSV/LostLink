package com.lostlink.model;

import java.time.LocalDateTime;

/**
 * Abstract Base Class: User
 * 
 * Demonstrates Java OOP Principles:
 * 1. Abstraction: Abstract base class representing common campus actors.
 * 2. Encapsulation: Private instance fields with protected/public accessors.
 * 3. Polymorphism: Abstract method getDashboardRedirect() resolved at runtime.
 */
public abstract class User {

    protected Integer userId;
    protected String name;
    protected String email;
    protected String passwordHash;
    protected String role; // 'ROLE_STUDENT' or 'ROLE_ADMIN'
    protected String department;
    protected String rollNumber;
    protected String phone;
    protected LocalDateTime createdAt;

    // Default Constructor
    public User() {
    }

    // Parameterized Constructor
    public User(Integer userId, String name, String email, String passwordHash, String role,
                String department, String rollNumber, String phone, LocalDateTime createdAt) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.department = department;
        this.rollNumber = rollNumber;
        this.phone = phone;
        this.createdAt = createdAt;
    }

    // Polymorphic method overridden by subclasses
    public abstract String getDashboardRedirect();

    public boolean isAdmin() {
        return "ROLE_ADMIN".equalsIgnoreCase(this.role);
    }

    public boolean isStudent() {
        return "ROLE_STUDENT".equalsIgnoreCase(this.role);
    }

    // Encapsulation: Getters and Setters
    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getRollNumber() {
        return rollNumber;
    }

    public void setRollNumber(String rollNumber) {
        this.rollNumber = rollNumber;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

