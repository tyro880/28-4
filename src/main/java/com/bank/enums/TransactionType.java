package com.bank.enums;

public enum TransactionType {
    OPEN("OPEN", "开户"),
    DEPOSIT("DEPOSIT", "存款"),
    WITHDRAW("WITHDRAW", "取款"),
    TRANSFER("TRANSFER", "转账");

    private final String code;
    private final String desc;

    TransactionType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}