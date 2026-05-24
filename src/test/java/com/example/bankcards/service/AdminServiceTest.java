package com.example.bankcards.service;

import com.example.bankcards.dto.response.UserResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Role;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private BankCardRepository bankCardRepository;

    @InjectMocks
    private AdminService adminService;

    private User testUser;
    private Pageable pageable;

    @BeforeEach
    void setUp() {
        pageable = PageRequest.of(0, 10);

        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .fullName("Test User")
                .password("encodedPassword")
                .role(Role.ROLE_USER)
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void getAllUsers_ShouldReturnPageOfUserResponses() {
        Page<User> userPage = new PageImpl<>(List.of(testUser));
        when(userRepository.findAll(pageable)).thenReturn(userPage);
        when(bankCardRepository.findByUserId(anyLong())).thenReturn(List.of());

        Page<UserResponse> result = adminService.getAllUsers(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("test@example.com");
        assertThat(result.getContent().get(0).getFullName()).isEqualTo("Test User");
        verify(userRepository).findAll(pageable);
    }

    @Test
    void getUserById_WhenUserExists_ShouldReturnUserResponse() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(bankCardRepository.findByUserId(1L)).thenReturn(List.of());

        UserResponse result = adminService.getUserById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getCardsCount()).isEqualTo(0);
        verify(userRepository).findById(1L);
    }

    @Test
    void getUserById_WhenUserDoesNotExist_ShouldThrowResourceNotFoundException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.getUserById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found with id: 999");
        verify(userRepository).findById(999L);
    }

    @Test
    void toggleUserStatus_WhenUserExists_ShouldToggleEnabledStatus() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        assertThat(testUser.isEnabled()).isTrue();

        adminService.toggleUserStatus(1L);

        assertThat(testUser.isEnabled()).isFalse();
        verify(userRepository).save(testUser);
    }

    @Test
    void toggleUserStatus_WhenUserDoesNotExist_ShouldThrowResourceNotFoundException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.toggleUserStatus(999L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changeUserRole_WhenUserExists_ShouldChangeRole() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        assertThat(testUser.getRole()).isEqualTo(Role.ROLE_USER);

        adminService.changeUserRole(1L, Role.ROLE_ADMIN);

        assertThat(testUser.getRole()).isEqualTo(Role.ROLE_ADMIN);
        verify(userRepository).save(testUser);
    }

    @Test
    void changeUserRole_WhenUserDoesNotExist_ShouldThrowResourceNotFoundException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.changeUserRole(999L, Role.ROLE_ADMIN))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void mapToUserResponse_ShouldIncludeCorrectCardsCount() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(bankCardRepository.findByUserId(1L)).thenReturn(List.of(mock(), mock(), mock()));

        UserResponse result = adminService.getUserById(1L);

        assertThat(result.getCardsCount()).isEqualTo(3);
    }
}