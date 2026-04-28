package com.bank.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.bank.dto.DepositDTO;
import com.bank.dto.OpenAccountDTO;
import com.bank.dto.TransferDTO;
import com.bank.dto.WithdrawDTO;
import com.bank.entity.Account;
import com.bank.entity.TransactionRecord;
import com.bank.enums.TransactionType;
import com.bank.exception.BusinessException;
import com.bank.exception.InsufficientBalanceException;
import com.bank.mapper.AccountMapper;
import com.bank.mapper.TransactionRecordMapper;
import com.bank.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountMapper accountMapper;
    private final TransactionRecordMapper transactionRecordMapper;
    private final Random random = new Random();
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Account openAccount(OpenAccountDTO dto) {
        if (dto.getInitialBalance().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("初始余额不能为负数");
        }

        String accountNo = generateAccountNo();
        
        Account account = new Account();
        account.setAccountNo(accountNo);
        account.setAccountName(dto.getAccountName());
        account.setBalance(dto.getInitialBalance());
        account.setCreateTime(LocalDateTime.now());
        account.setUpdateTime(LocalDateTime.now());
        
        accountMapper.insert(account);
        
        saveTransactionRecord(null, accountNo, dto.getInitialBalance(), TransactionType.OPEN, dto.getInitialBalance());
        
        log.info("开户成功，账号: {}, 账户名: {}, 初始余额: {}", accountNo, dto.getAccountName(), dto.getInitialBalance());
        return account;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Account deposit(DepositDTO dto) {
        if (dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("存款金额必须大于0");
        }

        Account account = getByAccountNo(dto.getAccountNo());
        if (account == null) {
            throw new BusinessException("账户不存在");
        }

        LambdaUpdateWrapper<Account> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Account::getAccountNo, dto.getAccountNo())
                .setSql("balance = balance + " + dto.getAmount());
        accountMapper.update(null, updateWrapper);

        Account updatedAccount = getByAccountNo(dto.getAccountNo());
        
        saveTransactionRecord(null, dto.getAccountNo(), dto.getAmount(), TransactionType.DEPOSIT, updatedAccount.getBalance());
        
        log.info("存款成功，账号: {}, 存款金额: {}, 余额: {}", dto.getAccountNo(), dto.getAmount(), updatedAccount.getBalance());
        return updatedAccount;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Account withdraw(WithdrawDTO dto) {
        if (dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("取款金额必须大于0");
        }

        Account account = getByAccountNo(dto.getAccountNo());
        if (account == null) {
            throw new BusinessException("账户不存在");
        }

        if (account.getBalance().compareTo(dto.getAmount()) < 0) {
            throw new InsufficientBalanceException("余额不足，当前余额: " + account.getBalance() + ", 取款金额: " + dto.getAmount());
        }

        LambdaUpdateWrapper<Account> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Account::getAccountNo, dto.getAccountNo())
                .setSql("balance = balance - " + dto.getAmount());
        accountMapper.update(null, updateWrapper);

        Account updatedAccount = getByAccountNo(dto.getAccountNo());
        
        saveTransactionRecord(dto.getAccountNo(), null, dto.getAmount(), TransactionType.WITHDRAW, updatedAccount.getBalance());
        
        log.info("取款成功，账号: {}, 取款金额: {}, 余额: {}", dto.getAccountNo(), dto.getAmount(), updatedAccount.getBalance());
        return updatedAccount;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transfer(TransferDTO dto) {
        if (dto.getFromAccountNo().equals(dto.getToAccountNo())) {
            throw new BusinessException("不能给自己转账");
        }

        if (dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("转账金额必须大于0");
        }

        Account fromAccount = getByAccountNo(dto.getFromAccountNo());
        Account toAccount = getByAccountNo(dto.getToAccountNo());

        if (fromAccount == null) {
            throw new BusinessException("转出账户不存在: " + dto.getFromAccountNo());
        }
        if (toAccount == null) {
            throw new BusinessException("转入账户不存在: " + dto.getToAccountNo());
        }

        if (fromAccount.getBalance().compareTo(dto.getAmount()) < 0) {
            throw new InsufficientBalanceException("余额不足，当前余额: " + fromAccount.getBalance() + ", 转账金额: " + dto.getAmount());
        }

        LambdaUpdateWrapper<Account> fromUpdateWrapper = new LambdaUpdateWrapper<>();
        fromUpdateWrapper.eq(Account::getAccountNo, dto.getFromAccountNo())
                .setSql("balance = balance - " + dto.getAmount());
        accountMapper.update(null, fromUpdateWrapper);

        LambdaUpdateWrapper<Account> toUpdateWrapper = new LambdaUpdateWrapper<>();
        toUpdateWrapper.eq(Account::getAccountNo, dto.getToAccountNo())
                .setSql("balance = balance + " + dto.getAmount());
        accountMapper.update(null, toUpdateWrapper);

        Account updatedFromAccount = getByAccountNo(dto.getFromAccountNo());
        Account updatedToAccount = getByAccountNo(dto.getToAccountNo());

        saveTransactionRecord(dto.getFromAccountNo(), dto.getToAccountNo(), dto.getAmount(), TransactionType.TRANSFER, updatedFromAccount.getBalance());

        log.info("转账成功，转出账号: {}, 转入账号: {}, 转账金额: {}, 转出后余额: {}, 转入后余额: {}", 
                dto.getFromAccountNo(), dto.getToAccountNo(), dto.getAmount(), 
                updatedFromAccount.getBalance(), updatedToAccount.getBalance());
    }

    @Override
    public BigDecimal getBalance(String accountNo) {
        Account account = getByAccountNo(accountNo);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }
        return account.getBalance();
    }

    @Override
    public Account getByAccountNo(String accountNo) {
        LambdaQueryWrapper<Account> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Account::getAccountNo, accountNo);
        return accountMapper.selectOne(queryWrapper);
    }

    private String generateAccountNo() {
        String datePart = LocalDateTime.now().format(dateFormatter);
        String randomPart = String.format("%08d", random.nextInt(100000000));
        return datePart + randomPart;
    }

    private void saveTransactionRecord(String fromAccount, String toAccount, BigDecimal amount, 
                                        TransactionType type, BigDecimal balanceAfter) {
        TransactionRecord record = new TransactionRecord();
        record.setTransactionNo(generateTransactionNo());
        record.setFromAccount(fromAccount);
        record.setToAccount(toAccount);
        record.setAmount(amount);
        record.setTransactionType(type.getCode());
        record.setBalanceAfter(balanceAfter);
        record.setCreateTime(LocalDateTime.now());
        transactionRecordMapper.insert(record);
    }

    private String generateTransactionNo() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 32);
    }
}