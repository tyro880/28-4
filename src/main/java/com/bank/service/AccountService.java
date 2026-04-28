package com.bank.service;

import com.bank.dto.DepositDTO;
import com.bank.dto.OpenAccountDTO;
import com.bank.dto.TransferDTO;
import com.bank.dto.WithdrawDTO;
import com.bank.entity.Account;

import java.math.BigDecimal;

public interface AccountService {

    Account openAccount(OpenAccountDTO dto);

    Account deposit(DepositDTO dto);

    Account withdraw(WithdrawDTO dto);

    void transfer(TransferDTO dto);

    BigDecimal getBalance(String accountNo, String password);

    Account getByAccountNo(String accountNo);
}