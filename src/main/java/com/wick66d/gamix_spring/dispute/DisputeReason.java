package com.wick66d.gamix_spring.dispute;

public enum DisputeReason {
    LATE_DELIVERY,
    NOT_RECEIVED,
    NOT_AS_DESCRIBED,
    CODE_NOT_WORKING,
    ACCOUNT_RECOVERED,
    OTHER;

    //    while the seller still has time to deliver, only OTHER is left: the buyer has to explain what is wrong
    public boolean fits(boolean delivered, boolean overdue) {
        return switch (this) {
            case LATE_DELIVERY -> overdue;
            case NOT_RECEIVED -> delivered || overdue;
            case NOT_AS_DESCRIBED, CODE_NOT_WORKING, ACCOUNT_RECOVERED -> delivered;
            case OTHER -> true;
        };
    }
}
