package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GetBalanceDTO {

    @NotBlank(message = "账号不能为空")
    private String accountNo;

    @NotBlank(message = "密码不能为空")
    private String password;
}
