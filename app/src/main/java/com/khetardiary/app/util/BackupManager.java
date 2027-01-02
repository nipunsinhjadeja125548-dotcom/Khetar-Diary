package com.khetardiary.app.util;

import android.content.Context;

import com.khetardiary.app.data.Advance;
import com.khetardiary.app.data.AdvanceItem;
import com.khetardiary.app.data.AppDatabase;
import com.khetardiary.app.data.Attendance;
import com.khetardiary.app.data.CalendarTask;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.data.Insurance;
import com.khetardiary.app.data.KhetarDao;
import com.khetardiary.app.data.Lease;
import com.khetardiary.app.data.LeasePayment;
import com.khetardiary.app.data.Loan;
import com.khetardiary.app.data.LoanPayment;
import com.khetardiary.app.data.Partner;
import com.khetardiary.app.data.Party;
import com.khetardiary.app.data.PartyEntry;
import com.khetardiary.app.data.PhotoNote;
import com.khetardiary.app.data.Reminder;
import com.khetardiary.app.data.StockItem;
import com.khetardiary.app.data.StockMove;
import com.khetardiary.app.data.Worker;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Creates and restores complete JSON backups of the database. */
public final class BackupManager {

    public static final String APP_TAG = "KhetarDiary";
    private static final int FORMAT_VERSION = 3;

    private BackupManager() {
    }

    public static File backupDir(Context c) {
        File d = new File(c.getFilesDir(), "backups");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    // ------------------------------------------------------------ export

    public static File createBackup(Context c, AppDatabase db) throws Exception {
        JSONObject root = toJson(db);
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File file = new File(backupDir(c), "khetar_backup_" + stamp + ".json");
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(root.toString(1).getBytes(StandardCharsets.UTF_8));
        }
        return file;
    }

    public static JSONObject toJson(AppDatabase db) throws JSONException {
        KhetarDao dao = db.dao();
        JSONObject root = new JSONObject();
        root.put("app", APP_TAG);
        root.put("version", FORMAT_VERSION);
        root.put("exportedAt", System.currentTimeMillis());

        JSONArray farms = new JSONArray();
        for (Farm x : dao.getAllFarms()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("name", nz(x.name));
            o.put("area", x.area);
            o.put("unit", nz(x.unit));
            o.put("village", nz(x.village));
            o.put("note", nz(x.note));
            o.put("createdAt", x.createdAt);
            farms.put(o);
        }
        root.put("farms", farms);

        JSONArray crops = new JSONArray();
        for (Crop x : dao.getAllCropsPlain()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("farmId", x.farmId);
            o.put("name", nz(x.name));
            o.put("season", nz(x.season));
            o.put("startDate", x.startDate);
            o.put("budget", x.budget);
            crops.put(o);
        }
        root.put("crops", crops);

        JSONArray expenses = new JSONArray();
        for (Expense x : dao.getAllExpenses()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("cropId", x.cropId);
            o.put("type", Fmt.canonicalExpenseType(x.type));
            o.put("amount", x.amount);
            o.put("date", x.date);
            o.put("paymentStatus", Fmt.normalizePaymentStatus(x.paymentStatus));
            o.put("note", nz(x.note));
            o.put("photoPath", nz(x.photoPath));
            o.put("dueDate", x.dueDate);
            expenses.put(o);
        }
        root.put("expenses", expenses);

        JSONArray incomes = new JSONArray();
        for (Income x : dao.getAllIncomes()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("cropId", x.cropId);
            o.put("quantity", x.quantity);
            o.put("rate", x.rate);
            o.put("amount", x.amount);
            o.put("date", x.date);
            o.put("paymentStatus", Fmt.normalizePaymentStatus(x.paymentStatus));
            o.put("note", nz(x.note));
            o.put("photoPath", nz(x.photoPath));
            o.put("dueDate", x.dueDate);
            incomes.put(o);
        }
        root.put("incomes", incomes);

        JSONArray workers = new JSONArray();
        for (Worker x : dao.getAllWorkers()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("name", nz(x.name));
            o.put("phone", nz(x.phone));
            workers.put(o);
        }
        root.put("workers", workers);

        JSONArray attendance = new JSONArray();
        for (Attendance x : dao.getAllAttendancePlain()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("workerId", x.workerId);
            o.put("cropId", x.cropId);
            o.put("date", x.date);
            o.put("wage", x.wage);
            attendance.put(o);
        }
        root.put("attendance", attendance);

        JSONArray advances = new JSONArray();
        for (Advance x : dao.getAllAdvances()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("workerId", x.workerId);
            o.put("amount", x.amount);
            o.put("date", x.date);
            o.put("note", nz(x.note));
            advances.put(o);
        }
        root.put("advances", advances);

        JSONArray reminders = new JSONArray();
        for (Reminder x : dao.getAllReminders()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            if (x.cropId == null) o.put("cropId", JSONObject.NULL);
            else o.put("cropId", x.cropId);
            o.put("title", nz(x.title));
            o.put("dateTime", x.dateTime);
            reminders.put(o);
        }
        root.put("reminders", reminders);

        JSONArray photos = new JSONArray();
        for (PhotoNote x : dao.getAllPhotoNotes()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("cropId", x.cropId);
            o.put("photoPath", nz(x.photoPath));
            o.put("note", nz(x.note));
            o.put("date", x.date);
            photos.put(o);
        }
        root.put("photos", photos);

        JSONArray partners = new JSONArray();
        for (Partner x : dao.getAllPartners()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("cropId", x.cropId);
            o.put("name", nz(x.name));
            o.put("incomeSharePercent", x.incomeSharePercent);
            o.put("expenseSharePercent", x.expenseSharePercent);
            o.put("amountTaken", x.amountTaken);
            partners.put(o);
        }
        root.put("partners", partners);

        JSONArray parties = new JSONArray();
        for (Party x : dao.getAllParties()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("name", nz(x.name));
            o.put("phone", nz(x.phone));
            o.put("note", nz(x.note));
            parties.put(o);
        }
        root.put("parties", parties);

        JSONArray partyEntries = new JSONArray();
        for (PartyEntry x : dao.getAllPartyEntries()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("partyId", x.partyId);
            o.put("type", nz(x.type));
            o.put("amount", x.amount);
            o.put("date", x.date);
            o.put("note", nz(x.note));
            partyEntries.put(o);
        }
        root.put("partyEntries", partyEntries);

        JSONArray tasks = new JSONArray();
        for (CalendarTask x : dao.getAllCalendarTasks()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("cropId", x.cropId);
            o.put("title", nz(x.title));
            o.put("date", x.date);
            o.put("done", x.done);
            o.put("auto", x.auto);
            tasks.put(o);
        }
        root.put("calendarTasks", tasks);

        JSONArray stockItems = new JSONArray();
        for (StockItem x : dao.getAllStockItems()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("name", nz(x.name));
            o.put("category", nz(x.category));
            o.put("unit", nz(x.unit));
            o.put("qty", x.qty);
            stockItems.put(o);
        }
        root.put("stockItems", stockItems);

        JSONArray stockMoves = new JSONArray();
        for (StockMove x : dao.getAllStockMoves()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("itemId", x.itemId);
            o.put("type", nz(x.type));
            o.put("qty", x.qty);
            o.put("date", x.date);
            o.put("note", nz(x.note));
            stockMoves.put(o);
        }
        root.put("stockMoves", stockMoves);

        JSONArray loans = new JSONArray();
        for (Loan x : dao.getAllLoans()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("lender", nz(x.lender));
            o.put("direction", nz(x.direction));
            o.put("principal", x.principal);
            o.put("interestRate", x.interestRate);
            o.put("startDate", x.startDate);
            o.put("note", nz(x.note));
            loans.put(o);
        }
        root.put("loans", loans);

        JSONArray loanPayments = new JSONArray();
        for (LoanPayment x : dao.getAllLoanPayments()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("loanId", x.loanId);
            o.put("amount", x.amount);
            o.put("date", x.date);
            o.put("note", nz(x.note));
            loanPayments.put(o);
        }
        root.put("loanPayments", loanPayments);

        JSONArray insurances = new JSONArray();
        for (Insurance x : dao.getAllInsurances()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("cropId", x.cropId);
            o.put("kind", nz(x.kind));
            o.put("title", nz(x.title));
            o.put("refNo", nz(x.refNo));
            o.put("amount", x.amount);
            o.put("date", x.date);
            o.put("status", nz(x.status));
            o.put("note", nz(x.note));
            insurances.put(o);
        }
        root.put("insurances", insurances);

        JSONArray leases = new JSONArray();
        for (Lease x : dao.getAllLeases()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("lessor", nz(x.lessor));
            o.put("farmId", x.farmId);
            o.put("area", x.area);
            o.put("unit", nz(x.unit));
            o.put("startDate", x.startDate);
            o.put("endDate", x.endDate);
            o.put("rentAmount", x.rentAmount);
            o.put("note", nz(x.note));
            leases.put(o);
        }
        root.put("leases", leases);

        JSONArray leasePayments = new JSONArray();
        for (LeasePayment x : dao.getAllLeasePayments()) {
            JSONObject o = new JSONObject();
            o.put("id", x.id);
            o.put("leaseId", x.leaseId);
            o.put("amount", x.amount);
            o.put("date", x.date);
            o.put("note", nz(x.note));
            leasePayments.put(o);
        }
        root.put("leasePayments", leasePayments);

        return root;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    // ------------------------------------------------------------ import

    public static String readFile(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /** Replaces ALL current data with the contents of the backup. */
    public static void restore(Context c, AppDatabase db, String json) throws Exception {
        JSONObject root = new JSONObject(json);
        if (!APP_TAG.equals(root.optString("app"))) {
            throw new IllegalArgumentException("Not a Khetar Diary backup");
        }
        final KhetarDao dao = db.dao();
        final List<Reminder> oldReminders = dao.getAllReminders();

        db.runInTransaction(() -> {
            dao.clearAll();
            try {
                JSONArray farms = root.optJSONArray("farms");
                if (farms != null) {
                    for (int i = 0; i < farms.length(); i++) {
                        JSONObject o = farms.getJSONObject(i);
                        Farm x = new Farm();
                        x.id = o.optInt("id");
                        x.name = o.optString("name");
                        x.area = o.optDouble("area", 0);
                        x.unit = o.optString("unit", "");
                        x.village = o.optString("village", "");
                        x.note = o.optString("note", "");
                        x.createdAt = o.optLong("createdAt", System.currentTimeMillis());
                        dao.insertFarm(x);
                    }
                }
                JSONArray crops = root.optJSONArray("crops");
                if (crops != null) {
                    for (int i = 0; i < crops.length(); i++) {
                        JSONObject o = crops.getJSONObject(i);
                        Crop x = new Crop();
                        x.id = o.optInt("id");
                        x.farmId = o.optInt("farmId");
                        x.name = o.optString("name");
                        x.season = o.optString("season");
                        x.startDate = o.optLong("startDate", System.currentTimeMillis());
                        x.budget = o.optDouble("budget", 0);
                        dao.insertCrop(x);
                    }
                }
                JSONArray expenses = root.optJSONArray("expenses");
                if (expenses != null) {
                    for (int i = 0; i < expenses.length(); i++) {
                        JSONObject o = expenses.getJSONObject(i);
                        Expense x = new Expense();
                        x.id = o.optInt("id");
                        x.cropId = o.optInt("cropId");
                        x.type = Fmt.canonicalExpenseType(o.optString("type", "other"));
                        x.amount = o.optDouble("amount", 0);
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.paymentStatus = Fmt.normalizePaymentStatus(o.optString("paymentStatus", "paid"));
                        x.note = o.optString("note", "");
                        x.photoPath = o.optString("photoPath", "");
                        x.dueDate = o.optLong("dueDate", 0);
                        dao.insertExpense(x);
                    }
                }
                JSONArray incomes = root.optJSONArray("incomes");
                if (incomes != null) {
                    for (int i = 0; i < incomes.length(); i++) {
                        JSONObject o = incomes.getJSONObject(i);
                        Income x = new Income();
                        x.id = o.optInt("id");
                        x.cropId = o.optInt("cropId");
                        x.quantity = o.optDouble("quantity", 0);
                        x.rate = o.optDouble("rate", 0);
                        x.amount = o.optDouble("amount", 0);
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.paymentStatus = Fmt.normalizePaymentStatus(o.optString("paymentStatus", "paid"));
                        x.note = o.optString("note", "");
                        x.photoPath = o.optString("photoPath", "");
                        x.dueDate = o.optLong("dueDate", 0);
                        dao.insertIncome(x);
                    }
                }
                JSONArray workers = root.optJSONArray("workers");
                if (workers != null) {
                    for (int i = 0; i < workers.length(); i++) {
                        JSONObject o = workers.getJSONObject(i);
                        Worker x = new Worker();
                        x.id = o.optInt("id");
                        x.name = o.optString("name");
                        x.phone = o.optString("phone", "");
                        dao.insertWorker(x);
                    }
                }
                JSONArray attendance = root.optJSONArray("attendance");
                if (attendance != null) {
                    for (int i = 0; i < attendance.length(); i++) {
                        JSONObject o = attendance.getJSONObject(i);
                        Attendance x = new Attendance();
                        x.id = o.optInt("id");
                        x.workerId = o.optInt("workerId");
                        x.cropId = o.optInt("cropId");
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.wage = o.optDouble("wage", 0);
                        dao.insertAttendance(x);
                    }
                }
                JSONArray advances = root.optJSONArray("advances");
                if (advances != null) {
                    for (int i = 0; i < advances.length(); i++) {
                        JSONObject o = advances.getJSONObject(i);
                        Advance x = new Advance();
                        x.id = o.optInt("id");
                        x.workerId = o.optInt("workerId");
                        x.amount = o.optDouble("amount", 0);
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.note = o.optString("note", "");
                        dao.insertAdvance(x);
                    }
                }
                JSONArray reminders = root.optJSONArray("reminders");
                if (reminders != null) {
                    for (int i = 0; i < reminders.length(); i++) {
                        JSONObject o = reminders.getJSONObject(i);
                        Reminder x = new Reminder();
                        x.id = o.optInt("id");
                        x.cropId = o.isNull("cropId") ? null : o.optInt("cropId");
                        x.title = o.optString("title");
                        x.dateTime = o.optLong("dateTime", System.currentTimeMillis());
                        dao.insertReminder(x);
                    }
                }
                JSONArray photos = root.optJSONArray("photos");
                if (photos != null) {
                    for (int i = 0; i < photos.length(); i++) {
                        JSONObject o = photos.getJSONObject(i);
                        PhotoNote x = new PhotoNote();
                        x.id = o.optInt("id");
                        x.cropId = o.optInt("cropId");
                        x.photoPath = o.optString("photoPath");
                        x.note = o.optString("note", "");
                        x.date = o.optLong("date", System.currentTimeMillis());
                        dao.insertPhoto(x);
                    }
                }
                JSONArray partners = root.optJSONArray("partners");
                if (partners != null) {
                    for (int i = 0; i < partners.length(); i++) {
                        JSONObject o = partners.getJSONObject(i);
                        Partner x = new Partner();
                        x.id = o.optInt("id");
                        x.cropId = o.optInt("cropId");
                        x.name = o.optString("name");
                        x.incomeSharePercent = o.optDouble("incomeSharePercent", 0);
                        x.expenseSharePercent = o.optDouble("expenseSharePercent", 0);
                        x.amountTaken = o.optDouble("amountTaken", 0);
                        dao.insertPartner(x);
                    }
                }
                JSONArray parties = root.optJSONArray("parties");
                if (parties != null) {
                    for (int i = 0; i < parties.length(); i++) {
                        JSONObject o = parties.getJSONObject(i);
                        Party x = new Party();
                        x.id = o.optInt("id");
                        x.name = o.optString("name");
                        x.phone = o.optString("phone", "");
                        x.note = o.optString("note", "");
                        dao.insertParty(x);
                    }
                }
                JSONArray partyEntries = root.optJSONArray("partyEntries");
                if (partyEntries != null) {
                    for (int i = 0; i < partyEntries.length(); i++) {
                        JSONObject o = partyEntries.getJSONObject(i);
                        PartyEntry x = new PartyEntry();
                        x.id = o.optInt("id");
                        x.partyId = o.optInt("partyId");
                        x.type = o.optString("type", "udhar");
                        x.amount = o.optDouble("amount", 0);
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.note = o.optString("note", "");
                        dao.insertPartyEntry(x);
                    }
                }
                JSONArray tasks = root.optJSONArray("calendarTasks");
                if (tasks != null) {
                    for (int i = 0; i < tasks.length(); i++) {
                        JSONObject o = tasks.getJSONObject(i);
                        CalendarTask x = new CalendarTask();
                        x.id = o.optInt("id");
                        x.cropId = o.optInt("cropId");
                        x.title = o.optString("title");
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.done = o.optInt("done", 0);
                        x.auto = o.optInt("auto", 0);
                        dao.insertCalendarTask(x);
                    }
                }
                JSONArray stockItems = root.optJSONArray("stockItems");
                if (stockItems != null) {
                    for (int i = 0; i < stockItems.length(); i++) {
                        JSONObject o = stockItems.getJSONObject(i);
                        StockItem x = new StockItem();
                        x.id = o.optInt("id");
                        x.name = o.optString("name");
                        x.category = o.optString("category", "other");
                        x.unit = o.optString("unit", "");
                        x.qty = o.optDouble("qty", 0);
                        dao.insertStockItem(x);
                    }
                }
                JSONArray stockMoves = root.optJSONArray("stockMoves");
                if (stockMoves != null) {
                    for (int i = 0; i < stockMoves.length(); i++) {
                        JSONObject o = stockMoves.getJSONObject(i);
                        StockMove x = new StockMove();
                        x.id = o.optInt("id");
                        x.itemId = o.optInt("itemId");
                        x.type = o.optString("type", "in");
                        x.qty = o.optDouble("qty", 0);
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.note = o.optString("note", "");
                        dao.insertStockMove(x);
                    }
                }
                JSONArray loans = root.optJSONArray("loans");
                if (loans != null) {
                    for (int i = 0; i < loans.length(); i++) {
                        JSONObject o = loans.getJSONObject(i);
                        Loan x = new Loan();
                        x.id = o.optInt("id");
                        x.lender = o.optString("lender");
                        x.direction = o.optString("direction", "taken");
                        x.principal = o.optDouble("principal", 0);
                        x.interestRate = o.optDouble("interestRate", 0);
                        x.startDate = o.optLong("startDate", System.currentTimeMillis());
                        x.note = o.optString("note", "");
                        dao.insertLoan(x);
                    }
                }
                JSONArray loanPayments = root.optJSONArray("loanPayments");
                if (loanPayments != null) {
                    for (int i = 0; i < loanPayments.length(); i++) {
                        JSONObject o = loanPayments.getJSONObject(i);
                        LoanPayment x = new LoanPayment();
                        x.id = o.optInt("id");
                        x.loanId = o.optInt("loanId");
                        x.amount = o.optDouble("amount", 0);
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.note = o.optString("note", "");
                        dao.insertLoanPayment(x);
                    }
                }
                JSONArray insurances = root.optJSONArray("insurances");
                if (insurances != null) {
                    for (int i = 0; i < insurances.length(); i++) {
                        JSONObject o = insurances.getJSONObject(i);
                        Insurance x = new Insurance();
                        x.id = o.optInt("id");
                        x.cropId = o.optInt("cropId", 0);
                        x.kind = o.optString("kind", "insurance");
                        x.title = o.optString("title");
                        x.refNo = o.optString("refNo", "");
                        x.amount = o.optDouble("amount", 0);
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.status = o.optString("status", "pending");
                        x.note = o.optString("note", "");
                        dao.insertInsurance(x);
                    }
                }
                JSONArray leases = root.optJSONArray("leases");
                if (leases != null) {
                    for (int i = 0; i < leases.length(); i++) {
                        JSONObject o = leases.getJSONObject(i);
                        Lease x = new Lease();
                        x.id = o.optInt("id");
                        x.lessor = o.optString("lessor");
                        x.farmId = o.optInt("farmId", 0);
                        x.area = o.optDouble("area", 0);
                        x.unit = o.optString("unit", "");
                        x.startDate = o.optLong("startDate", System.currentTimeMillis());
                        x.endDate = o.optLong("endDate", System.currentTimeMillis());
                        x.rentAmount = o.optDouble("rentAmount", 0);
                        x.note = o.optString("note", "");
                        dao.insertLease(x);
                    }
                }
                JSONArray leasePayments = root.optJSONArray("leasePayments");
                if (leasePayments != null) {
                    for (int i = 0; i < leasePayments.length(); i++) {
                        JSONObject o = leasePayments.getJSONObject(i);
                        LeasePayment x = new LeasePayment();
                        x.id = o.optInt("id");
                        x.leaseId = o.optInt("leaseId");
                        x.amount = o.optDouble("amount", 0);
                        x.date = o.optLong("date", System.currentTimeMillis());
                        x.note = o.optString("note", "");
                        dao.insertLeasePayment(x);
                    }
                }
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
        });

        // Cancel alarms that belonged to the old data and schedule the restored reminders.
        for (Reminder r : oldReminders) {
            ReminderScheduler.cancel(c, r.id);
        }
        ReminderScheduler.rescheduleAll(c.getApplicationContext());
        DueScheduler.rescheduleAll(c.getApplicationContext());
    }
}
