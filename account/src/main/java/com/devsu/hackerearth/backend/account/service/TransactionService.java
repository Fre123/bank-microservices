package com.devsu.hackerearth.backend.account.service;

import java.util.Date;
import java.util.List;
import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;

public interface TransactionService {
    List<TransactionDto> getAll();
    TransactionDto getById(Long id);
    TransactionDto create(TransactionDto dto);
    TransactionDto update(Long id, TransactionDto dto);
    void deleteById(Long id);
    List<BankStatementDto> getAllByAccountClientIdAndDateBetween(Long clientId, Date start, Date end);
    TransactionDto getLastByAccountId(Long accountId);
}
