package com.wick66d.gamix_spring.ledger;

import java.math.BigDecimal;

public interface TransferAmount {
    LedgerType getFromType();

    LedgerType getToType();

    BigDecimal getAmount();
}
