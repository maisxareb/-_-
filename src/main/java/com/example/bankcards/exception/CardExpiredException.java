package com.example.bankcards.exception;

public class CardExpiredException extends RuntimeException {

    public CardExpiredException(String message) {
        super(message);
    }

    public CardExpiredException(Long cardId) {
        super(String.format("Card %d has expired. Please contact support.", cardId));
    }
}
