package com.bank.exception;

public class InsufficientBalanceException extends BusinessException {

    public InsufficientBalanceException() {
        super(400, "余额不足");
    }

    public InsufficientBalanceException(String message) {
        super(400, message);
    }
}