package com.example.bankcards.exception;

import java.math.BigDecimal;

public class InsufficientBalanceException extends RuntimeException {

    public InsufficientBalanceException(String message) {
        super(message);
    }

    public InsufficientBalanceException(Long cardId, BigDecimal requested, BigDecimal available) {
        super(String.format("Insufficient balance on card %d. Requested: %.2f, Available: %.2f",
                cardId, requested, available));
    }
}