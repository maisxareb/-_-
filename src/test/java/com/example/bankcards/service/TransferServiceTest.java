package com.example.bankcards.service;

import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.dto.response.TransferResponse;
import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.Transfer;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.entity.enums.Role;
import com.example.bankcards.exception.InsufficientBalanceException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.exception.TransferException;
import com.example.bankcards.exception.UnauthorizedAccessException;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.repository.TransferRepository;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private BankCardRepository bankCardRepository;

    @Mock
    private BankCardService bankCardService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TransferService transferService;

    private User testUser;
    private BankCard fromCard;
    private BankCard toCard;
    private TransferRequest validTransferRequest;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .fullName("Test User")
                .role(Role.ROLE_USER)
                .enabled(true)
                .build();

        fromCard = BankCard.builder()
                .id(1L)
                .cardNumberEncrypted("encrypted1")
                .cardNumberMasked("**** **** **** 1111")
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.00"))
                .user(testUser)
                .build();

        toCard = BankCard.builder()
                .id(2L)
                .cardNumberEncrypted("encrypted2")
                .cardNumberMasked("**** **** **** 2222")
                .cardHolderName("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("500.00"))
                .user(testUser)
                .build();

        validTransferRequest = TransferRequest.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(new BigDecimal("100.00"))
                .description("Test transfer")
                .build();

        ReflectionTestUtils.setField(transferService, "minAmount", new BigDecimal("0.01"));
        ReflectionTestUtils.setField(transferService, "maxAmount", new BigDecimal("1000000"));
    }

    @Test
    void transferBetweenOwnCards_WithValidRequest_ShouldTransferSuccessfully() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(bankCardRepository.existsByIdAndUserId(1L, 1L)).thenReturn(true);
        when(bankCardRepository.existsByIdAndUserId(2L, 1L)).thenReturn(true);
        doNothing().when(bankCardService).validateCardForTransaction(1L, 1L);
        doNothing().when(bankCardService).validateCardForTransaction(2L, 1L);
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(bankCardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        Transfer transfer = Transfer.builder()
                .id(1L)
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(new BigDecimal("100.00"))
                .description("Test transfer")
                .transferDate(LocalDateTime.now())
                .build();
        when(transferRepository.save(any(Transfer.class))).thenReturn(transfer);
        when(bankCardRepository.save(any(BankCard.class))).thenReturn(fromCard, toCard);

        BigDecimal fromCardInitialBalance = fromCard.getBalance();
        BigDecimal toCardInitialBalance = toCard.getBalance();

        TransferResponse result = transferService.transferBetweenOwnCards(1L, validTransferRequest);

        assertThat(result).isNotNull();
        assertThat(result.getAmount()).isEqualTo(new BigDecimal("100.00"));
        assertThat(fromCard.getBalance()).isEqualTo(fromCardInitialBalance.subtract(new BigDecimal("100.00")));
        assertThat(toCard.getBalance()).isEqualTo(toCardInitialBalance.add(new BigDecimal("100.00")));
        verify(transferRepository).save(any(Transfer.class));
    }

    @Test
    void transferBetweenOwnCards_WhenUserDisabled_ShouldThrowException() {
        testUser.setEnabled(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(1L, validTransferRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("account is disabled");
        verify(transferRepository, never()).save(any());
    }

    @Test
    void transferBetweenOwnCards_WhenAmountBelowMin_ShouldThrowException() {
        TransferRequest smallAmountRequest = TransferRequest.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(new BigDecimal("0.001"))
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(1L, smallAmountRequest))
                .isInstanceOf(TransferException.class)
                .hasMessageContaining("cannot be less than");
    }

    @Test
    void transferBetweenOwnCards_WhenAmountAboveMax_ShouldThrowException() {
        TransferRequest largeAmountRequest = TransferRequest.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(new BigDecimal("2000000"))
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(1L, largeAmountRequest))
                .isInstanceOf(TransferException.class)
                .hasMessageContaining("cannot exceed");
    }

    @Test
    void transferBetweenOwnCards_WhenFromCardNotOwned_ShouldThrowException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(bankCardRepository.existsByIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(1L, validTransferRequest))
                .isInstanceOf(UnauthorizedAccessException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void transferBetweenOwnCards_WhenToCardNotOwned_ShouldThrowException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(bankCardRepository.existsByIdAndUserId(1L, 1L)).thenReturn(true);
        when(bankCardRepository.existsByIdAndUserId(2L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(1L, validTransferRequest))
                .isInstanceOf(UnauthorizedAccessException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void transferBetweenOwnCards_WhenSameCard_ShouldThrowException() {
        TransferRequest sameCardRequest = TransferRequest.builder()
                .fromCardId(1L)
                .toCardId(1L)
                .amount(new BigDecimal("100.00"))
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(bankCardRepository.existsByIdAndUserId(1L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(1L, sameCardRequest))
                .isInstanceOf(TransferException.class)
                .hasMessageContaining("Cannot transfer to the same card");
    }

    @Test
    void transferBetweenOwnCards_WhenInsufficientBalance_ShouldThrowException() {
        TransferRequest largeTransferRequest = TransferRequest.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(new BigDecimal("2000.00"))
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(bankCardRepository.existsByIdAndUserId(1L, 1L)).thenReturn(true);
        when(bankCardRepository.existsByIdAndUserId(2L, 1L)).thenReturn(true);
        doNothing().when(bankCardService).validateCardForTransaction(1L, 1L);
        doNothing().when(bankCardService).validateCardForTransaction(2L, 1L);
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(bankCardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(1L, largeTransferRequest))
                .isInstanceOf(InsufficientBalanceException.class);
        verify(transferRepository, never()).save(any());
    }

    @Test
    void getUserTransfers_ShouldReturnPageOfTransferResponses() {
        Pageable pageable = PageRequest.of(0, 10);
        Transfer transfer = Transfer.builder()
                .id(1L)
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(new BigDecimal("100.00"))
                .transferDate(LocalDateTime.now())
                .build();
        Page<Transfer> transferPage = new PageImpl<>(List.of(transfer));
        when(transferRepository.findByUserId(1L, pageable)).thenReturn(transferPage);

        Page<TransferResponse> result = transferService.getUserTransfers(1L, pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(1L);
        assertThat(result.getContent().get(0).getFromCardMasked()).isEqualTo("**** **** **** 1111");
        assertThat(result.getContent().get(0).getToCardMasked()).isEqualTo("**** **** **** 2222");
    }

    @Test
    void getTransferById_AsOwner_ShouldReturnTransfer() {
        Transfer transfer = Transfer.builder()
                .id(1L)
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(new BigDecimal("100.00"))
                .transferDate(LocalDateTime.now())
                .build();
        when(transferRepository.findById(1L)).thenReturn(Optional.of(transfer));

        TransferResponse result = transferService.getTransferById(1L, 1L, false);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getTransferById_AsAdmin_ShouldReturnTransferEvenIfNotOwner() {
        Transfer transfer = Transfer.builder()
                .id(1L)
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(new BigDecimal("100.00"))
                .transferDate(LocalDateTime.now())
                .build();
        when(transferRepository.findById(1L)).thenReturn(Optional.of(transfer));

        TransferResponse result = transferService.getTransferById(1L, 999L, true);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getTransferById_WhenNotOwnerAndNotAdmin_ShouldThrowException() {
        Transfer transfer = Transfer.builder()
                .id(1L)
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(new BigDecimal("100.00"))
                .transferDate(LocalDateTime.now())
                .build();
        when(transferRepository.findById(1L)).thenReturn(Optional.of(transfer));

        assertThatThrownBy(() -> transferService.getTransferById(1L, 999L, false))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void getTransferById_WhenTransferNotFound_ShouldThrowException() {
        when(transferRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.getTransferById(999L, 1L, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}