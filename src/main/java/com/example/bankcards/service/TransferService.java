package com.example.bankcards.service;

import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.dto.response.TransferResponse;
import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.Transfer;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.InsufficientBalanceException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.exception.TransferException;
import com.example.bankcards.exception.UnauthorizedAccessException;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.repository.TransferRepository;
import com.example.bankcards.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferService {

    private final TransferRepository transferRepository;
    private final BankCardRepository bankCardRepository;
    private final BankCardService bankCardService;
    private final UserRepository userRepository;

    @Value("${card.transfer.min-amount:0.01}")
    private BigDecimal minAmount;

    @Value("${card.transfer.max-amount:1000000}")
    private BigDecimal maxAmount;

    @Transactional
    public TransferResponse transferBetweenOwnCards(Long userId, TransferRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!user.isEnabled()) {
            throw new IllegalStateException("User account is disabled. Cannot perform transfers.");
        }

        if (request.getAmount().compareTo(minAmount) < 0) {
            throw new TransferException("Transfer amount cannot be less than " + minAmount);
        }
        if (request.getAmount().compareTo(maxAmount) > 0) {
            throw new TransferException("Transfer amount cannot exceed " + maxAmount);
        }

        if (!bankCardRepository.existsByIdAndUserId(request.getFromCardId(), userId)) {
            throw new UnauthorizedAccessException("Source card does not belong to user");
        }
        if (!bankCardRepository.existsByIdAndUserId(request.getToCardId(), userId)) {
            throw new UnauthorizedAccessException("Destination card does not belong to user");
        }

        if (request.getFromCardId().equals(request.getToCardId())) {
            throw new TransferException("Cannot transfer to the same card");
        }

        bankCardService.validateCardForTransaction(request.getFromCardId(), userId);
        bankCardService.validateCardForTransaction(request.getToCardId(), userId);

        BankCard fromCard = bankCardRepository.findById(request.getFromCardId())
                .orElseThrow(() -> new ResourceNotFoundException("BankCard", request.getFromCardId()));
        BankCard toCard = bankCardRepository.findById(request.getToCardId())
                .orElseThrow(() -> new ResourceNotFoundException("BankCard", request.getToCardId()));

        if (fromCard.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException(fromCard.getId(), request.getAmount(), fromCard.getBalance());
        }

        fromCard.setBalance(fromCard.getBalance().subtract(request.getAmount()));
        toCard.setBalance(toCard.getBalance().add(request.getAmount()));

        Transfer transfer = Transfer.builder()
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(request.getAmount())
                .description(request.getDescription())
                .build();

        transfer = transferRepository.save(transfer);
        bankCardRepository.save(fromCard);
        bankCardRepository.save(toCard);

        log.info("Transfer {} from card {} to card {} by user {}",
                transfer.getId(), request.getFromCardId(), request.getToCardId(), userId);

        return mapToResponse(transfer);
    }

    @Transactional(readOnly = true)
    public Page<TransferResponse> getUserTransfers(Long userId, Pageable pageable) {
        return transferRepository.findByUserId(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransferById(Long transferId, Long userId, boolean isAdmin) {
        Transfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer", transferId));

        boolean isOwner = transfer.getFromCard().getUser().getId().equals(userId) ||
                transfer.getToCard().getUser().getId().equals(userId);

        if (!isAdmin && !isOwner) {
            throw new UnauthorizedAccessException(userId, transferId);
        }

        return mapToResponse(transfer);
    }

    private TransferResponse mapToResponse(Transfer transfer) {
        return TransferResponse.builder()
                .id(transfer.getId())
                .fromCardId(transfer.getFromCard().getId())
                .fromCardMasked(transfer.getFromCard().getCardNumberMasked())
                .toCardId(transfer.getToCard().getId())
                .toCardMasked(transfer.getToCard().getCardNumberMasked())
                .amount(transfer.getAmount())
                .transferDate(transfer.getTransferDate())
                .description(transfer.getDescription())
                .build();
    }
}