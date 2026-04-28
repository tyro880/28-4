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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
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
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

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
        account.setPassword(passwordEncoder.encode(dto.getPassword()));
        account.setWrongPasswordCount(0);
        account.setIsLocked(false);
        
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

        Account account = getByAccountNo(dto.getAccountNo());
        if (account == null) {
            throw new BusinessException("账户不存在");
        }

        validateAccountAndPassword(account, dto.getPassword());

        BigDecimal newBalance = account.getBalance().add(dto.getAmount());
        account.setBalance(newBalance);
        account.setUpdateTime(LocalDateTime.now());

        int updateCount = accountMapper.updateById(account);
        if (updateCount <= 0) {
            log.warn("存款乐观锁冲突，账号: {}, 当前version: {}", dto.getAccountNo(), account.getVersion());
            throw new BusinessException("系统繁忙，请稍后重试");
        }

        saveTransactionRecord(dto.getAccountNo(), null, dto.getAmount(), TransactionType.DEPOSIT, newBalance);
        log.info("存款成功，账号: {}, 存款金额: {}, 余额: {}", dto.getAccountNo(), dto.getAmount(), newBalance);
        return account;
    }

    private void validateAccountAndPassword(Account account, String inputPassword) {
        if (Boolean.TRUE.equals(account.getIsLocked())) {
            throw new BusinessException("账户已被锁定，请联系银行解锁");
        }

        if (!passwordEncoder.matches(inputPassword, account.getPassword())) {
            int newWrongCount = (account.getWrongPasswordCount() == null ? 0 : account.getWrongPasswordCount()) + 1;
            account.setWrongPasswordCount(newWrongCount);
            
            if (newWrongCount >= 3) {
                account.setIsLocked(true);
                account.setUpdateTime(LocalDateTime.now());
                int updateCount = accountMapper.updateById(account);
                if (updateCount <= 0) {
                    log.warn("账户锁定乐观锁冲突，账号: {}, 当前version: {}", account.getAccountNo(), account.getVersion());
                    throw new BusinessException("系统繁忙，请稍后重试");
                }
                throw new BusinessException("密码错误已达3次，账户已被锁定，请联系银行解锁");
            }
            
            account.setUpdateTime(LocalDateTime.now());
            int updateCount = accountMapper.updateById(account);
            if (updateCount <= 0) {
                log.warn("密码错误次数累加乐观锁冲突，账号: {}, 当前version: {}", account.getAccountNo(), account.getVersion());
                throw new BusinessException("系统繁忙，请稍后重试");
            }
            throw new BusinessException("密码错误，剩余尝试次数: " + (3 - newWrongCount));
        }

        if (account.getWrongPasswordCount() != null && account.getWrongPasswordCount() > 0) {
            account.setWrongPasswordCount(0);
            account.setUpdateTime(LocalDateTime.now());
            int updateCount = accountMapper.updateById(account);
            if (updateCount <= 0) {
                log.warn("重置错误次数乐观锁冲突，账号: {}, 当前version: {}", account.getAccountNo(), account.getVersion());
                throw new BusinessException("系统繁忙，请稍后重试");
            }
        }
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

        validateAccountAndPassword(account, dto.getPassword());

        if (account.getBalance().compareTo(dto.getAmount()) < 0) {
            throw new InsufficientBalanceException("余额不足，当前余额: " + account.getBalance() + ", 取款金额: " + dto.getAmount());
        }

        BigDecimal newBalance = account.getBalance().subtract(dto.getAmount());
        account.setBalance(newBalance);
        account.setUpdateTime(LocalDateTime.now());

        int updateCount = accountMapper.updateById(account);
        if (updateCount <= 0) {
            log.warn("取款乐观锁冲突，账号: {}, 当前version: {}", dto.getAccountNo(), account.getVersion());
            throw new BusinessException("系统繁忙，请稍后重试");
        }

        saveTransactionRecord(dto.getAccountNo(), null, dto.getAmount(), TransactionType.WITHDRAW, newBalance);
        log.info("取款成功，账号: {}, 取款金额: {}, 余额: {}", dto.getAccountNo(), dto.getAmount(), newBalance);
        return account;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transfer(TransferDTO dto) {
        String fromAccountNo = dto.getFromAccountNo();
        String toAccountNo = dto.getToAccountNo();
        BigDecimal amount = dto.getAmount();

        if (fromAccountNo.equals(toAccountNo)) {
            throw new BusinessException("不能给自己转账");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("转账金额必须大于0");
        }

        Account fromAccount = getByAccountNo(fromAccountNo);
        Account toAccount = getByAccountNo(toAccountNo);

        if (fromAccount == null) {
            throw new BusinessException("转出账户不存在: " + fromAccountNo);
        }
        if (toAccount == null) {
            throw new BusinessException("转入账户不存在: " + toAccountNo);
        }

        validateAccountAndPassword(fromAccount, dto.getPassword());

        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("余额不足，当前余额: " + fromAccount.getBalance() + ", 转账金额: " + amount);
        }

        BigDecimal fromNewBalance = fromAccount.getBalance().subtract(amount);
        BigDecimal toNewBalance = toAccount.getBalance().add(amount);

        fromAccount.setBalance(fromNewBalance);
        fromAccount.setUpdateTime(LocalDateTime.now());
        toAccount.setBalance(toNewBalance);
        toAccount.setUpdateTime(LocalDateTime.now());

        if (fromAccountNo.compareTo(toAccountNo) < 0) {
            updateAccount(fromAccount);
            updateAccount(toAccount);
        } else {
            updateAccount(toAccount);
            updateAccount(fromAccount);
        }

        saveTransactionRecord(fromAccountNo, toAccountNo, amount, TransactionType.TRANSFER_OUT, fromNewBalance);
        saveTransactionRecord(toAccountNo, fromAccountNo, amount, TransactionType.TRANSFER_IN, toNewBalance);

        log.info("转账成功，转出账号: {}, 转入账号: {}, 转账金额: {}, 转出后余额: {}, 转入后余额: {}", 
                fromAccountNo, toAccountNo, amount, fromNewBalance, toNewBalance);
    }

    private void updateAccount(Account account) {
        int count = accountMapper.updateById(account);
        if (count <= 0) {
            log.warn("更新账户乐观锁冲突，账号: {}, 当前version: {}", account.getAccountNo(), account.getVersion());
            throw new BusinessException("系统繁忙，请稍后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal getBalance(String accountNo, String password) {
        Account account = getByAccountNo(accountNo);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }
        validateAccountAndPassword(account, password);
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
}