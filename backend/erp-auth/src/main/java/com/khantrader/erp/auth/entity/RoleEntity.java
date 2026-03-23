package com.khantrader.erp.auth.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents a role in the ERP role-based access control (RBAC) model.
 *
 * <p>Roles are collections of {@link PermissionEntity} objects. Users are assigned roles,
 * and roles grant permissions. This two-level RBAC model allows flexible, maintainable
 * access control across all ERP modules.</p>
 *
 * <p>Standard ERP roles:</p>
 * <ul>
 *   <li>{@code ROLE_ADMIN} — full system access</li>
 *   <li>{@code ROLE_GL_USER} — General Ledger module access</li>
 *   <li>{@code ROLE_AP_USER} — Accounts Payable module access</li>
 *   <li>{@code ROLE_AR_USER} — Accounts Receivable module access</li>
 *   <li>{@code ROLE_FA_USER} — Fixed Assets module access</li>
 *   <li>{@code ROLE_HR_USER} — Human Resources module access</li>
 *   <li>{@code ROLE_REPORT_USER} — Reports module read access</li>
 * </ul>
 *
 * <p>Role names must be prefixed with {@code ROLE_} to be compatible with
 * Spring Security's {@code hasRole()} expressions.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "roles", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_roles_name", columnNames = "role_name")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.seq_roles", allocationSize = 1)
public class RoleEntity extends BaseEntity {

    /**
     * Spring Security-compatible role name. Must be prefixed with {@code ROLE_}
     * (e.g., {@code "ROLE_ADMIN"}, {@code "ROLE_GL_USER"}).
     */
    @Column(name = "role_name", nullable = false, length = 50)
    private String roleName;

    /**
     * Human-readable description of this role's purpose and scope.
     */
    @Column(name = "description", length = 250)
    private String description;

    /**
     * The set of permissions granted to users who hold this role.
     * Loaded eagerly to support Spring Security authority resolution.
     */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "role_permissions",
            schema = "ERP",
            joinColumns = @JoinColumn(name = "role_id",
                    foreignKey = @ForeignKey(name = "fk_role_perm_role")),
            inverseJoinColumns = @JoinColumn(name = "permission_id",
                    foreignKey = @ForeignKey(name = "fk_role_perm_permission"))
    )
    @Builder.Default
    private Set<PermissionEntity> permissions = new HashSet<>();
}
