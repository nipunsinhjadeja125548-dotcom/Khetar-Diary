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
        Attendance.class, Advance.class, Reminder.class, PhotoNote.class, Partner.class,
        Party.class, PartyEntry.class, CalendarTask.class, StockItem.class, StockMove.class,
        Loan.class, LoanPayment.class, Insurance.class, Lease.class, LeasePayment.class
}, version = 3, exportSchema = false)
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

    /**
     * v3: crop budget, receipt photo + due date on transactions, party ledger,
     * crop calendar, stock register, loans, insurance / subsidy, land leases.
     */
    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE crops ADD COLUMN budget REAL NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE expenses ADD COLUMN photo_path TEXT");
            db.execSQL("ALTER TABLE expenses ADD COLUMN due_date INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE incomes ADD COLUMN photo_path TEXT");
            db.execSQL("ALTER TABLE incomes ADD COLUMN due_date INTEGER NOT NULL DEFAULT 0");

            db.execSQL("CREATE TABLE IF NOT EXISTS `parties` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT, `phone` TEXT, `note` TEXT)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `party_entries` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `party_id` INTEGER NOT NULL, " +
                    "`type` TEXT, `amount` REAL NOT NULL, `date` INTEGER NOT NULL, `note` TEXT, " +
                    "FOREIGN KEY(`party_id`) REFERENCES `parties`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_party_entries_party_id` ON `party_entries` (`party_id`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `calendar_tasks` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `crop_id` INTEGER NOT NULL, " +
                    "`title` TEXT, `date` INTEGER NOT NULL, `done` INTEGER NOT NULL, `auto` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`crop_id`) REFERENCES `crops`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_calendar_tasks_crop_id` ON `calendar_tasks` (`crop_id`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `stock_items` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT, `category` TEXT, " +
                    "`unit` TEXT, `qty` REAL NOT NULL)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `stock_moves` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `item_id` INTEGER NOT NULL, " +
                    "`type` TEXT, `qty` REAL NOT NULL, `date` INTEGER NOT NULL, `note` TEXT, " +
                    "FOREIGN KEY(`item_id`) REFERENCES `stock_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_moves_item_id` ON `stock_moves` (`item_id`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `loans` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `lender` TEXT, `direction` TEXT, " +
                    "`principal` REAL NOT NULL, `interest_rate` REAL NOT NULL, `start_date` INTEGER NOT NULL, `note` TEXT)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `loan_payments` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `loan_id` INTEGER NOT NULL, " +
                    "`amount` REAL NOT NULL, `date` INTEGER NOT NULL, `note` TEXT, " +
                    "FOREIGN KEY(`loan_id`) REFERENCES `loans`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_loan_payments_loan_id` ON `loan_payments` (`loan_id`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `insurances` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `crop_id` INTEGER NOT NULL, `kind` TEXT, " +
                    "`title` TEXT, `ref_no` TEXT, `amount` REAL NOT NULL, `date` INTEGER NOT NULL, " +
                    "`status` TEXT, `note` TEXT)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `leases` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `lessor` TEXT, `farm_id` INTEGER NOT NULL, " +
                    "`area` REAL NOT NULL, `unit` TEXT, `start_date` INTEGER NOT NULL, `end_date` INTEGER NOT NULL, " +
                    "`rent_amount` REAL NOT NULL, `note` TEXT)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `lease_payments` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `lease_id` INTEGER NOT NULL, " +
                    "`amount` REAL NOT NULL, `date` INTEGER NOT NULL, `note` TEXT, " +
                    "FOREIGN KEY(`lease_id`) REFERENCES `leases`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_lease_payments_lease_id` ON `lease_payments` (`lease_id`)");
        }
    };

    public static AppDatabase get(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "khetar_diary.db")
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
