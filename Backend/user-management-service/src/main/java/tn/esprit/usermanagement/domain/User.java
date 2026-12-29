package tn.esprit.usermanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String firstName;

    @Column(nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false, unique = true, length = 40)
    private String pseudo;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(unique = true, length = 255)
    private String keycloakSubject;

    @Column(nullable = false, length = 60)
    private String passwordHash;

    @Column(length = 500)
    private String profilePicture;

    @Column(length = 1000)
    private String bio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected User() {
    }

    public User(String firstName, String lastName, String pseudo, String email,
                String passwordHash, String profilePicture, String bio, Role role, UserStatus status) {
        this(firstName, lastName, pseudo, email, passwordHash, profilePicture, bio, role, status, null);
    }

    public User(String firstName, String lastName, String pseudo, String email,
                String passwordHash, String profilePicture, String bio, Role role, UserStatus status,
                String keycloakSubject) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.pseudo = pseudo;
        this.email = email;
        this.keycloakSubject = keycloakSubject;
        this.passwordHash = passwordHash;
        this.profilePicture = profilePicture;
        this.bio = bio;
        this.role = role;
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getPseudo() { return pseudo; }
    public String getEmail() { return email; }
    public String getKeycloakSubject() { return keycloakSubject; }
    public String getPasswordHash() { return passwordHash; }
    public String getProfilePicture() { return profilePicture; }
    public String getBio() { return bio; }
    public Role getRole() { return role; }
    public UserStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void update(String firstName, String lastName, String pseudo, String email,
                       String passwordHash, String profilePicture, String bio, Role role, UserStatus status) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.pseudo = pseudo;
        this.email = email;
        if (passwordHash != null) {
            this.passwordHash = passwordHash;
        }
        this.profilePicture = profilePicture;
        this.bio = bio;
        this.role = role;
        this.status = status;
    }

    public void linkToKeycloak(String subject, Role role) {
        this.keycloakSubject = subject;
        this.role = role;
    }

    public void updateProfile(String firstName, String lastName, String pseudo,
                              String profilePicture, String bio) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.pseudo = pseudo;
        this.profilePicture = profilePicture;
        this.bio = bio;
    }
}
