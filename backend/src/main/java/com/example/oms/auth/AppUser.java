package com.example.oms.auth;

import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @NoArgsConstructor
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(unique = true, nullable = false) private String email;
    private String passwordHash;
    private String role;

    public AppUser(String email, String passwordHash, String role) {
        this.email = email; this.passwordHash = passwordHash; this.role = role;
    }
}
