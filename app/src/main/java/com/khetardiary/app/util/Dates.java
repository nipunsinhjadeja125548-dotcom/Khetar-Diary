package com.khetardiary.app.util;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;

import java.util.Calendar;
import java.util.function.LongConsumer;

/** Date / time helpers. All dates are stored as local-midnight millisecond values. */
public final class Dates {
    private Dates() {
    }

    public static long today() {
        return normalize(System.currentTimeMillis());
    }

    public static long normalize(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long combine(long dateMidnight, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(dateMidnight);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static int hour(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        return c.get(Calendar.HOUR_OF_DAY);
    }

    public static int minute(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        return c.get(Calendar.MINUTE);
    }

    public static void pickDate(Context ctx, long initial, LongConsumer onPicked) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(initial);
        DatePickerDialog d = new DatePickerDialog(ctx, (view, year, month, day) -> {
            Calendar n = Calendar.getInstance();
            n.set(year, month, day, 0, 0, 0);
            n.set(Calendar.MILLISECOND, 0);
            onPicked.accept(n.getTimeInMillis());
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.show();
    }

    public static void pickTime(Context ctx, long initial, LongConsumer onPicked) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(initial);
        TimePickerDialog d = new TimePickerDialog(ctx, (view, hour, minute) ->
                onPicked.accept(combine(Dates.today(), hour, minute)),
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false);
        d.show();
    }
}
