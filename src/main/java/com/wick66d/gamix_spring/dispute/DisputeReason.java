package com.wick66d.gamix_spring.dispute;

public enum DisputeReason {
    //    only while the order is IN_FULFILLMENT and past deliverBy
    LATE_DELIVERY,

    NOT_RECEIVED,
    NOT_AS_DESCRIBED,
    CODE_NOT_WORKING,
    ACCOUNT_RECOVERED,
    OTHER
}
