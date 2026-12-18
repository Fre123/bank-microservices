package com.devsu.hackerearth.backend.account.service;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.model.dto.PartialAccountDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;

@Service
@Transactional
public class AccountServiceImpl implements AccountService {
    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    public AccountServiceImpl(AccountRepository accounts, TransactionRepository transactions) {
        this.accounts = accounts;
        this.transactions = transactions;
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuenta no encontrada");
    }

    private AccountDto toDto(Account a) {
        return new AccountDto(a.getId(), a.getNumber(), a.getType(), a.getInitialAmount(), a.isActive(), a.getClientId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountDto> getAll() {
        return accounts.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    public AccountDto getById(Long id) {
        return toDto(accounts.findById(id).orElseThrow(this::missing));
    }

    private AccountDto save(Account account, AccountDto dto) {
        if (dto.getClientId() == null || dto.getNumber() == null || dto.getNumber().trim().isEmpty()
                || !Double.isFinite(dto.getInitialAmount()) || dto.getInitialAmount() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos de cuenta inválidos");
        }
        BeanUtils.copyProperties(dto, account, "id");
        return toDto(accounts.save(account));
    }

    @Override
    public AccountDto create(AccountDto dto) {
        return save(new Account(), dto);
    }

    @Override
    public AccountDto update(AccountDto dto) {
        Account account = accounts.lockById(dto.getId()).orElseThrow(this::missing);
        if (transactions.existsByAccountId(account.getId()) && (account.getInitialAmount() != dto.getInitialAmount()
                || !account.getClientId().equals(dto.getClientId()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta ya tiene movimientos");
        }
        return save(account, dto);
    }

    @Override
    public AccountDto partialUpdate(Long id, PartialAccountDto dto) {
        Account account = accounts.lockById(id).orElseThrow(this::missing);
        account.setActive(dto.isActive());
        return toDto(account);
    }

    @Override
    public void deleteById(Long id) {
        Account account = accounts.lockById(id).orElseThrow(this::missing);
        if (transactions.existsByAccountId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta ya tiene movimientos");
        }
        accounts.delete(account);
    }
}
