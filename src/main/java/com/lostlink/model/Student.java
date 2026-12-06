package com.lostlink.model;

import java.time.LocalDateTime;

/**
 * Concrete Class: Student
 * Demonstrates Inheritance and Method Overriding.
 */
public class Student extends User {

    public Student() {
        super();
        this.role = "ROLE_STUDENT";
    }

    public Student(Integer userId, String name, String email, String passwordHash,
                   String department, String rollNumber, String phone, LocalDateTime createdAt) {
        super(userId, name, email, passwordHash, "ROLE_STUDENT", department, rollNumber, phone, createdAt);
    }

    @Override
    public String getDashboardRedirect() {
        return "/dashboard";
    }
}

