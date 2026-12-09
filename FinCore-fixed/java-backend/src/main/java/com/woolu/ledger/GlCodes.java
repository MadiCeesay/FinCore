package com.woolu.ledger;

/** General-ledger codes used for lines that are not a member account. */
public final class GlCodes {

    /** Member savings and osusu balances: a liability of the institution. */
    public static final String MEMBER_DEPOSITS = "LIAB:MEMBER_DEPOSITS";
    /** Loans owed by members: an asset of the institution. */
    public static final String LOANS_RECEIVABLE = "ASSET:LOANS_RECEIVABLE";
    /** Money received from a mobile money provider, waiting for settlement. */
    public static final String MOBILE_MONEY_CLEARING = "ASSET:MOBILE_MONEY_CLEARING:";
    /** Bill payments collected, owed to the biller. */
    public static final String BILLS_PAYABLE = "LIAB:BILLS_PAYABLE:";
    /** Opening balances loaded when an institution joins (demo data and migrations). */
    public static final String OPENING_BALANCES = "EQUITY:OPENING_BALANCES";

    private GlCodes() {
    }
}
