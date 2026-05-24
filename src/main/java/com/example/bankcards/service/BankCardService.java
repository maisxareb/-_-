package com.example.bankcards.service;

import com.example.bankcards.dto.request.CardRequest;
import com.example.bankcards.dto.request.CardStatusUpdateRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.exception.CardBlockedException;
import com.example.bankcards.exception.CardExpiredException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.exception.UnauthorizedAccessException;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.CardNumberUtils;
import com.example.bankcards.util.EncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class BankCardService {

    private final BankCardRepository bankCardRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;

    @Transactional
    public CardResponse createCard(Long userId, CardRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (!request.isExpiryDateValid()) {
            throw new IllegalArgumentException("Expiry date must be in the future");
        }

        // ← ДОБАВЛЕНА Luhn валидация
        if (!CardNumberUtils.isValidLuhn(request.getCardNumber())) {
            throw new IllegalArgumentException("Invalid card number (Luhn check failed)");
        }

        String encryptedNumber = encryptionService.encrypt(request.getCardNumber());
        if (bankCardRepository.findByCardNumberEncrypted(encryptedNumber).isPresent()) {
            throw new IllegalArgumentException("Card with this number already exists");
        }

        String maskedNumber = encryptionService.maskCardNumber(request.getCardNumber());

        BankCard card = BankCard.builder()
                .cardNumberEncrypted(encryptedNumber)
                .cardNumberMasked(maskedNumber)
                .cardHolderName(request.getCardHolderName())
                .expiryDate(request.getExpiryDate())
                .status(CardStatus.ACTIVE)
                .balance(request.getInitialBalance() != null ? request.getInitialBalance() : BigDecimal.ZERO)
                .user(user)
                .build();

        try {
            card = bankCardRepository.save(card);
            log.info("Created new card {} for user {}", card.getId(), userId);
        } catch (DataIntegrityViolationException e) {
            log.error("Failed to create card: {}", e.getMessage());
            throw new IllegalArgumentException("Card number already exists in system");
        }

        return mapToResponse(card);
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> getUserCards(Long userId, Pageable pageable) {
        return bankCardRepository.findByUserId(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public CardResponse getCardById(Long cardId, Long userId, boolean isAdmin) {
        BankCard card = bankCardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("BankCard", cardId));

        if (!isAdmin && !card.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException(userId, cardId);
        }

        return mapToResponse(card);
    }

    @Transactional
    public CardResponse updateCardStatus(Long cardId, CardStatusUpdateRequest request, Long userId, boolean isAdmin) {
        BankCard card = bankCardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("BankCard", cardId));

        if (!isAdmin && !card.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException(userId, cardId);
        }

        if (!isAdmin && request.getStatus() != CardStatus.BLOCKED) {
            throw new UnauthorizedAccessException("Users can only request card blocking");
        }

        if (request.getStatus() == CardStatus.BLOCKED && card.getStatus() == CardStatus.BLOCKED) {
            log.warn("Card {} is already blocked", cardId);
            throw new IllegalStateException("Card is already blocked");
        }

        card.setStatus(request.getStatus());
        card = bankCardRepository.save(card);

        log.info("Updated card {} status to {}", cardId, request.getStatus());
        return mapToResponse(card);
    }

    @Transactional
    public void deleteCard(Long cardId, Long userId, boolean isAdmin) {
        BankCard card = bankCardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("BankCard", cardId));

        if (!isAdmin && !card.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException(userId, cardId);
        }

        bankCardRepository.delete(card);
        log.info("Deleted card {}", cardId);
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> getAllCards(Pageable pageable) {
        return bankCardRepository.findAll(pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public void validateCardForTransaction(Long cardId, Long userId) {
        BankCard card = bankCardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("BankCard", cardId));

        if (!card.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException(userId, cardId);
        }

        if (card.getStatus() == CardStatus.BLOCKED) {
            throw new CardBlockedException(cardId);
        }

        if (card.isExpired()) {
            throw new CardExpiredException(cardId);
        }
    }

    private CardResponse mapToResponse(BankCard card) {
        card.updateStatusByExpiry();

        return CardResponse.builder()
                .id(card.getId())
                .cardNumberMasked(card.getCardNumberMasked())
                .cardHolderName(card.getCardHolderName())
                .expiryDate(card.getExpiryDate())
                .status(card.getStatus())
                .balance(card.getBalance())
                .createdAt(card.getCreatedAt())
                .isExpired(card.isExpired())
                .canTransact(card.canTransact())
                .build();
    }
}