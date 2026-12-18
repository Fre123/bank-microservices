package com.devsu.hackerearth.backend.account.repository;

import java.util.List;
import java.util.Optional;
import java.util.Date;
import org.springframework.data.jpa.repository.JpaRepository;
import com.devsu.hackerearth.backend.account.model.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    @org.springframework.data.jpa.repository.Query("select t.accountId from Transaction t where t.id = :id")
    Optional<Long> accountIdFor(@org.springframework.data.repository.query.Param("id") Long id);

    boolean existsByAccountId(Long accountId);
    List<Transaction> findByAccountIdOrderByDateAscIdAsc(Long accountId);
    Optional<Transaction> findFirstByAccountIdOrderByDateDescIdDesc(Long accountId);
    Optional<Transaction> findFirstByAccountIdAndDateBeforeOrderByDateDescIdDesc(Long accountId, Date end);
    List<Transaction> findByAccountIdAndDateGreaterThanEqualAndDateLessThanOrderByDateAscIdAsc(Long accountId, Date start, Date end);
}
