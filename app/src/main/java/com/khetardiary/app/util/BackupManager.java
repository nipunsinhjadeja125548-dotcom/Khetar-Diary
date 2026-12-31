package com.khetardiary.app.util;

import android.content.Context;

import com.khetardiary.app.data.Advance;
import com.khetardiary.app.data.AdvanceItem;
import com.khetardiary.app.data.AppDatabase;
import com.khetardiary.app.data.Attendance;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.data.KhetarDao;
import com.khetardiary.app.data.Partner;
import com.khetardiary.app.data.PhotoNote;
import com.khetardiary.app.data.Reminder;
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
    private static final int FORMAT_VERSION = 2;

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
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
        });

        // Cancel alarms that belonged to the old data and schedule the restored reminders.
        for (Reminder r : oldReminders) {
            ReminderScheduler.cancel(c, r.id);
        }
        ReminderScheduler.rescheduleAll(c.getApplicationContext());
    }
}
