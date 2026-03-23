package com.khantrader.erp.auth.repository;

import com.khantrader.erp.auth.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link UserEntity} persistence operations.
 *
 * <p>Provides finder methods for authentication and user management operations,
 * including lookup by username/email, failed attempt tracking, and last login updates.</p>
 */
@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    /**
     * Finds an active user by their username. Used during authentication.
     *
     * @param username the username to search for (case-sensitive)
     * @return an {@link Optional} containing the user if found and active
     */
    @Query("SELECT u FROM UserEntity u WHERE u.username = :username AND u.active = true")
    Optional<UserEntity> findByUsername(@Param("username") String username);

    /**
     * Finds an active user by their email address.
     *
     * @param email the email address to search for
     * @return an {@link Optional} containing the user if found and active
     */
    @Query("SELECT u FROM UserEntity u WHERE u.email = :email AND u.active = true")
    Optional<UserEntity> findByEmail(@Param("email") String email);

    /**
     * Checks whether a username is already taken (including inactive/deleted users).
     *
     * @param username the username to check
     * @return {@code true} if any user with this username exists
     */
    boolean existsByUsername(String username);

    /**
     * Checks whether an email address is already registered.
     *
     * @param email the email to check
     * @return {@code true} if any user with this email exists
     */
    boolean existsByEmail(String email);

    /**
     * Increments the failed login attempt counter for a user.
     * Used when an authentication attempt fails.
     *
     * @param username the username of the user who failed to authenticate
     */
    @Transactional
    @Modifying
    @Query("UPDATE UserEntity u SET u.failedAttempts = u.failedAttempts + 1 " +
           "WHERE u.username = :username")
    void incrementFailedAttempts(@Param("username") String username);

    /**
     * Resets the failed login attempts counter and records successful login timestamp.
     * Called after a successful authentication.
     *
     * @param username  the username of the user who authenticated successfully
     * @param loginTime the timestamp of the successful login
     */
    @Transactional
    @Modifying
    @Query("UPDATE UserEntity u SET u.failedAttempts = 0, u.lastLogin = :loginTime " +
           "WHERE u.username = :username")
    void resetFailedAttemptsAndUpdateLastLogin(@Param("username") String username,
                                               @Param("loginTime") Instant loginTime);

    /**
     * Locks a user account.
     *
     * @param username the username of the account to lock
     */
    @Transactional
    @Modifying
    @Query("UPDATE UserEntity u SET u.accountLocked = true WHERE u.username = :username")
    void lockAccount(@Param("username") String username);

    /**
     * Unlocks a user account and resets failed attempts.
     *
     * @param username the username of the account to unlock
     */
    @Transactional
    @Modifying
    @Query("UPDATE UserEntity u SET u.accountLocked = false, u.failedAttempts = 0 " +
           "WHERE u.username = :username")
    void unlockAccount(@Param("username") String username);
}
