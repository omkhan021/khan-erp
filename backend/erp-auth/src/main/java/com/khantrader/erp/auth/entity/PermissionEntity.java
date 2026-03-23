package com.khantrader.erp.auth.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Represents a fine-grained permission that can be granted to roles in the ERP system.
 *
 * <p>Permissions are the atomic units of access control. Each permission corresponds
 * to a specific action within a specific module (e.g., {@code GL_JOURNAL_POST},
 * {@code AP_INVOICE_CREATE}). They are grouped into {@link RoleEntity} objects and
 * assigned to users indirectly via roles.</p>
 *
 * <p>Permission naming convention: {@code MODULE_ENTITY_ACTION}</p>
 * <p>Examples:</p>
 * <ul>
 *   <li>{@code GL_JOURNAL_POST} — post journals in General Ledger</li>
 *   <li>{@code AP_INVOICE_CREATE} — create invoices in Accounts Payable</li>
 *   <li>{@code AR_RECEIPT_APPROVE} — approve receipts in Accounts Receivable</li>
 *   <li>{@code HR_PAYROLL_RUN} — run payroll in Human Resources</li>
 * </ul>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "permissions", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_permissions_name", columnNames = "permission_name")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.seq_permissions", allocationSize = 1)
public class PermissionEntity extends BaseEntity {

    /**
     * Unique permission identifier string. Used as the Spring Security authority
     * (e.g., {@code "GL_JOURNAL_POST"}). Must follow the MODULE_ENTITY_ACTION convention.
     */
    @Column(name = "permission_name", nullable = false, length = 100)
    private String permissionName;

    /**
     * The ERP module this permission belongs to (e.g., {@code "GL"}, {@code "AP"}, {@code "HR"}).
     */
    @Column(name = "module", nullable = false, length = 20)
    private String module;

    /**
     * Human-readable description of what this permission grants access to.
     */
    @Column(name = "description", length = 250)
    private String description;
}
