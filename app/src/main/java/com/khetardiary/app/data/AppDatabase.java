package com.khetardiary.app.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {
        Farm.class, Crop.class, Expense.class, Income.class, Worker.class,
        Attendance.class, Advance.class, Reminder.class, PhotoNote.class, Partner.class
}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract KhetarDao dao();

    private static volatile AppDatabase INSTANCE;

    /** v2: payment status (paid / unpaid) on expenses and incomes. */
    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE expenses ADD COLUMN payment_status TEXT NOT NULL DEFAULT 'paid'");
            db.execSQL("ALTER TABLE incomes ADD COLUMN payment_status TEXT NOT NULL DEFAULT 'paid'");
        }
    };

    public static AppDatabase get(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "khetar_diary.db")
                            .addMigrations(MIGRATION_1_2)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
