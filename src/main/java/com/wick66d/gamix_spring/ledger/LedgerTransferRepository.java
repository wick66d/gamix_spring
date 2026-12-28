package com.wick66d.gamix_spring.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface LedgerTransferRepository extends JpaRepository<LedgerTransfer, UUID> {
    @Query("select coalesce(sum(t.amount), 0) from LedgerTransfer t where t.toAccount = :account")
    BigDecimal sumIncoming(@Param("account") LedgerAccount account);

    @Query("select coalesce(sum(t.amount), 0) from LedgerTransfer t where t.fromAccount = :account")
    BigDecimal sumOutgoing(@Param("account") LedgerAccount account);

    @Query("""
            select t.fromAccount.type as fromType, t.toAccount.type as toType, t.amount as amount
            from LedgerTransfer  t
            where t.ledgerPosting = :posting
            """)
    List<TransferAmount> findAmountsByPosting(@Param("posting") LedgerPosting posting);


    @Query("select coalesce(sum(t.amount), 0) from LedgerTransfer t where t.ledgerPosting = :posting")
    BigDecimal sumByPosting(@Param("posting") LedgerPosting posting);

    default BigDecimal balanceOf(LedgerAccount account) {
        return sumIncoming(account).subtract(sumOutgoing(account));
    }

}
