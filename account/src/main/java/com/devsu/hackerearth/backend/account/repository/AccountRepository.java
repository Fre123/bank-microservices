package com.devsu.hackerearth.backend.account.repository;

import java.util.List;
import java.util.Optional;
import javax.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.devsu.hackerearth.backend.account.model.Account;

public interface AccountRepository extends JpaRepository<Account, Long> {
    List<Account> findByClientIdOrderByIdAsc(Long clientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> lockById(@Param("id") Long id);
}
