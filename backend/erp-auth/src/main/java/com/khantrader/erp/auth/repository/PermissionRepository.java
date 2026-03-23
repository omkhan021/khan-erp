package com.khantrader.erp.auth.repository;

import com.khantrader.erp.auth.entity.PermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link PermissionEntity} persistence operations.
 *
 * <p>Provides finder methods for permission management and module-level permission queries.</p>
 */
@Repository
public interface PermissionRepository extends JpaRepository<PermissionEntity, Long> {

    /**
     * Finds an active permission by its unique name.
     *
     * @param permissionName the permission identifier (e.g., {@code "GL_JOURNAL_POST"})
     * @return an {@link Optional} containing the permission if found and active
     */
    @Query("SELECT p FROM PermissionEntity p WHERE p.permissionName = :permissionName AND p.active = true")
    Optional<PermissionEntity> findByPermissionName(@Param("permissionName") String permissionName);

    /**
     * Finds all active permissions belonging to a specific module.
     *
     * @param module the module code (e.g., {@code "GL"}, {@code "AP"}, {@code "HR"})
     * @return list of permissions in the specified module
     */
    @Query("SELECT p FROM PermissionEntity p WHERE p.module = :module AND p.active = true ORDER BY p.permissionName")
    List<PermissionEntity> findByModule(@Param("module") String module);

    /**
     * Checks whether a permission with the given name exists.
     *
     * @param permissionName the permission name to check
     * @return {@code true} if the permission exists
     */
    boolean existsByPermissionName(String permissionName);

    /**
     * Finds all permissions assigned to a specific user through their roles.
     * Used to build the complete authority set for a user's JWT token.
     *
     * @param userId the user's primary key
     * @return list of all permissions transitively granted to the user via their roles
     */
    @Query("SELECT DISTINCT p FROM PermissionEntity p " +
           "JOIN p.roles r JOIN r.permissions rp " +
           "WHERE p.active = true AND r.id IN " +
           "(SELECT role.id FROM UserEntity u JOIN u.roles role WHERE u.id = :userId)")
    List<PermissionEntity> findPermissionsByUserId(@Param("userId") Long userId);
}
