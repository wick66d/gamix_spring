package com.wick66d.gamix_spring.dispute;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DisputeReasonTest {

    @ParameterizedTest
    @CsvSource(useHeadersInDisplayName = true, textBlock = """
            reason,            seller has time, overdue, delivered
            LATE_DELIVERY,     false,           true,    false
            NOT_RECEIVED,      false,           true,    true
            NOT_AS_DESCRIBED,  false,           false,   true
            CODE_NOT_WORKING,  false,           false,   true
            ACCOUNT_RECOVERED, false,           false,   true
            OTHER,             true,            true,    true
            """)
    void reasonHasToFitHowFarTheOrderIs(DisputeReason reason, boolean sellerHasTime, boolean overdue, boolean delivered) {
        assertEquals(sellerHasTime, reason.fits(false, false));
        assertEquals(overdue, reason.fits(false, true));
        assertEquals(delivered, reason.fits(true, false));
    }
}
