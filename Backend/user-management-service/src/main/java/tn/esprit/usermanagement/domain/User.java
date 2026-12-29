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

    @Column(nullable = false, unique = true, updatable = false, length = 36)
    private String keycloakId;

    @Column(nullable = false, length = 80)
    private String firstName;

    @Column(nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false, unique = true, length = 40)
    private String pseudo;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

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

    public User(String keycloakId, String firstName, String lastName, String pseudo,
                String email, Role role) {
        this.keycloakId = keycloakId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.pseudo = pseudo;
        this.email = email;
        this.role = role;
        this.status = UserStatus.ACTIVE;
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
    public String getKeycloakId() { return keycloakId; }
    public String getProfilePicture() { return profilePicture; }
    public String getBio() { return bio; }
    public Role getRole() { return role; }
    public UserStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void updateProfile(String firstName, String lastName, String pseudo,
                              String profilePicture, String bio) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.pseudo = pseudo;
        this.profilePicture = profilePicture;
        this.bio = bio;
    }

    /** Email et rôle viennent de Keycloak. */
    public void syncFromKeycloak(String email, Role role) {
        this.email = email;
        this.role = role;
    }

    public void changeStatus(UserStatus status) {
        this.status = status;
    }
}
