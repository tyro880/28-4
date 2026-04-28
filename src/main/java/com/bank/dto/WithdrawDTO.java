package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WithdrawDTO {

    @NotBlank(message = "账号不能为空")
    private String accountNo;

    @NotNull(message = "取款金额不能为空")
    private BigDecimal amount;

    @NotBlank(message = "密码不能为空")
    private String password;
}