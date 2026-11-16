package com.wick66d.gamix_spring.store;

import java.util.List;
import java.util.UUID;

public interface DeliveredCodes {
    //    caller must check ownership
    List<String> codesFor(UUID reservationId);
}
