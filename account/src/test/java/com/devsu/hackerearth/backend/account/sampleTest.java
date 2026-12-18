package com.devsu.hackerearth.backend.account;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.devsu.hackerearth.backend.account.controller.AccountController;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.service.AccountService;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
public class sampleTest {
    private AccountService accountService = mock(AccountService.class);
    private AccountController accountController = new AccountController(accountService);

    @Test
    void createAccountTest() {
        AccountDto newAccount = new AccountDto(1L, "number", "savings", 0.0, true, 1L);
        AccountDto createdAccount = new AccountDto(1L, "number", "savings", 0.0, true, 1L);
        when(accountService.create(newAccount)).thenReturn(createdAccount);
        ResponseEntity<AccountDto> response = accountController.create(newAccount);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(createdAccount, response.getBody());
    }

    @org.springframework.beans.factory.annotation.Autowired
    private AccountService accounts;

    @org.springframework.beans.factory.annotation.Autowired
    private com.devsu.hackerearth.backend.account.service.TransactionService movements;

    @Test
    void rejectedWithdrawalLeavesBalanceUnchanged() {
        AccountDto account = accounts.create(new AccountDto(null, java.util.UUID.randomUUID().toString(), "savings", 100.0, true, 1L));
        Long id = account.getId();
        movements.create(new TransactionDto(null, null, "withdrawal", -35.0, 0, id));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
            movements.create(new TransactionDto(null, null, "withdrawal", -66.0, 0, id)));
        assertEquals("Saldo no disponible", error.getReason());
        assertEquals(65.0, movements.getLastByAccountId(id).getBalance(), 0.001);
    }
}
