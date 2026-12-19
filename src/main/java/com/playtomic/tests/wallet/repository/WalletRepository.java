package com.playtomic.tests.wallet.repository;

import com.playtomic.tests.wallet.model.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@RepositoryRestResource(exported = false)
public interface WalletRepository extends JpaRepository<Wallet, UUID> {
    @Modifying
    @Transactional
    @Query("update Wallet w set w.balance = w.balance + :amount where w.id = :id")
    int increaseBalance(@Param("id") UUID id, @Param("amount") BigDecimal amount);
}
