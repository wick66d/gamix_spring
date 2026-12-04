package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.shared.Currency;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerAccount {
    @Id
    @GeneratedValue
    private UUID id;

    @Enumerated(EnumType.STRING)
    private LedgerType type;
    private UUID ownerId;
    @Enumerated(EnumType.STRING)
    private Currency currency;


    public LedgerAccount(LedgerType type, UUID ownerId, Currency currency) {
        this.type = type;
        this.ownerId = ownerId;
        this.currency = currency;
    }
}

