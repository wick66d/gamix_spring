package com.wick66d.gamix_spring.ledger;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerTransfer {
    @Id
    @GeneratedValue
    private UUID id;
    @ManyToOne
    @JoinColumn(name = "from_account_id")
    private LedgerAccount fromAccount;
    @ManyToOne
    @JoinColumn(name = "to_account_id")
    private LedgerAccount toAccount;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ledger_posting_id", nullable = false, updatable = false)
    private LedgerPosting ledgerPosting;
    private BigDecimal amount;

    public LedgerTransfer(LedgerAccount fromAccount, LedgerAccount toAccount, LedgerPosting ledgerPosting, BigDecimal amount) {
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        if (fromAccount.getId().equals(toAccount.getId()) || fromAccount.getCurrency() != toAccount.getCurrency())
            throw new IllegalArgumentException("LedgerTransfer id or currency at construct time");
        this.ledgerPosting = ledgerPosting;
        if (amount == null || amount.compareTo(new BigDecimal("0.00")) <= 0)
            throw new IllegalArgumentException("LedgerTransfer at construct time");
        this.amount = amount;
    }

}
