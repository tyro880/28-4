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
    version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    password VARCHAR(100) COMMENT 'BCrypt密码哈希',
    wrong_password_count INT NOT NULL DEFAULT 0 COMMENT '密码错误次数',
    is_locked TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否锁定 0-否 1-是',
    INDEX idx_account_no (account_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账户表';

-- 交易流水表
CREATE TABLE IF NOT EXISTS transaction_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_no VARCHAR(32) NOT NULL UNIQUE COMMENT '交易流水号',
    account_no VARCHAR(20) NOT NULL COMMENT '关联账号',
    opposite_account VARCHAR(20) COMMENT '对手账号（转账时使用）',
    amount DECIMAL(15, 2) NOT NULL COMMENT '交易金额',
    transaction_type VARCHAR(20) NOT NULL COMMENT '交易类型：OPEN(开户)/DEPOSIT(存款)/WITHDRAW(取款)/TRANSFER_OUT(转出)/TRANSFER_IN(转入)',
    balance_after DECIMAL(15, 2) NOT NULL COMMENT '交易后余额',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '交易时间',
    INDEX idx_transaction_no (transaction_no),
    INDEX idx_account_no (account_no),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易流水表';

-- 已存在表添加 version 字段（可选，用于升级）
-- ALTER TABLE account ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号' AFTER balance;

-- 已存在表添加密码和锁定字段（可选，用于升级）
-- ALTER TABLE account ADD COLUMN password VARCHAR(100) COMMENT 'BCrypt密码哈希' AFTER update_time;
-- ALTER TABLE account ADD COLUMN wrong_password_count INT NOT NULL DEFAULT 0 COMMENT '密码错误次数' AFTER password;
-- ALTER TABLE account ADD COLUMN is_locked TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否锁定 0-否 1-是' AFTER wrong_password_count;

-- 已存在表修改交易流水表结构（可选，用于升级）
-- ALTER TABLE transaction_record ADD COLUMN account_no VARCHAR(20) NOT NULL COMMENT '关联账号' AFTER transaction_no;
-- ALTER TABLE transaction_record ADD COLUMN opposite_account VARCHAR(20) COMMENT '对手账号' AFTER account_no;
-- ALTER TABLE transaction_record DROP COLUMN from_account;
-- ALTER TABLE transaction_record DROP COLUMN to_account;