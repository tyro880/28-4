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
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize) {
        int actualPage = (page != null) ? page : pageNum;
        int actualLimit = (limit != null) ? limit : pageSize;
        Page<TransactionRecord> resultPage = transactionRecordService.getByAccountNoPage(accountNo, actualPage, actualLimit);
        return Result.success(resultPage);
    }
}