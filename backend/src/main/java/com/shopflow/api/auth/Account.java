package com.shopflow.api.auth;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="accounts")
public class Account {
    public enum Role { ADMIN, STAFF }
    @Id private UUID id;
    @Column(nullable=false, unique=true) private String email;
    @Column(nullable=false) private String displayName;
    @Column(nullable=false) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role;
    @Column(nullable=false) private Instant createdAt;
    protected Account() {}
    public Account(String email, String displayName, String passwordHash, Role role) {
        this.id=UUID.randomUUID(); this.email=email; this.displayName=displayName;
        this.passwordHash=passwordHash; this.role=role; this.createdAt=Instant.now();
    }
    public UUID getId(){return id;} public String getEmail(){return email;}
    public String getDisplayName(){return displayName;} public String getPasswordHash(){return passwordHash;}
    public Role getRole(){return role;} public Instant getCreatedAt(){return createdAt;}
}
