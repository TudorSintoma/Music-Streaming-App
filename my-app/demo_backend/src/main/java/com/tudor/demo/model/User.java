package com.tudor.demo.model;

import lombok.ToString;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

@Entity
@Data
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    // Not serialized: users are embedded in album, artist and playlist responses
    @JsonIgnore
    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @JsonIgnore
    @ToString.Exclude
    @Column(nullable = false)
    private String password;

    @Column(name = "image_path")
    private String imagePath;

    @Column(name = "wallpaper_path")
    private String wallpaperPath;

    @Column(name = "description", length = 10000)
    private String description;

    @Column(name = "role")
    private String role;

    public User(){

    }
    public User(String fullName, String email, String password) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
    }
}
