package com.example.taskmanagement.entity;

import jakarta.persistence.*; // Java package that provides classes, interfaces and annotations used by JPA (Java Persistence API).

import java.time.LocalDateTime;
import java.util.*;

@Entity // This Java class represents data that should be stored in the database.
// Hibernate manages this class and maps its fields to database columns.
@Table(name = "users") // This annotation specifies the name of the database table to which the entity should be mapped.
public class User {

    @Id  // Primary Key
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // Automatic value generation
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "user")
    private List<Task> tasks = new ArrayList<>();

    @PrePersist // before inserting the user into DB the hibernate will execute this
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public User() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<Task> getTasks() { return tasks; }
    public void setTasks(List<Task> tasks) { this.tasks = tasks; }
}