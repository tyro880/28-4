package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OpenAccountDTO {

    @NotBlank(message = "账户名不能为空")
    private String accountName;

    @NotNull(message = "初始余额不能为空")
    private BigDecimal initialBalance;
}