package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import com.luxeStay.utp.domain.enumerate.AuthProvider;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.infrastructure.util.converter.AuthProviderConverter;
import com.luxeStay.utp.infrastructure.util.converter.UserRoleConverter;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad de usuario central. Soporta autenticación LOCAL (email/contraseña) y GOOGLE (OAuth2).
 * Roles: USER, HOTEL_MANAGER, ADMIN.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class User extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", length = 150, nullable = false, unique = true)
    private String email;

    /** Hash BCrypt (factor 12). NULL cuando auth_provider = GOOGLE. */
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "full_name", length = 120, nullable = false)
    private String fullName;

    @Column(name = "phone", length = 20)
    private String phone;

    @Convert(converter = UserRoleConverter.class)
    @Column(name = "role", nullable = false, length = 2)
    private UserRole role;

    @Convert(converter = AuthProviderConverter.class)
    @Column(name = "auth_provider", nullable = false, length = 2)
    private AuthProvider authProvider;

    /** ID único de Google OAuth2 (sub). NULL para usuarios LOCAL. */
    @Column(name = "google_id", length = 100, unique = true)
    private String googleId;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "is_email_verified", nullable = false)
    @Builder.Default
    private boolean emailVerified = false;

    @Column(name = "last_login_at")
    private OffsetDateTime lastLoginAt;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RefreshToken> refreshTokens = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Notification> notifications = new ArrayList<>();
}
