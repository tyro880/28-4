-- 银行核心账户系统数据库脚本
-- 创建数据库
CREATE DATABASE IF NOT EXISTS bank_core DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE bank_core;

-- 账户表
CREATE TABLE IF NOT EXISTS account (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_no VARCHAR(20) NOT NULL UNIQUE COMMENT '账号',
    account_name VARCHAR(50) NOT NULL COMMENT '账户名',
    balance DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '余额',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_account_no (account_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账户表';

-- 交易流水表
CREATE TABLE IF NOT EXISTS transaction_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_no VARCHAR(32) NOT NULL UNIQUE COMMENT '交易流水号',
    from_account VARCHAR(20) COMMENT '转出账号',
    to_account VARCHAR(20) COMMENT '转入账号',
    amount DECIMAL(15, 2) NOT NULL COMMENT '交易金额',
    transaction_type VARCHAR(20) NOT NULL COMMENT '交易类型：OPEN(开户)/DEPOSIT(存款)/WITHDRAW(取款)/TRANSFER(转账)',
    balance_after DECIMAL(15, 2) COMMENT '交易后余额',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '交易时间',
    INDEX idx_transaction_no (transaction_no),
    INDEX idx_from_account (from_account),
    INDEX idx_to_account (to_account),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易流水表';