package com.khetardiary.app.util;

import com.khetardiary.app.data.LeasePayment;
import com.khetardiary.app.data.Loan;
import com.khetardiary.app.data.LoanPayment;

import java.util.List;

/** Small calculations shared by loan and lease screens. */
public final class Finance {

    private Finance() {
    }

    public static double loanInterest(Loan loan, long nowMs) {
        if (loan == null || loan.principal <= 0 || loan.interestRate <= 0) return 0;
        long start = loan.startDate <= 0 ? nowMs : loan.startDate;
        double days = Math.max(0, (nowMs - start) / 86400000.0);
        return loan.principal * loan.interestRate / 100.0 * days / 365.0;
    }

    public static double loanTotalDue(Loan loan, long nowMs) {
        if (loan == null) return 0;
        return loan.principal + loanInterest(loan, nowMs);
    }

    public static double loanPaid(List<LoanPayment> payments) {
        double s = 0;
        if (payments != null) for (LoanPayment p : payments) s += p.amount;
        return s;
    }

    public static double leasePaid(List<LeasePayment> payments) {
        double s = 0;
        if (payments != null) for (LeasePayment p : payments) s += p.amount;
        return s;
    }
}
