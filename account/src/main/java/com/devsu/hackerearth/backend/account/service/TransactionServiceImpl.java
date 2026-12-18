package com.devsu.hackerearth.backend.account.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.Transaction;
import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;

@Service
@Transactional
public class TransactionServiceImpl implements TransactionService {
    private final TransactionRepository transactions;
    private final AccountRepository accounts;
    private final RestTemplate clientApi;
    private final String clientUrl;

    public TransactionServiceImpl(TransactionRepository transactions, AccountRepository accounts,
            @Value("${services.client.url:http://localhost:8001}") String clientUrl) {
        this.transactions = transactions;
        this.accounts = accounts;
        this.clientUrl = clientUrl;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        this.clientApi = new RestTemplate(factory);
    }

    private TransactionDto toDto(Transaction t) {
        return new TransactionDto(t.getId(), t.getDate(), t.getType(), t.getAmount(), t.getBalance(), t.getAccountId());
    }

    private Transaction find(Long id) {
        return transactions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Movimiento no encontrado"));
    }

    private Account lockAccount(Long id) {
        if (id == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cuenta requerida");
        return accounts.lockById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuenta no encontrada"));
    }

    private void apply(Transaction t, TransactionDto dto) {
        if (!Double.isFinite(dto.getAmount()) || dto.getAmount() == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valor de movimiento inválido");
        }
        t.setAmount(dto.getAmount());
        t.setType(dto.getType());
        if (dto.getDate() != null) t.setDate(dto.getDate());
        if (t.getDate() == null) t.setDate(new Date());
    }

    private void recalculate(Account a) {
        BigDecimal balance = BigDecimal.valueOf(a.getInitialAmount());
        for (Transaction t : transactions.findByAccountIdOrderByDateAscIdAsc(a.getId())) {
            balance = balance.add(BigDecimal.valueOf(t.getAmount()));
            if (balance.signum() < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Saldo no disponible");
            t.setBalance(balance.doubleValue());
        }
    }

    @Override
    public List<TransactionDto> getAll() {
        return transactions.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    public TransactionDto getById(Long id) { return toDto(find(id)); }

    @Override
    public TransactionDto getLastByAccountId(Long id) {
        return transactions.findFirstByAccountIdOrderByDateDescIdDesc(id).map(this::toDto).orElse(null);
    }

    @Override
    public TransactionDto create(TransactionDto dto) {
        Account a = lockAccount(dto.getAccountId());
        Transaction t = new Transaction();
        t.setAccountId(a.getId());
        apply(t, dto);
        transactions.save(t);
        recalculate(a);
        return toDto(t);
    }

    private Account lockForTransaction(Long id) {
        Long accountId = transactions.accountIdFor(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Movimiento no encontrado"));
        return lockAccount(accountId);
    }

    @Override
    public TransactionDto update(Long id, TransactionDto dto) {
        Account a = lockForTransaction(id);
        Transaction t = find(id);
        if (dto.getAccountId() != null && !a.getId().equals(dto.getAccountId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cuenta del movimiento no puede cambiar");
        }
        apply(t, dto);
        recalculate(a);
        return toDto(t);
    }

    @Override
    public void deleteById(Long id) {
        Account a = lockForTransaction(id);
        transactions.delete(find(id));
        recalculate(a);
    }

    private String clientName(Long id) {
        Map<?, ?> client = clientApi.getForObject(clientUrl + "/api/clients/{id}", Map.class, id);
        return client == null || client.get("name") == null ? id.toString() : client.get("name").toString();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BankStatementDto> getAllByAccountClientIdAndDateBetween(Long id, Date start, Date end) {
        if (start.after(end)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rango de fechas inválido");
        Calendar day = Calendar.getInstance();
        day.setTime(end);
        day.add(Calendar.DATE, 1);
        Date limit = day.getTime();
        CompletableFuture<String> name = CompletableFuture.supplyAsync(() -> clientName(id)).exceptionally(e -> id.toString());
        List<BankStatementDto> rows = new ArrayList<>();
        for (Account a : accounts.findByClientIdOrderByIdAsc(id)) {
            List<Transaction> movements = transactions.findByAccountIdAndDateGreaterThanEqualAndDateLessThanOrderByDateAscIdAsc(a.getId(), start, limit);
            if (movements.isEmpty()) {
                double balance = transactions.findFirstByAccountIdAndDateBeforeOrderByDateDescIdDesc(a.getId(), limit)
                    .map(Transaction::getBalance).orElse(a.getInitialAmount());
                rows.add(new BankStatementDto(null, null, a.getNumber(), a.getType(), a.getInitialAmount(), a.isActive(), null, 0, balance));
            }
            for (Transaction t : movements) {
                rows.add(new BankStatementDto(t.getDate(), null, a.getNumber(), a.getType(), a.getInitialAmount(), a.isActive(), t.getType(), t.getAmount(), t.getBalance()));
            }
        }
        String client = name.join();
        rows.forEach(row -> row.setClient(client));
        return rows;
    }
}
