package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.shared.Currency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface LedgerAccountRepository extends JpaRepository<LedgerAccount, UUID> {
    Optional<LedgerAccount> findByTypeAndOwnerIdAndCurrency(LedgerType type, UUID ownerId, Currency currency);

    @Modifying
    @Query(value = """
            INSERT into ledger_account (id, type, owner_id, currency)
                        VALUES (gen_random_uuid(), :type, :ownerId, :currency)
            ON CONFLICT DO nothing 
            """, nativeQuery = true)
    void insertIfMissing(String type, UUID ownerId, String currency);
}
