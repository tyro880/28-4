package com.bank.service;

public interface PasswordLockService {

    void incrementWrongPasswordCount(Long accountId);

    void resetWrongPasswordCount(Long accountId);
}
