package com.example.bankcards.exception;

public class CardBlockedException extends RuntimeException {

    public CardBlockedException(String message) {
        super(message);
    }

    public CardBlockedException(Long cardId) {
        super(String.format("Card %d is blocked. Transactions not allowed.", cardId));
    }
}
