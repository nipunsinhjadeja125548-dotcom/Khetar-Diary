package com.khetardiary.app.util;

import android.content.Context;

import com.khetardiary.app.R;
import com.khetardiary.app.data.CalendarTask;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.data.KhetarDao;

import java.util.Calendar;
import java.util.Locale;

/**
 * Built-in crop knowledge: per-acre budget templates and a basic crop calendar
 * (sowing, irrigation, fertiliser, spray and harvest reminders).
 */
public final class CropTemplates {

    private CropTemplates() {
    }

    /** Approximate default total expense per acre (₹) by crop name. */
    public static double budgetPerAcre(String cropName) {
        String n = cropName == null ? "" : cropName.toLowerCase(Locale.ROOT);
        if (n.contains("cotton") || n.contains("કપાસ") || n.contains("कपास")) return 25000;
        if (n.contains("wheat") || n.contains("ઘઉં") || n.contains("ઘઉ") || n.contains("गेहू")) return 15000;
        if (n.contains("groundnut") || n.contains("મગફળી") || n.contains("मूंगफली")) return 22000;
        if (n.contains("paddy") || n.contains("rice") || n.contains("ડાંગર") || n.contains("ચોખા") || n.contains("धान")) return 18000;
        if (n.contains("bajra") || n.contains("બાજરી") || n.contains("बाजरा")) return 12000;
        if (n.contains("maize") || n.contains("મકાઈ") || n.contains("मक्का")) return 15000;
        if (n.contains("cumin") || n.contains("જીરું") || n.contains("जीरा")) return 18000;
        if (n.contains("onion") || n.contains("ડુંગળી") || n.contains("प्याज")) return 35000;
        if (n.contains("tomato") || n.contains("ટામેટ") || n.contains("टमाटर")) return 40000;
        if (n.contains("potato") || n.contains("બટાક") || n.contains("आलू")) return 30000;
        if (n.contains("sugarcane") || n.contains("શેરડી") || n.contains("गन्ना")) return 50000;
        if (n.contains("castor") || n.contains("એરંડા") || n.contains("अरंडी")) return 15000;
        if (n.contains("mustard") || n.contains("રાઈ") || n.contains("सरसों")) return 12000;
        if (n.contains("sesame") || n.contains("તલ") || n.contains("तिल")) return 12000;
        if (n.contains("chilli") || n.contains("મરચ") || n.contains("मिर्च")) return 30000;
        if (n.contains("banana") || n.contains("કેળ") || n.contains("केला")) return 60000;
        if (n.contains("fennel") || n.contains("વરિયાળી") || n.contains("सौंफ")) return 18000;
        if (n.contains("fenugreek") || n.contains("મેથી") || n.contains("मेथी")) return 15000;
        return 20000;
    }

    /** Converts an area in the given farm unit to acres. */
    public static double toAcres(double area, String unit) {
        if (unit == null) return area;
        switch (unit) {
            case "hectare": return area * 2.47105;
            case "guntha": return area * 0.025;
            case "bigha": return area * 0.4;
            default: return area;
        }
    }

    /** Suggested budget for a crop on a farm (0 when area/unit missing). */
    public static double suggestedBudget(String cropName, Farm farm) {
        if (farm == null) return 0;
        double acres = toAcres(farm.area, farm.unit);
        if (acres <= 0) return 0;
        return Math.round(budgetPerAcre(cropName) * acres / 100.0) * 100.0;
    }

    /** Adds a basic sowing / irrigation / spray / harvest schedule for a newly created crop. */
    public static void generateDefaultTasks(Context c, KhetarDao dao, Crop crop) {
        if (crop == null) return;
        long start = Dates.normalize(crop.startDate <= 0 ? Dates.today() : crop.startDate);
        String title = c.getString(R.string.task_sowing);
        add(dao, crop.id, title, start, 0);
        add(dao, crop.id, c.getString(R.string.task_irrigation), start + 7L * 86400000L, 0);
        add(dao, crop.id, c.getString(R.string.task_weeding), start + 15L * 86400000L, 0);
        add(dao, crop.id, c.getString(R.string.task_fertilizer), start + 21L * 86400000L, 0);
        add(dao, crop.id, c.getString(R.string.task_irrigation), start + 30L * 86400000L, 0);
        add(dao, crop.id, c.getString(R.string.task_spray), start + 42L * 86400000L, 0);
        add(dao, crop.id, c.getString(R.string.task_fertilizer), start + 55L * 86400000L, 0);
        add(dao, crop.id, c.getString(R.string.task_irrigation), start + 70L * 86400000L, 0);
        add(dao, crop.id, c.getString(R.string.task_spray), start + 85L * 86400000L, 0);
        add(dao, crop.id, c.getString(R.string.task_harvest), start + 130L * 86400000L, 0);
    }

    private static void add(KhetarDao dao, int cropId, String title, long date, int done) {
        CalendarTask t = new CalendarTask();
        t.cropId = cropId;
        t.title = title;
        t.date = date;
        t.done = done;
        t.auto = 1;
        dao.insertCalendarTask(t);
    }

    /** Day difference helper used by list badges. */
    public static long daysFromToday(long date) {
        Calendar a = Calendar.getInstance();
        Calendar b = Calendar.getInstance();
        a.setTimeInMillis(Dates.normalize(Dates.today()));
        b.setTimeInMillis(Dates.normalize(date));
        long diff = b.getTimeInMillis() - a.getTimeInMillis();
        return Math.round(diff / 86400000.0);
    }
}
