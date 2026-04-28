package com.bank.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.entity.TransactionRecord;
import com.bank.mapper.TransactionRecordMapper;
import com.bank.service.TransactionRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionRecordServiceImpl implements TransactionRecordService {

    private final TransactionRecordMapper transactionRecordMapper;

    @Override
    public List<TransactionRecord> getByAccountNo(String accountNo) {
        LambdaQueryWrapper<TransactionRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TransactionRecord::getFromAccount, accountNo)
                .or()
                .eq(TransactionRecord::getToAccount, accountNo)
                .orderByDesc(TransactionRecord::getCreateTime);
        return transactionRecordMapper.selectList(queryWrapper);
    }

    @Override
    public Page<TransactionRecord> getByAccountNoPage(String accountNo, Integer pageNum, Integer pageSize) {
        Page<TransactionRecord> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<TransactionRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TransactionRecord::getFromAccount, accountNo)
                .or()
                .eq(TransactionRecord::getToAccount, accountNo)
                .orderByDesc(TransactionRecord::getCreateTime);
        return transactionRecordMapper.selectPage(page, queryWrapper);
    }
}