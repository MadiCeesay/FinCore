package com.woolu.bill;

/**
 * Billers shown in the app. Payments are simulated (sandbox) until a biller aggregator is connected:
 * the member is debited and the amount is held in BILLS_PAYABLE for that biller.
 */
public enum Biller {
    NAWEC_CASH_POWER("NAWEC Cash Power", "ELECTRICITY", "Meter number", true),
    NAWEC_WATER("NAWEC Water", "WATER", "Customer number", false),
    AIRTIME_QCELL("QCell airtime", "AIRTIME", "Phone number", false),
    AIRTIME_AFRICELL("Africell airtime", "AIRTIME", "Phone number", false),
    AIRTIME_GAMCEL("Gamcel airtime", "AIRTIME", "Phone number", false),
    GOVERNMENT_FEES("Government fees", "GOVERNMENT", "Payment reference", false),
    UTG_FEES("University of The Gambia fees", "SCHOOL", "Student ID", false);

    private final String displayName;
    private final String category;
    private final String referenceLabel;
    private final boolean issuesToken;

    Biller(String displayName, String category, String referenceLabel, boolean issuesToken) {
        this.displayName = displayName;
        this.category = category;
        this.referenceLabel = referenceLabel;
        this.issuesToken = issuesToken;
    }

    public String displayName() {
        return displayName;
    }

    public String category() {
        return category;
    }

    public String referenceLabel() {
        return referenceLabel;
    }

    public boolean issuesToken() {
        return issuesToken;
    }
}
