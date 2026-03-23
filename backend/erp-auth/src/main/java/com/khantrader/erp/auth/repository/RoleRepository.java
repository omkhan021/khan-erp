package com.khantrader.erp.auth.repository;

import com.khantrader.erp.auth.entity.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Set;

/**
 * Spring Data JPA repository for {@link RoleEntity} persistence operations.
 *
 * <p>Provides finder methods used during role assignment and Spring Security
 * authority resolution.</p>
 */
@Repository
public interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    /**
     * Finds an active role by its name.
     *
     * @param roleName the Spring Security role name (e.g., {@code "ROLE_ADMIN"})
     * @return an {@link Optional} containing the role if found and active
     */
    @Query("SELECT r FROM RoleEntity r WHERE r.roleName = :roleName AND r.active = true")
    Optional<RoleEntity> findByRoleName(@Param("roleName") String roleName);

    /**
     * Checks whether a role with the given name exists.
     *
     * @param roleName the role name to check
     * @return {@code true} if the role exists
     */
    boolean existsByRoleName(String roleName);

    /**
     * Finds all roles for a specific user by user ID.
     * Used to refresh user authorities without loading the full UserEntity.
     *
     * @param userId the user's primary key
     * @return a set of roles assigned to the user
     */
    @Query("SELECT r FROM RoleEntity r JOIN r.permissions p " +
           "WHERE r.active = true AND r.id IN " +
           "(SELECT ur.id FROM UserEntity u JOIN u.roles ur WHERE u.id = :userId)")
    Set<RoleEntity> findRolesByUserId(@Param("userId") Long userId);
}
