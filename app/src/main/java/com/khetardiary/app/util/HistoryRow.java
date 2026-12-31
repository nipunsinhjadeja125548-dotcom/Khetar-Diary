package com.khetardiary.app.util;

/** One row in the History / worker-ledger lists. */
public class HistoryRow {
    public static final int KIND_EXPENSE = 1;
    public static final int KIND_INCOME = 2;
    public static final int KIND_ATTENDANCE = 3;
    public static final int KIND_ADVANCE = 4;

    public int kind;
    public int refId;
    public int workerId; // worker whose attendance / advance this is (for navigation)
    public int cropId;   // crop (0 if none)
    public long date;
    public String title;
    public String subtitle;
    public double amount;
    /** true -> show amount in "income" colour, false -> "expense" colour. */
    public boolean positive;
    /** "paid" / "unpaid" for expense & income rows; null for labour rows. */
    public String paymentStatus;
}
