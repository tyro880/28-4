package com.bank.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("transaction_record")
public class TransactionRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String transactionNo;

    private String accountNo;

    private String oppositeAccount;

    private BigDecimal amount;

    private String transactionType;

    private BigDecimal balanceAfter;

    private LocalDateTime createTime;
}