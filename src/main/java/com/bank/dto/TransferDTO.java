package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TransferDTO {

    @NotBlank(message = "转出账号不能为空")
    private String fromAccountNo;

    @NotBlank(message = "转入账号不能为空")
    private String toAccountNo;

    @NotNull(message = "转账金额不能为空")
    private BigDecimal amount;

    @NotBlank(message = "密码不能为空")
    private String password;
}