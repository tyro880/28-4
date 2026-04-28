package com.bank.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.bank.entity.Account;
import com.bank.mapper.AccountMapper;
import com.bank.service.PasswordLockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordLockServiceImpl implements PasswordLockService {

    private final AccountMapper accountMapper;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void incrementWrongPasswordCount(Long accountId) {
        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            return;
        }

        int newWrongCount = (account.getWrongPasswordCount() == null ? 0 : account.getWrongPasswordCount()) + 1;
        boolean shouldLock = newWrongCount >= 3;

        LambdaUpdateWrapper<Account> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Account::getId, accountId)
                .eq(Account::getVersion, account.getVersion())
                .set(Account::getWrongPasswordCount, newWrongCount)
                .set(Account::getUpdateTime, LocalDateTime.now());

        if (shouldLock) {
            updateWrapper.set(Account::getIsLocked, true);
        }

        int updateCount = accountMapper.update(null, updateWrapper);
        if (updateCount <= 0) {
            log.warn("密码错误次数累加乐观锁冲突，账户ID: {}, 当前version: {}", accountId, account.getVersion());
            throw new RuntimeException("系统繁忙，请稍后重试");
        }

        log.info("密码错误次数已更新，账户ID: {}, 错误次数: {}, 是否已锁定: {}", accountId, newWrongCount, shouldLock);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void resetWrongPasswordCount(Long accountId) {
        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            return;
        }

        if (account.getWrongPasswordCount() == null || account.getWrongPasswordCount() == 0) {
            return;
        }

        LambdaUpdateWrapper<Account> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Account::getId, accountId)
                .eq(Account::getVersion, account.getVersion())
                .set(Account::getWrongPasswordCount, 0)
                .set(Account::getUpdateTime, LocalDateTime.now());

        int updateCount = accountMapper.update(null, updateWrapper);
        if (updateCount <= 0) {
            log.warn("重置密码错误次数乐观锁冲突，账户ID: {}, 当前version: {}", accountId, account.getVersion());
            throw new RuntimeException("系统繁忙，请稍后重试");
        }

        log.info("密码错误次数已重置，账户ID: {}", accountId);
    }
}
