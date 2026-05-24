package com.example.bankcards.config;

import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Role;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@TestConfiguration
public class TestSecurityConfig {

    @Bean
    @Primary
    public UserDetailsService testUserDetailsService() {
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .password("password")
                .fullName("Test User")
                .role(Role.ROLE_USER)
                .enabled(true)
                .build();

        User admin = User.builder()
                .id(999L)
                .email("admin@example.com")
                .password("password")
                .fullName("Admin User")
                .role(Role.ROLE_ADMIN)
                .enabled(true)
                .build();

        return new InMemoryUserDetailsManager(user, admin);
    }
}