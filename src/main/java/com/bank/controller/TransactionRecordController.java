package com.bank.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.common.Result;
import com.bank.entity.TransactionRecord;
import com.bank.service.TransactionRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transaction")
@RequiredArgsConstructor
public class TransactionRecordController {

    private final TransactionRecordService transactionRecordService;

    @GetMapping("/list/{accountNo}")
    public Result<List<TransactionRecord>> getTransactionList(@PathVariable String accountNo) {
        List<TransactionRecord> records = transactionRecordService.getByAccountNo(accountNo);
        return Result.success(records);
    }

    @GetMapping("/page/{accountNo}")
    public Result<Page<TransactionRecord>> getTransactionPage(
            @PathVariable String accountNo,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<TransactionRecord> page = transactionRecordService.getByAccountNoPage(accountNo, pageNum, pageSize);
        return Result.success(page);
    }
}