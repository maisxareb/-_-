package com.example.bankcards.controller;

import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.dto.response.TransferResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Role;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.service.TransferService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private TransferService transferService;

    private ObjectMapper objectMapper;
    private TransferResponse transferResponse;
    private String testUserEmail = "testuser@example.com";

    @BeforeAll
    void createTestUser() {
        if (userRepository.findByEmail(testUserEmail).isEmpty()) {
            User testUser = User.builder()
                    .email(testUserEmail)
                    .password(passwordEncoder.encode("password123"))
                    .fullName("Test User")
                    .role(Role.ROLE_USER)
                    .enabled(true)
                    .build();
            userRepository.save(testUser);
        }
    }

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        transferResponse = TransferResponse.builder()
                .id(1L)
                .fromCardId(1L)
                .fromCardMasked("**** **** **** 1111")
                .toCardId(2L)
                .toCardMasked("**** **** **** 2222")
                .amount(new BigDecimal("100.00"))
                .transferDate(LocalDateTime.now())
                .description("Test transfer")
                .build();
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void transfer_ShouldExecuteTransfer() throws Exception {
        User user = userRepository.findByEmail(testUserEmail).orElseThrow();

        TransferRequest request = TransferRequest.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(new BigDecimal("100.00"))
                .description("Monthly transfer")
                .build();

        when(transferService.transferBetweenOwnCards(eq(user.getId()), any(TransferRequest.class)))
                .thenReturn(transferResponse);

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.fromCardId").value(1L))
                .andExpect(jsonPath("$.toCardId").value(2L));

        verify(transferService).transferBetweenOwnCards(eq(user.getId()), any(TransferRequest.class));
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void transfer_WithInvalidAmount_ShouldReturnBadRequest() throws Exception {
        TransferRequest request = TransferRequest.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(new BigDecimal("0.001"))
                .description("Invalid amount")
                .build();

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void transfer_WithNullCards_ShouldReturnBadRequest() throws Exception {
        TransferRequest request = TransferRequest.builder()
                .amount(new BigDecimal("100.00"))
                .build();

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void getUserTransfers_ShouldReturnPageOfTransfers() throws Exception {
        User user = userRepository.findByEmail(testUserEmail).orElseThrow();

        Page<TransferResponse> page = new PageImpl<>(List.of(transferResponse));
        when(transferService.getUserTransfers(eq(user.getId()), any(PageRequest.class))).thenReturn(page);

        mockMvc.perform(get("/transfers")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "transferDate")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(1L));
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void getTransferById_AsOwner_ShouldReturnTransfer() throws Exception {
        User user = userRepository.findByEmail(testUserEmail).orElseThrow();

        when(transferService.getTransferById(eq(1L), eq(user.getId()), eq(false))).thenReturn(transferResponse);

        mockMvc.perform(get("/transfers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.amount").value(100.00));
    }
}