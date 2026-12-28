package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.shared.Currency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface LedgerAccountRepository extends JpaRepository<LedgerAccount, UUID> {
    Optional<LedgerAccount> findByTypeAndOwnerIdAndCurrency(LedgerType type, UUID ownerId, Currency currency);

    @Query(value = """
            select * FROM ledger_account
            where type = :type and owner_id = :ownerId and currency = :currency
            FOR NO KEY UPDATE
            """, nativeQuery = true)
    Optional<LedgerAccount> findByTypeAndOwnerIdAndCurrencyForNoKeyUpdate(@Param("type") String type, @Param("ownerId") UUID ownerId, @Param("currency") String currency);

    default Optional<LedgerAccount> findByTypeAndOwnerIdAndCurrencyForUpdate(LedgerType type, UUID ownerId, Currency currency) {
        return findByTypeAndOwnerIdAndCurrencyForNoKeyUpdate(type.name(), ownerId, currency.name());
    }

    @Modifying
    @Query(value = """
            INSERT into ledger_account (id, type, owner_id, currency)
                        VALUES (gen_random_uuid(), :type, :ownerId, :currency)
            ON CONFLICT (type, owner_id, currency) DO nothing;
            """, nativeQuery = true)
    void insertIfMissing(@Param("type") String type, @Param("ownerId") UUID ownerId, @Param("currency") String currency);
}
