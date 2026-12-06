package com.lostlink;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * ------------------------------------------------------------------------
 * Course: 25CS2831 - Java Programming Lab
 * Project: LostLink (Campus Lost & Found Platform) - Spring Boot Web Elevation
 * Institution: Shiv Nadar University Chennai
 * Faculty Guide: Dr. S. Rajalakshmi
 * Team Members: Suryajith S V, Sham Nithish
 * ------------------------------------------------------------------------
 * Demonstrates:
 * - Module 1: Java Fundamentals (OOP, Inheritance, Dynamic Dispatch)
 * - Module 2: Java Collections (ArrayList, Comparable, Comparator, LinkedList,
 * HashMap)
 * - Module 3: Spring Boot Web Programming (MVC Controller, Thymeleaf)
 * - Module 4: Databases & JDBC (Connection Pooling via HikariCP, Atomic
 * Transactions)
 * - Module 5: Networking & Thread Basics (TCP Sockets, Multithreaded Workers)
 * ------------------------------------------------------------------------
 */
@SpringBootApplication
public class LostLinkApplication {

    public static void main(String[] args) {
        String dbHost = System.getenv().getOrDefault("DB_HOST", "localhost");
        int dbPort = 3306;
        try {
            dbPort = Integer.parseInt(System.getenv().getOrDefault("DB_PORT", "3306"));
        } catch (NumberFormatException ignored) {
        }
        verifyNetworkDatabaseConnectivity(dbHost, dbPort);
        SpringApplication.run(LostLinkApplication.class, args);
        System.out.println("==================================================================");
        System.out.println("   LOSTLINK SPRING BOOT APPLICATION LIVE ON http://localhost:" +
                System.getenv().getOrDefault("PORT", "8080"));
        System.out.println("   Shiv Nadar University - Java Lab (25CS2831)");
        System.out.println("==================================================================");
    }

    /**
     * SYLLABUS MODULE 5: Networking using Java
     * Demonstrates java.net.Socket TCP connection probe to MySQL server.
     */
    private static void verifyNetworkDatabaseConnectivity(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            System.out.printf("[JAVA NETWORKING] TCP Socket connected successfully to %s:%d%n", host, port);
        } catch (Exception e) {
            System.err.printf("[JAVA NETWORKING WARN] Could not reach %s:%d via Socket: %s%n", host, port,
                    e.getMessage());
        }
    }
}
