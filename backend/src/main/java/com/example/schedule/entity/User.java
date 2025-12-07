package com.example.schedule.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "user")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role; // ROLE_USER, ROLE_ADMIN
    
    @Column(nullable = true)
    private String nickname; // 昵称
    
    @Column(nullable = true, columnDefinition = "MEDIUMTEXT")
    private String avatar; // 头像URL或Base64
}
