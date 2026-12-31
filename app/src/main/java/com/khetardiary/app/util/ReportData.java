package com.khetardiary.app.util;

import com.khetardiary.app.data.Advance;
import com.khetardiary.app.data.Attendance;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.data.KhetarDao;
import com.khetardiary.app.data.Partner;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Profit & loss calculator.
 * Total expense (investment) of a crop = recorded expenses + labour wages from attendance.
 * NOTE: advances are a payment against wages, not an extra cost, so they are not counted again.
 * Bhagiya (partner) settlement: partner share of income - partner share of expense - amount already taken.
 * Paid / unpaid is tracked separately; all recorded entries count in the profit & loss.
 */
public class ReportData {

    public static class PartnerShare {
        public Partner partner;
        public double incomeShare;
        public double expenseShare;
        public double net; // > 0 : pay to partner, < 0 : recover from partner
    }

    public static class CropTotals {
        public Crop crop;
        public String farmName;
        public double income;
        public double otherExpense;
        public double wages;
        public double totalExpense;
        public double net;
        public double unpaidIncome;
        public double unpaidExpense;
        public LinkedHashMap<String, Double> expenseByType = new LinkedHashMap<>();
        public List<PartnerShare> partners = new ArrayList<>();
    }

    /** Income and expense totals for one calendar month. */
    public static class MonthTotals {
        public int year;
        public int month; // Calendar.MONTH (0-based)
        public double income;
        public double expense;

        public double net() {
            return income - expense;
        }
    }

    public double income;
    public double otherExpense;
    public double wages;
    public double totalExpense;
    public double net;
    public double unpaidIncome;
    public double unpaidExpense;
    public List<CropTotals> crops = new ArrayList<>();
    /** Month-wise totals, newest month first. */
    public List<MonthTotals> months = new ArrayList<>();

    private static void addMonth(Map<Integer, MonthTotals> map, long date, double income, double expense) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(date);
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int key = year * 12 + month;
        MonthTotals m = map.get(key);
        if (m == null) {
            m = new MonthTotals();
            m.year = year;
            m.month = month;
            map.put(key, m);
        }
        m.income += income;
        m.expense += expense;
    }

    /**
     * Loads everything from the database and calculates totals.
     * @param onlyCropId null for all crops, otherwise a single crop id
     */
    public static ReportData load(KhetarDao dao, Integer onlyCropId) {
        ReportData data = new ReportData();

        Map<Integer, String> farmNames = new HashMap<>();
        for (Farm f : dao.getAllFarms()) farmNames.put(f.id, f.name);

        Map<Integer, List<Expense>> expenses = new HashMap<>();
        for (Expense e : dao.getAllExpenses()) {
            expenses.computeIfAbsent(e.cropId, k -> new ArrayList<>()).add(e);
        }
        Map<Integer, List<Income>> incomes = new HashMap<>();
        for (Income i : dao.getAllIncomes()) {
            incomes.computeIfAbsent(i.cropId, k -> new ArrayList<>()).add(i);
        }
        Map<Integer, List<Attendance>> attendance = new HashMap<>();
        for (Attendance a : dao.getAllAttendancePlain()) {
            attendance.computeIfAbsent(a.cropId, k -> new ArrayList<>()).add(a);
        }
        Map<Integer, List<Partner>> partners = new HashMap<>();
        for (Partner p : dao.getAllPartners()) {
            partners.computeIfAbsent(p.cropId, k -> new ArrayList<>()).add(p);
        }

        Map<Integer, MonthTotals> monthMap = new HashMap<>();

        for (Crop c : dao.getAllCropsPlain()) {
            if (onlyCropId != null && c.id != onlyCropId) continue;
            CropTotals t = new CropTotals();
            t.crop = c;
            t.farmName = farmNames.containsKey(c.farmId) ? farmNames.get(c.farmId) : "";

            List<Expense> cropExpenses = expenses.get(c.id);
            if (cropExpenses != null) {
                for (Expense e : cropExpenses) {
                    t.otherExpense += e.amount;
                    if (Fmt.isUnpaid(e.paymentStatus)) t.unpaidExpense += e.amount;
                    String type = Fmt.canonicalExpenseType(e.type);
                    Double old = t.expenseByType.get(type);
                    t.expenseByType.put(type, (old == null ? 0 : old) + e.amount);
                    addMonth(monthMap, e.date, 0, e.amount);
                }
            }
            List<Income> cropIncomes = incomes.get(c.id);
            if (cropIncomes != null) {
                for (Income i : cropIncomes) {
                    t.income += i.amount;
                    if (Fmt.isUnpaid(i.paymentStatus)) t.unpaidIncome += i.amount;
                    addMonth(monthMap, i.date, i.amount, 0);
                }
            }
            List<Attendance> cropAttendance = attendance.get(c.id);
            if (cropAttendance != null) {
                for (Attendance a : cropAttendance) {
                    t.wages += a.wage;
                    addMonth(monthMap, a.date, 0, a.wage);
                }
            }
            t.totalExpense = t.otherExpense + t.wages;
            t.net = t.income - t.totalExpense;

            List<Partner> cropPartners = partners.get(c.id);
            if (cropPartners != null) {
                for (Partner p : cropPartners) {
                    PartnerShare s = new PartnerShare();
                    s.partner = p;
                    s.incomeShare = t.income * p.incomeSharePercent / 100.0;
                    s.expenseShare = t.totalExpense * p.expenseSharePercent / 100.0;
                    s.net = s.incomeShare - s.expenseShare - p.amountTaken;
                    t.partners.add(s);
                }
            }

            data.crops.add(t);
            data.income += t.income;
            data.otherExpense += t.otherExpense;
            data.wages += t.wages;
            data.unpaidIncome += t.unpaidIncome;
            data.unpaidExpense += t.unpaidExpense;
        }
        data.totalExpense = data.otherExpense + data.wages;
        data.net = data.income - data.totalExpense;

        // Newest month first
        List<Integer> keys = new ArrayList<>(monthMap.keySet());
        keys.sort((a, b) -> Integer.compare(b, a));
        for (Integer k : keys) data.months.add(monthMap.get(k));
        return data;
    }
}
