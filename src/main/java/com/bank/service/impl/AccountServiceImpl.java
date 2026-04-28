package com.bank.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
    
    private static final int MAX_RETRY_TIMES = 5;
    private static final long RETRY_INTERVAL_MS = 50;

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
        account.setVersion(0);
        account.setCreateTime(LocalDateTime.now());
        account.setUpdateTime(LocalDateTime.now());
        
        accountMapper.insert(account);
        
        saveTransactionRecord(accountNo, null, dto.getInitialBalance(), TransactionType.OPEN, dto.getInitialBalance());
        
        log.info("开户成功，账号: {}, 账户名: {}, 初始余额: {}", accountNo, dto.getAccountName(), dto.getInitialBalance());
        return account;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Account deposit(DepositDTO dto) {
        if (dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("存款金额必须大于0");
        }

        int retryCount = 0;
        while (retryCount < MAX_RETRY_TIMES) {
            Account account = getByAccountNo(dto.getAccountNo());
            if (account == null) {
                throw new BusinessException("账户不存在");
            }

            BigDecimal originalBalance = account.getBalance();
            BigDecimal newBalance = originalBalance.add(dto.getAmount());
            
            account.setBalance(newBalance);
            
            int updateCount = accountMapper.updateById(account);
            if (updateCount > 0) {
                saveTransactionRecord(dto.getAccountNo(), null, dto.getAmount(), TransactionType.DEPOSIT, newBalance);
                log.info("存款成功，账号: {}, 存款金额: {}, 余额: {}", dto.getAccountNo(), dto.getAmount(), newBalance);
                return account;
            }
            
            retryCount++;
            log.warn("存款乐观锁冲突，重试第 {} 次，账号: {}", retryCount, dto.getAccountNo());
            sleep(RETRY_INTERVAL_MS);
        }
        
        throw new BusinessException("存款失败，系统繁忙，请稍后重试");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Account withdraw(WithdrawDTO dto) {
        if (dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("取款金额必须大于0");
        }

        int retryCount = 0;
        while (retryCount < MAX_RETRY_TIMES) {
            Account account = getByAccountNo(dto.getAccountNo());
            if (account == null) {
                throw new BusinessException("账户不存在");
            }

            BigDecimal originalBalance = account.getBalance();
            if (originalBalance.compareTo(dto.getAmount()) < 0) {
                throw new InsufficientBalanceException("余额不足，当前余额: " + originalBalance + ", 取款金额: " + dto.getAmount());
            }

            BigDecimal newBalance = originalBalance.subtract(dto.getAmount());
            account.setBalance(newBalance);
            
            int updateCount = accountMapper.updateById(account);
            if (updateCount > 0) {
                saveTransactionRecord(dto.getAccountNo(), null, dto.getAmount(), TransactionType.WITHDRAW, newBalance);
                log.info("取款成功，账号: {}, 取款金额: {}, 余额: {}", dto.getAccountNo(), dto.getAmount(), newBalance);
                return account;
            }
            
            retryCount++;
            log.warn("取款乐观锁冲突，重试第 {} 次，账号: {}", retryCount, dto.getAccountNo());
            sleep(RETRY_INTERVAL_MS);
        }
        
        throw new BusinessException("取款失败，系统繁忙，请稍后重试");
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

        int retryCount = 0;
        while (retryCount < MAX_RETRY_TIMES) {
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

            BigDecimal fromNewBalance = fromAccount.getBalance().subtract(dto.getAmount());
            BigDecimal toNewBalance = toAccount.getBalance().add(dto.getAmount());
            
            fromAccount.setBalance(fromNewBalance);
            toAccount.setBalance(toNewBalance);
            
            int fromUpdateCount = accountMapper.updateById(fromAccount);
            if (fromUpdateCount <= 0) {
                retryCount++;
                log.warn("转账-转出乐观锁冲突，重试第 {} 次，转出账号: {}", retryCount, dto.getFromAccountNo());
                sleep(RETRY_INTERVAL_MS);
                continue;
            }
            
            int toUpdateCount = accountMapper.updateById(toAccount);
            if (toUpdateCount <= 0) {
                retryCount++;
                log.warn("转账-转入乐观锁冲突，重试第 {} 次，转入账号: {}", retryCount, dto.getToAccountNo());
                sleep(RETRY_INTERVAL_MS);
                continue;
            }
            
            saveTransactionRecord(dto.getFromAccountNo(), dto.getToAccountNo(), dto.getAmount(), TransactionType.TRANSFER_OUT, fromNewBalance);
            saveTransactionRecord(dto.getToAccountNo(), dto.getFromAccountNo(), dto.getAmount(), TransactionType.TRANSFER_IN, toNewBalance);
            
            log.info("转账成功，转出账号: {}, 转入账号: {}, 转账金额: {}, 转出后余额: {}, 转入后余额: {}", 
                    dto.getFromAccountNo(), dto.getToAccountNo(), dto.getAmount(), 
                    fromNewBalance, toNewBalance);
            return;
        }
        
        throw new BusinessException("转账失败，系统繁忙，请稍后重试");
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

    private void saveTransactionRecord(String accountNo, String oppositeAccount, BigDecimal amount, 
                                        TransactionType type, BigDecimal balanceAfter) {
        TransactionRecord record = new TransactionRecord();
        record.setTransactionNo(generateTransactionNo());
        record.setAccountNo(accountNo);
        record.setOppositeAccount(oppositeAccount);
        record.setAmount(amount);
        record.setTransactionType(type.getCode());
        record.setBalanceAfter(balanceAfter);
        record.setCreateTime(LocalDateTime.now());
        transactionRecordMapper.insert(record);
    }

    private String generateTransactionNo() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 32);
    }
    
    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}