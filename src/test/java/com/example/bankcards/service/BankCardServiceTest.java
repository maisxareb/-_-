package com.example.bankcards.service;

import com.example.bankcards.dto.request.CardRequest;
import com.example.bankcards.dto.request.CardStatusUpdateRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.entity.enums.Role;
import com.example.bankcards.exception.CardBlockedException;
import com.example.bankcards.exception.CardExpiredException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.exception.UnauthorizedAccessException;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.EncryptionService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BankCardServiceTest {

    @Mock
    private BankCardRepository bankCardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EncryptionService encryptionService;

    @InjectMocks
    private BankCardService bankCardService;

    private User testUser;
    private BankCard testCard;
    private CardRequest validCardRequest;
    private final String validCardNumber = "4532015112830366";
    private final String encryptedNumber = "encrypted123";
    private final String maskedNumber = "**** **** **** 0366";

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .fullName("Test User")
                .role(Role.ROLE_USER)
                .enabled(true)
                .build();

        testCard = BankCard.builder()
                .id(1L)
                .cardNumberEncrypted(encryptedNumber)
                .cardNumberMasked(maskedNumber)
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.00"))
                .user(testUser)
                .createdAt(LocalDateTime.now())
                .build();

        validCardRequest = CardRequest.builder()
                .cardNumber(validCardNumber)
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .initialBalance(new BigDecimal("500.00"))
                .build();
    }

    @Test
    void createCard_WithValidData_ShouldCreateCard() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(encryptionService.encrypt(validCardNumber)).thenReturn(encryptedNumber);
        when(encryptionService.maskCardNumber(validCardNumber)).thenReturn(maskedNumber);
        when(bankCardRepository.findByCardNumberEncrypted(encryptedNumber)).thenReturn(Optional.empty());
        when(bankCardRepository.save(any(BankCard.class))).thenReturn(testCard);

        CardResponse result = bankCardService.createCard(1L, validCardRequest);

        assertThat(result).isNotNull();
        assertThat(result.getCardNumberMasked()).isEqualTo(maskedNumber);
        assertThat(result.getStatus()).isEqualTo(CardStatus.ACTIVE);
        verify(bankCardRepository).save(any(BankCard.class));
    }

    @Test
    void createCard_WithInvalidLuhnNumber_ShouldThrowException() {
        CardRequest invalidRequest = CardRequest.builder()
                .cardNumber("1234567890123456")
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> bankCardService.createCard(1L, invalidRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid card number");
        verify(bankCardRepository, never()).save(any());
    }

    @Test
    void createCard_WithExpiredExpiryDate_ShouldThrowException() {
        CardRequest expiredRequest = CardRequest.builder()
                .cardNumber(validCardNumber)
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().minusDays(1))
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> bankCardService.createCard(1L, expiredRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Expiry date must be in the future");
        verify(bankCardRepository, never()).save(any());
    }

    @Test
    void createCard_WhenUserNotFound_ShouldThrowException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bankCardService.createCard(999L, validCardRequest))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(bankCardRepository, never()).save(any());
    }

    @Test
    void getUserCards_ShouldReturnPageOfCardResponses() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<BankCard> cardPage = new PageImpl<>(List.of(testCard));
        when(bankCardRepository.findByUserId(1L, pageable)).thenReturn(cardPage);

        Page<CardResponse> result = bankCardService.getUserCards(1L, pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(1L);
        verify(bankCardRepository).findByUserId(1L, pageable);
    }

    @Test
    void getCardById_AsOwner_ShouldReturnCard() {
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        CardResponse result = bankCardService.getCardById(1L, 1L, false);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getCardById_AsAdmin_ShouldReturnCardEvenIfNotOwner() {
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        CardResponse result = bankCardService.getCardById(1L, 999L, true);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getCardById_WhenNotOwnerAndNotAdmin_ShouldThrowUnauthorizedException() {
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        assertThatThrownBy(() -> bankCardService.getCardById(1L, 999L, false))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void getCardById_WhenCardNotFound_ShouldThrowException() {
        when(bankCardRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bankCardService.getCardById(999L, 1L, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateCardStatus_AsUserBlockingOwnCard_ShouldBlock() {
        CardStatusUpdateRequest request = CardStatusUpdateRequest.builder()
                .status(CardStatus.BLOCKED)
                .build();
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        when(bankCardRepository.save(any(BankCard.class))).thenReturn(testCard);

        CardResponse result = bankCardService.updateCardStatus(1L, request, 1L, false);

        assertThat(result.getStatus()).isEqualTo(CardStatus.BLOCKED);
        verify(bankCardRepository).save(testCard);
    }

    @Test
    void updateCardStatus_AsUserTryingToActivate_ShouldThrowException() {
        CardStatusUpdateRequest request = CardStatusUpdateRequest.builder()
                .status(CardStatus.ACTIVE)
                .build();
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        assertThatThrownBy(() -> bankCardService.updateCardStatus(1L, request, 1L, false))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void updateCardStatus_AsAdmin_ShouldUpdateAnyStatus() {
        CardStatusUpdateRequest request = CardStatusUpdateRequest.builder()
                .status(CardStatus.ACTIVE)
                .build();
        testCard.setStatus(CardStatus.BLOCKED);
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        when(bankCardRepository.save(any(BankCard.class))).thenReturn(testCard);

        CardResponse result = bankCardService.updateCardStatus(1L, request, 1L, true);

        assertThat(result.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    void deleteCard_AsOwner_ShouldDelete() {
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        doNothing().when(bankCardRepository).delete(testCard);

        bankCardService.deleteCard(1L, 1L, false);

        verify(bankCardRepository).delete(testCard);
    }

    @Test
    void deleteCard_AsAdmin_ShouldDeleteAnyCard() {
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        doNothing().when(bankCardRepository).delete(testCard);

        bankCardService.deleteCard(1L, 999L, true);

        verify(bankCardRepository).delete(testCard);
    }

    @Test
    void deleteCard_WhenNotOwnerAndNotAdmin_ShouldThrowException() {
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        assertThatThrownBy(() -> bankCardService.deleteCard(1L, 999L, false))
                .isInstanceOf(UnauthorizedAccessException.class);
        verify(bankCardRepository, never()).delete(any());
    }

    @Test
    void validateCardForTransaction_WithValidCard_ShouldSucceed() {
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        bankCardService.validateCardForTransaction(1L, 1L);
    }

    @Test
    void validateCardForTransaction_WhenBlocked_ShouldThrowCardBlockedException() {
        testCard.setStatus(CardStatus.BLOCKED);
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        assertThatThrownBy(() -> bankCardService.validateCardForTransaction(1L, 1L))
                .isInstanceOf(CardBlockedException.class);
    }

    @Test
    void validateCardForTransaction_WhenExpired_ShouldThrowCardExpiredException() {
        testCard.setExpiryDate(LocalDate.now().minusDays(1));
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        assertThatThrownBy(() -> bankCardService.validateCardForTransaction(1L, 1L))
                .isInstanceOf(CardExpiredException.class);
    }

    @Test
    void getAllCards_AsAdmin_ShouldReturnAllCards() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<BankCard> cardPage = new PageImpl<>(List.of(testCard));
        when(bankCardRepository.findAll(pageable)).thenReturn(cardPage);

        Page<CardResponse> result = bankCardService.getAllCards(pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(bankCardRepository).findAll(pageable);
    }
}