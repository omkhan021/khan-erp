package com.khantrader.erp.auth.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * Represents an ERP system user with authentication and authorisation attributes.
 *
 * <p>Each user belongs to a {@link CompanyEntity}, ensuring that multi-company
 * deployments correctly scope user access. A user's effective permissions are the
 * union of permissions from all their assigned {@link RoleEntity} objects.</p>
 *
 * <p>Security features include:</p>
 * <ul>
 *   <li>BCrypt-hashed password storage (never plain text)</li>
 *   <li>Account locking after configurable number of failed login attempts</li>
 *   <li>Soft-disable without deleting the user record</li>
 *   <li>Last login timestamp tracking</li>
 * </ul>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "users", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_users_username", columnNames = "username"),
                @UniqueConstraint(name = "uk_users_email", columnNames = "email")
        },
        indexes = {
                @Index(name = "idx_users_username", columnList = "username"),
                @Index(name = "idx_users_company", columnList = "company_id")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.seq_users", allocationSize = 1)
public class UserEntity extends BaseEntity {

    /**
     * Unique login username. Case-sensitive. Used as the JWT subject claim.
     */
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    /**
     * Unique email address of the user.
     */
    @Column(name = "email", nullable = false, length = 100)
    private String email;

    /**
     * BCrypt-hashed password. Plain-text passwords are never stored.
     */
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    /**
     * Full display name of the user (first name + last name).
     */
    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    /**
     * The company this user belongs to. Determines data scope for multi-company setups.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_user_company"))
    private CompanyEntity company;

    /**
     * Whether the user account is enabled. Disabled users cannot log in.
     */
    @Column(name = "enabled", nullable = false)
    @Builder.Default
    private boolean enabled = true;

    /**
     * Whether the account is locked due to too many failed login attempts.
     * Locked accounts cannot log in until an administrator unlocks them.
     */
    @Column(name = "account_locked", nullable = false)
    @Builder.Default
    private boolean accountLocked = false;

    /**
     * Number of consecutive failed login attempts since last successful login.
     * When this reaches the configured maximum, the account is locked.
     */
    @Column(name = "failed_attempts", nullable = false)
    @Builder.Default
    private int failedAttempts = 0;

    /**
     * Timestamp of the most recent successful login. Used for audit and security analytics.
     */
    @Column(name = "last_login")
    private Instant lastLogin;

    /**
     * Roles assigned to this user. Loaded eagerly to support Spring Security authority resolution.
     */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            schema = "ERP",
            joinColumns = @JoinColumn(name = "user_id",
                    foreignKey = @ForeignKey(name = "fk_user_role_user")),
            inverseJoinColumns = @JoinColumn(name = "role_id",
                    foreignKey = @ForeignKey(name = "fk_user_role_role"))
    )
    @Builder.Default
    private Set<RoleEntity> roles = new HashSet<>();
}
