package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OpenAccountDTO {

    @NotBlank(message = "账户名不能为空")
    private String accountName;

    @NotNull(message = "初始余额不能为空")
    private BigDecimal initialBalance;

    @NotBlank(message = "密码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "密码必须为6位数字")
    private String password;
}