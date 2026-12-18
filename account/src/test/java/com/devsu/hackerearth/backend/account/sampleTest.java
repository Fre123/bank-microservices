package com.devsu.hackerearth.backend.account;

import java.util.List;
import com.devsu.hackerearth.backend.account.controller.TransactionController;
import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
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
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> movements.create(new TransactionDto(null, null, "withdrawal", -66.0, 0, id)));
        assertEquals("Saldo no disponible", error.getReason());
        assertEquals(65.0, movements.getLastByAccountId(id).getBalance(), 0.001);
    }

    @Test
    void missingResourceReturnsNotFound() {
        Long id = 404L;
        when(accountService.getById(id)).thenReturn(null);
        assertEquals(HttpStatus.NOT_FOUND, accountController.get(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, accountController.update(id, new AccountDto()).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, accountController.partialUpdate(id, new com.devsu.hackerearth.backend.account.model.dto.PartialAccountDto(true)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, accountController.delete(id).getStatusCode());
        verify(accountService, never()).deleteById(id);
    }

    @Test
    void updateUsesPathIdAndReturnsSavedResource() {
        Long id = 7L;
        AccountDto request = new AccountDto();
        request.setType("Nuevo");
        AccountDto existing = new AccountDto();
        existing.setId(id);
        existing.setType("Anterior");
        AccountDto saved = new AccountDto();
        saved.setId(id);
        saved.setType("Nuevo");
        when(accountService.getById(id)).thenReturn(existing);
        when(accountService.update(existing)).thenReturn(saved);
        ResponseEntity<AccountDto> result = accountController.update(id, request);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(saved, result.getBody());
        assertEquals("Nuevo", result.getBody().getType());
        assertNull(request.getId());
        verify(accountService).update(argThat(value -> id.equals(value.getId()) && "Nuevo".equals(value.getType())));
    }

    @Test
    void missingTransactionReturnsNotFound() {
        com.devsu.hackerearth.backend.account.service.TransactionService service = mock(com.devsu.hackerearth.backend.account.service.TransactionService.class);
        com.devsu.hackerearth.backend.account.controller.TransactionController controller = new com.devsu.hackerearth.backend.account.controller.TransactionController(service);
        assertEquals(HttpStatus.NOT_FOUND, controller.get(404L).getStatusCode());
    }

    @Test
    void updateReadsPersistedResourceWhenWriteReturnsNoBody() {
        Long id = 8L;
        AccountDto request = new AccountDto();
        AccountDto stored = new AccountDto();
        stored.setId(id);
        when(accountService.getById(id)).thenReturn(stored);
        when(accountService.update(stored)).thenReturn(null);
        ResponseEntity<AccountDto> response = accountController.update(id, request);
        org.mockito.InOrder order = inOrder(accountService);
        order.verify(accountService).getById(id);
        order.verify(accountService).update(stored);
        order.verify(accountService).getById(id);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(stored, response.getBody());
    }
     @Test
    void reportIncludesBothMovementsOnLastDay() {
        Long clientId = 83721L;
        AccountDto account = accounts.create(new AccountDto(null, java.util.UUID.randomUUID().toString(), "savings", 5.0, true, clientId));
        java.time.LocalDate day = java.time.LocalDate.of(2025, 1, 15);
        java.time.ZoneId zone = java.time.ZoneId.systemDefault();
        java.util.Date start = java.util.Date.from(day.atStartOfDay(zone).toInstant());
        java.util.Date noon = java.util.Date.from(day.atTime(12, 0).atZone(zone).toInstant());
        java.util.Date late = java.util.Date.from(day.atTime(23, 59).atZone(zone).toInstant());
        movements.create(new TransactionDto(null, noon, "deposit", 10.0, 0, account.getId()));
        movements.create(new TransactionDto(null, late, "deposit", 5.0, 0, account.getId()));
        TransactionController controller = new TransactionController(movements);
        List<BankStatementDto> rows = controller.report(clientId, start, start).getBody();
        assertNotNull(rows);
        assertEquals(2, rows.size());
        assertEquals(15.0, rows.get(0).getBalance(), 0.001);
        assertEquals(20.0, rows.get(1).getBalance(), 0.001);
    }
}
