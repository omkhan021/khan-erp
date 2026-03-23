package com.khantrader.erp.auth.service;

import com.khantrader.erp.auth.entity.UserEntity;
import com.khantrader.erp.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Spring Security {@link UserDetailsService} implementation that loads user authentication
 * data from the ERP database.
 *
 * <p>This service is invoked by Spring Security during the authentication process.
 * It loads the user by username and assembles a {@link UserDetails} object with the full
 * set of granted authorities derived from the user's roles and permissions.</p>
 *
 * <p>Authorities are constructed as follows:</p>
 * <ul>
 *   <li>Each {@code RoleEntity.roleName} becomes a {@link SimpleGrantedAuthority}
 *       (e.g., {@code "ROLE_ADMIN"})</li>
 *   <li>Each {@code PermissionEntity.permissionName} from all assigned roles becomes
 *       a {@link SimpleGrantedAuthority} (e.g., {@code "GL_JOURNAL_POST"})</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Loads the user by username and builds a Spring Security {@link UserDetails} instance.
     *
     * <p>The returned {@link UserDetails} includes:</p>
     * <ul>
     *   <li>Username and BCrypt-hashed password for authentication</li>
     *   <li>Account status flags: enabled, account not locked</li>
     *   <li>All role authorities (prefixed {@code ROLE_})</li>
     *   <li>All permission authorities (unprefixed, e.g., {@code GL_JOURNAL_POST})</li>
     * </ul>
     *
     * @param username the username identifying the user
     * @return the fully populated {@link UserDetails} object
     * @throws UsernameNotFoundException if no active user with the given username exists
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Authentication attempt for unknown username: {}", username);
                    return new UsernameNotFoundException(
                            "User not found with username: " + username);
                });

        List<GrantedAuthority> authorities = buildAuthorities(user);

        log.debug("Loaded user '{}' with {} authorities", username, authorities.size());

        return User.builder()
                .username(user.getUsername())
                .password(user.getPasswordHash())
                .disabled(!user.isEnabled())
                .accountLocked(user.isAccountLocked())
                .accountExpired(false)
                .credentialsExpired(false)
                .authorities(authorities)
                .build();
    }

    /**
     * Builds the complete list of {@link GrantedAuthority} objects for the given user.
     *
     * <p>Iterates over the user's roles, adds the role name as an authority,
     * and then adds each permission from that role as an individual authority.</p>
     *
     * @param user the user entity with eagerly loaded roles and permissions
     * @return a list of all authorities (roles + permissions) for the user
     */
    private List<GrantedAuthority> buildAuthorities(UserEntity user) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        user.getRoles().forEach(role -> {
            // Add the role itself as an authority
            authorities.add(new SimpleGrantedAuthority(role.getRoleName()));

            // Add each permission from this role
            role.getPermissions().forEach(permission ->
                    authorities.add(new SimpleGrantedAuthority(permission.getPermissionName()))
            );
        });

        return authorities;
    }
}
