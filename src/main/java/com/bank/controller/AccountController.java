package com.bank.controller;

import com.bank.common.Result;
import com.bank.dto.DepositDTO;
import com.bank.dto.OpenAccountDTO;
import com.bank.dto.TransferDTO;
import com.bank.dto.WithdrawDTO;
import com.bank.entity.Account;
import com.bank.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping("/open")
    public Result<Account> openAccount(@Valid @RequestBody OpenAccountDTO dto) {
        Account account = accountService.openAccount(dto);
        return Result.success(account);
    }

    @PostMapping("/deposit")
    public Result<Account> deposit(@Valid @RequestBody DepositDTO dto) {
        Account account = accountService.deposit(dto);
        return Result.success(account);
    }

    @PostMapping("/withdraw")
    public Result<Account> withdraw(@Valid @RequestBody WithdrawDTO dto) {
        Account account = accountService.withdraw(dto);
        return Result.success(account);
    }

    @PostMapping("/transfer")
    public Result<Void> transfer(@Valid @RequestBody TransferDTO dto) {
        accountService.transfer(dto);
        return Result.success();
    }

    @GetMapping("/balance/{accountNo}")
    public Result<Map<String, Object>> getBalance(
            @PathVariable String accountNo,
            @RequestParam @NotBlank(message = "密码不能为空") 
            @Pattern(regexp = "^\\d{6}$", message = "密码必须为6位数字") 
            String password) {
        BigDecimal balance = accountService.getBalance(accountNo, password);
        Map<String, Object> result = new HashMap<>();
        result.put("accountNo", accountNo);
        result.put("balance", balance);
        return Result.success(result);
    }

    @GetMapping("/{accountNo}")
    public Result<Account> getAccountInfo(@PathVariable String accountNo) {
        Account account = accountService.getByAccountNo(accountNo);
        if (account == null) {
            return Result.error(404, "账户不存在");
        }
        return Result.success(account);
    }
}