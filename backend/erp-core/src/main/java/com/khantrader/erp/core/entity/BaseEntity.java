package com.khantrader.erp.core.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.Instant;

/**
 * Abstract base entity providing common audit fields and optimistic locking for all
 * persistent entities in the Khan Trader ERP system.
 *
 * <p>All entities must extend this class to inherit audit trail functionality
 * (createdAt, updatedAt, createdBy, updatedBy), soft-delete support via the
 * {@code active} flag, and optimistic locking via the {@code version} field.</p>
 *
 * <p>The {@code id} field uses a named Oracle sequence generator. Each concrete
 * subclass must provide a {@link SequenceGenerator} annotation that maps the
 * {@code "base_seq"} generator name to the actual Oracle sequence for that table.</p>
 */
@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity implements Serializable {

    /**
     * Primary key. Uses Oracle sequences for performance and scalability.
     * Concrete subclasses must declare a {@code @SequenceGenerator} named
     * {@code "base_seq"} pointing to the table-specific Oracle sequence.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "base_seq")
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * Timestamp of record creation. Populated automatically by Spring Data Auditing.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Timestamp of the most recent update. Populated automatically by Spring Data Auditing.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * Username or system identifier of the user who created this record.
     * Populated automatically by Spring Data Auditing via {@link org.springframework.data.domain.AuditorAware}.
     */
    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false, length = 100)
    private String createdBy;

    /**
     * Username or system identifier of the user who last modified this record.
     * Populated automatically by Spring Data Auditing via {@link org.springframework.data.domain.AuditorAware}.
     */
    @LastModifiedBy
    @Column(name = "updated_by", nullable = false, length = 100)
    private String updatedBy;

    /**
     * Soft-delete flag. When {@code false}, the record is logically deleted
     * and should be excluded from all business queries. Defaults to {@code true}.
     */
    @Column(name = "active", nullable = false)
    private boolean active = true;

    /**
     * Optimistic locking version counter managed by JPA/Hibernate.
     * Prevents lost-update anomalies in concurrent scenarios.
     */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
