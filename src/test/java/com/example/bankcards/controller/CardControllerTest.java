package com.example.bankcards.controller;

import com.example.bankcards.dto.request.CardRequest;
import com.example.bankcards.dto.request.CardStatusUpdateRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.entity.enums.Role;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.service.BankCardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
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
import java.time.LocalDate;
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
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private BankCardService bankCardService;

    private ObjectMapper objectMapper;
    private CardResponse cardResponse;
    private String testUserEmail = "testuser@example.com";
    private String adminUserEmail = "admin@example.com";
    private Long testUserId;
    private Long adminUserId;

    @BeforeAll
    void createTestUsers() {
        User testUser = userRepository.findByEmail(testUserEmail).orElseGet(() ->
                User.builder()
                        .email(testUserEmail)
                        .password(passwordEncoder.encode("password123"))
                        .fullName("Test User")
                        .role(Role.ROLE_USER)
                        .enabled(true)
                        .build()
        );
        testUser = userRepository.save(testUser);
        testUserId = testUser.getId();

        User adminUser = userRepository.findByEmail(adminUserEmail).orElseGet(() ->
                User.builder()
                        .email(adminUserEmail)
                        .password(passwordEncoder.encode("password123"))
                        .fullName("Admin User")
                        .role(Role.ROLE_ADMIN)
                        .enabled(true)
                        .build()
        );
        adminUser = userRepository.save(adminUser);
        adminUserId = adminUser.getId();
    }

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        cardResponse = CardResponse.builder()
                .id(1L)
                .cardNumberMasked("**** **** **** 1234")
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.00"))
                .createdAt(LocalDateTime.now())
                .isExpired(false)
                .canTransact(true)
                .build();
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void getUserCards_ShouldReturnPageOfCards() throws Exception {
        Page<CardResponse> page = new PageImpl<>(List.of(cardResponse));
        when(bankCardService.getUserCards(eq(testUserId), any(PageRequest.class))).thenReturn(page);

        mockMvc.perform(get("/cards")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "createdAt")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(1L));

        verify(bankCardService).getUserCards(eq(testUserId), any(PageRequest.class));
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void getCardById_AsOwner_ShouldReturnCard() throws Exception {
        when(bankCardService.getCardById(eq(1L), eq(testUserId), eq(false))).thenReturn(cardResponse);

        mockMvc.perform(get("/cards/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(bankCardService).getCardById(eq(1L), eq(testUserId), eq(false));
    }

    @Test
    @WithUserDetails(value = "admin@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void getCardById_AsAdmin_ShouldReturnCard() throws Exception {
        when(bankCardService.getCardById(eq(1L), eq(adminUserId), eq(true))).thenReturn(cardResponse);

        mockMvc.perform(get("/cards/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));

        verify(bankCardService).getCardById(eq(1L), eq(adminUserId), eq(true));
    }

    @Test
    @WithUserDetails(value = "admin@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void createCard_AsAdmin_ShouldReturnCreatedCard() throws Exception {
        CardRequest request = CardRequest.builder()
                .cardNumber("4532015112830366")
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .initialBalance(new BigDecimal("500.00"))
                .build();

        when(bankCardService.createCard(eq(testUserId), any(CardRequest.class))).thenReturn(cardResponse);

        mockMvc.perform(post("/cards")
                        .param("userId", String.valueOf(testUserId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));

        verify(bankCardService).createCard(eq(testUserId), any(CardRequest.class));
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void createCard_AsUser_ShouldReturnForbidden() throws Exception {
        CardRequest request = CardRequest.builder()
                .cardNumber("4532015112830366")
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .initialBalance(new BigDecimal("500.00"))
                .build();

        mockMvc.perform(post("/cards")
                        .param("userId", String.valueOf(testUserId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        verify(bankCardService, never()).createCard(anyLong(), any());
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void updateCardStatus_AsOwner_ShouldUpdateStatus() throws Exception {
        CardStatusUpdateRequest request = CardStatusUpdateRequest.builder()
                .status(CardStatus.BLOCKED)
                .build();

        CardResponse updatedResponse = CardResponse.builder()
                .id(1L)
                .cardNumberMasked("**** **** **** 1234")
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(CardStatus.BLOCKED)
                .balance(new BigDecimal("1000.00"))
                .createdAt(LocalDateTime.now())
                .isExpired(false)
                .canTransact(false)
                .build();

        when(bankCardService.updateCardStatus(eq(1L), any(CardStatusUpdateRequest.class), eq(testUserId), eq(false)))
                .thenReturn(updatedResponse);

        mockMvc.perform(patch("/cards/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));

        verify(bankCardService).updateCardStatus(eq(1L), any(CardStatusUpdateRequest.class), eq(testUserId), eq(false));
    }

    @Test
    @WithUserDetails(value = "admin@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void deleteCard_AsAdmin_ShouldDeleteCard() throws Exception {
        doNothing().when(bankCardService).deleteCard(eq(1L), eq(adminUserId), eq(true));

        mockMvc.perform(delete("/cards/1"))
                .andExpect(status().isNoContent());

        verify(bankCardService, times(1)).deleteCard(eq(1L), eq(adminUserId), eq(true));
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void deleteCard_AsUser_ShouldReturnForbidden() throws Exception {
        mockMvc.perform(delete("/cards/1"))
                .andExpect(status().isForbidden());

        verify(bankCardService, never()).deleteCard(anyLong(), anyLong(), anyBoolean());
    }

    @Test
    @WithUserDetails(value = "admin@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void getAllCards_AsAdmin_ShouldReturnAllCards() throws Exception {
        Page<CardResponse> page = new PageImpl<>(List.of(cardResponse));
        when(bankCardService.getAllCards(any(PageRequest.class))).thenReturn(page);

        mockMvc.perform(get("/cards/admin/all")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(bankCardService).getAllCards(any(PageRequest.class));
    }

    @Test
    @WithUserDetails(value = "testuser@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void getAllCards_AsUser_ShouldReturnForbidden() throws Exception {
        mockMvc.perform(get("/cards/admin/all"))
                .andExpect(status().isForbidden());

        verify(bankCardService, never()).getAllCards(any());
    }

    @Test
    @WithUserDetails(value = "admin@example.com", userDetailsServiceBeanName = "customUserDetailsService")
    void updateCardStatus_AsAdmin_CanUpdateToAnyStatus() throws Exception {
        CardStatusUpdateRequest request = CardStatusUpdateRequest.builder()
                .status(CardStatus.ACTIVE)
                .build();

        when(bankCardService.updateCardStatus(eq(1L), any(CardStatusUpdateRequest.class), eq(adminUserId), eq(true)))
                .thenReturn(cardResponse);

        mockMvc.perform(patch("/cards/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(bankCardService).updateCardStatus(eq(1L), any(CardStatusUpdateRequest.class), eq(adminUserId), eq(true));
    }
}