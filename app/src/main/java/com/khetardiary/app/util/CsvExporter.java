package com.khetardiary.app.util;

import android.content.Context;

import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.data.Insurance;
import com.khetardiary.app.data.KhetarDao;
import com.khetardiary.app.data.Lease;
import com.khetardiary.app.data.LeasePayment;
import com.khetardiary.app.data.Loan;
import com.khetardiary.app.data.LoanPayment;
import com.khetardiary.app.data.Party;
import com.khetardiary.app.data.PartyEntry;
import com.khetardiary.app.data.StockItem;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Exports all major registers as a single Excel-friendly CSV (UTF-8 with BOM). */
public final class CsvExporter {

    private CsvExporter() {
    }

    private static String q(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static String date(long ms) {
        if (ms <= 0) return "";
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(ms));
    }

    public static void writeTo(OutputStream raw, Context c, KhetarDao dao) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("\uFEFF");
        Map<Integer, String> cropNames = new HashMap<>();
        for (Crop cr : dao.getAllCropsPlain()) cropNames.put(cr.id, cr.name);

        sb.append("Khetar Diary export,").append(q(date(System.currentTimeMillis()))).append("\n\n");

        sb.append("EXPENSES\n");
        sb.append("Date,Crop,Type,Amount,Status,Note\n");
        for (Expense e : dao.getAllExpenses()) {
            sb.append(date(e.date)).append(",")
                    .append(q(cropNames.get(e.cropId))).append(",")
                    .append(q(Fmt.expenseType(c, e.type))).append(",")
                    .append(Fmt.num(e.amount)).append(",")
                    .append(q(Fmt.paymentStatus(c, e.paymentStatus))).append(",")
                    .append(q(e.note)).append("\n");
        }

        sb.append("\nINCOME\n");
        sb.append("Date,Crop,Quantity,Rate,Amount,Status,Note\n");
        for (Income i : dao.getAllIncomes()) {
            sb.append(date(i.date)).append(",")
                    .append(q(cropNames.get(i.cropId))).append(",")
                    .append(Fmt.num(i.quantity)).append(",")
                    .append(Fmt.num(i.rate)).append(",")
                    .append(Fmt.num(i.amount)).append(",")
                    .append(q(Fmt.paymentStatus(c, i.paymentStatus))).append(",")
                    .append(q(i.note)).append("\n");
        }

        sb.append("\nCROP BUDGETS\n");
        sb.append("Crop,Season,Start date,Planned budget\n");
        for (Crop cr : dao.getAllCropsPlain()) {
            sb.append(q(cr.name)).append(",").append(q(Fmt.season(c, cr.season))).append(",")
                    .append(date(cr.startDate)).append(",").append(Fmt.num(cr.budget)).append("\n");
        }

        Map<Integer, Party> parties = new HashMap<>();
        for (Party p : dao.getAllParties()) parties.put(p.id, p);
        sb.append("\nPARTY LEDGER\n");
        sb.append("Date,Party,Phone,Type,Amount,Note\n");
        for (PartyEntry pe : dao.getAllPartyEntries()) {
            Party p = parties.get(pe.partyId);
            sb.append(date(pe.date)).append(",")
                    .append(q(p == null ? "" : p.name)).append(",")
                    .append(q(p == null ? "" : p.phone)).append(",")
                    .append(q("udhar".equals(pe.type) ? "Udhar" : "Jama")).append(",")
                    .append(Fmt.num(pe.amount)).append(",")
                    .append(q(pe.note)).append("\n");
        }

        sb.append("\nLOANS\n");
        sb.append("Lender,Direction,Principal,Interest %,Start date,Note\n");
        for (Loan l : dao.getAllLoans()) {
            sb.append(q(l.lender)).append(",").append(q(l.direction)).append(",")
                    .append(Fmt.num(l.principal)).append(",").append(Fmt.num(l.interestRate)).append(",")
                    .append(date(l.startDate)).append(",").append(q(l.note)).append("\n");
        }
        sb.append("\nLOAN PAYMENTS\nLoan id,Date,Amount,Note\n");
        for (LoanPayment lp : dao.getAllLoanPayments()) {
            sb.append(lp.loanId).append(",").append(date(lp.date)).append(",")
                    .append(Fmt.num(lp.amount)).append(",").append(q(lp.note)).append("\n");
        }

        sb.append("\nLEASES\n");
        sb.append("Owner/Farmer,Area,Unit,Start,End,Total rent,Note\n");
        for (Lease l : dao.getAllLeases()) {
            sb.append(q(l.lessor)).append(",").append(Fmt.num(l.area)).append(",")
                    .append(q(l.unit)).append(",").append(date(l.startDate)).append(",")
                    .append(date(l.endDate)).append(",").append(Fmt.num(l.rentAmount)).append(",")
                    .append(q(l.note)).append("\n");
        }
        sb.append("\nLEASE PAYMENTS\nLease id,Date,Amount,Note\n");
        for (LeasePayment lp : dao.getAllLeasePayments()) {
            sb.append(lp.leaseId).append(",").append(date(lp.date)).append(",")
                    .append(Fmt.num(lp.amount)).append(",").append(q(lp.note)).append("\n");
        }

        sb.append("\nSTOCK\nItem,Category,Unit,Quantity\n");
        for (StockItem s : dao.getAllStockItems()) {
            sb.append(q(s.name)).append(",").append(q(s.category)).append(",")
                    .append(q(s.unit)).append(",").append(Fmt.num(s.qty)).append("\n");
        }

        sb.append("\nINSURANCE & SUBSIDY\n");
        sb.append("Date,Type,Title,Ref no,Amount,Status,Note\n");
        for (Insurance in : dao.getAllInsurances()) {
            sb.append(date(in.date)).append(",").append(q(in.kind)).append(",")
                    .append(q(in.title)).append(",").append(q(in.refNo)).append(",")
                    .append(Fmt.num(in.amount)).append(",").append(q(in.status)).append(",")
                    .append(q(in.note)).append("\n");
        }

        raw.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        raw.flush();
    }
}
