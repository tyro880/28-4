package com.bank.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.entity.TransactionRecord;

import java.util.List;

public interface TransactionRecordService {

    List<TransactionRecord> getByAccountNo(String accountNo);

    Page<TransactionRecord> getByAccountNoPage(String accountNo, Integer pageNum, Integer pageSize);
}