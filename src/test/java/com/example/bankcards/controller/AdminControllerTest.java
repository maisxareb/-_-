package com.example.bankcards.controller;

import com.example.bankcards.dto.response.UserResponse;
import com.example.bankcards.entity.enums.Role;
import com.example.bankcards.service.AdminService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private AdminService adminService;

    @InjectMocks
    private AdminController adminController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private UserResponse userResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(adminController).build();
        objectMapper = new ObjectMapper();

        userResponse = UserResponse.builder()
                .id(1L)
                .email("user@example.com")
                .fullName("Test User")
                .role("ROLE_USER")
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .cardsCount(2)
                .build();
    }

    @Test
    void getAllUsers_ShouldReturnPageOfUsers() throws Exception {
        Page<UserResponse> page = new PageImpl<>(List.of(userResponse));
        when(adminService.getAllUsers(any(PageRequest.class))).thenReturn(page);

        mockMvc.perform(get("/admin/users")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "createdAt")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.pageNumber").value(0));

        verify(adminService).getAllUsers(any(PageRequest.class));
    }

    @Test
    void getUserById_ShouldReturnUser() throws Exception {
        when(adminService.getUserById(1L)).thenReturn(userResponse);

        mockMvc.perform(get("/admin/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.email").value("user@example.com"));

        verify(adminService).getUserById(1L);
    }

    @Test
    void toggleUserStatus_ShouldReturnNoContent() throws Exception {
        doNothing().when(adminService).toggleUserStatus(1L);

        mockMvc.perform(patch("/admin/users/1/toggle-status"))
                .andExpect(status().isNoContent());

        verify(adminService).toggleUserStatus(1L);
    }

    @Test
    void changeUserRole_ShouldReturnNoContent() throws Exception {
        doNothing().when(adminService).changeUserRole(1L, Role.ROLE_ADMIN);

        mockMvc.perform(patch("/admin/users/1/role")
                        .param("role", "ROLE_ADMIN"))
                .andExpect(status().isNoContent());

        verify(adminService).changeUserRole(1L, Role.ROLE_ADMIN);
    }
}