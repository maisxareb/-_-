package com.example.bankcards.util;

import com.example.bankcards.entity.User;
import lombok.experimental.UtilityClass;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

@UtilityClass
public class SecurityUtils {

    public Optional<UserDetails> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserDetails) {
            return Optional.of((UserDetails) authentication.getPrincipal());
        }
        return Optional.empty();
    }

    public Optional<String> getCurrentUserEmail() {
        return getCurrentUser().map(UserDetails::getUsername);
    }

    public Optional<Long> getCurrentUserId() {
        return getCurrentUser()
                .filter(user -> user instanceof User)
                .map(user -> ((User) user).getId());
    }

    public boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && !(authentication.getPrincipal() instanceof String);
    }

    public boolean isAdmin() {
        return getCurrentUser()
                .map(user -> user.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))
                .orElse(false);
    }

    public boolean isUser() {
        return getCurrentUser()
                .map(user -> user.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_USER")))
                .orElse(false);
    }

    public boolean isOwnerOrAdmin(Long userId) {
        if (isAdmin()) return true;

        return getCurrentUserId()
                .map(currentUserId -> currentUserId.equals(userId))
                .orElse(false);
    }
}