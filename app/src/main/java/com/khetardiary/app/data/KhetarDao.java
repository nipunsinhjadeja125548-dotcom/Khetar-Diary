package com.khetardiary.app.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface KhetarDao {

    // ------------------------------------------------------------------ Farm
    @Insert
    long insertFarm(Farm farm);

    @Update
    void updateFarm(Farm farm);

    @Delete
    void deleteFarm(Farm farm);

    @Query("SELECT * FROM farms ORDER BY name COLLATE NOCASE")
    List<Farm> getAllFarms();

    @Query("SELECT * FROM farms WHERE id = :id")
    Farm getFarm(int id);

    @Query("SELECT COUNT(*) FROM crops WHERE farm_id = :farmId")
    int countCropsOfFarm(int farmId);

    // ------------------------------------------------------------------ Crop
    @Insert
    long insertCrop(Crop crop);

    @Update
    void updateCrop(Crop crop);

    @Delete
    void deleteCrop(Crop crop);

    @Query("SELECT * FROM crops WHERE id = :id")
    Crop getCrop(int id);

    @Query("SELECT c.*, f.name AS farmName FROM crops c JOIN farms f ON f.id = c.farm_id " +
            "ORDER BY c.start_date DESC, c.id DESC")
    List<CropWithFarm> getAllCropsWithFarm();

    @Query("SELECT c.*, f.name AS farmName FROM crops c JOIN farms f ON f.id = c.farm_id " +
            "WHERE c.farm_id = :farmId ORDER BY c.start_date DESC, c.id DESC")
    List<CropWithFarm> getCropsByFarm(int farmId);

    @Query("SELECT * FROM crops")
    List<Crop> getAllCropsPlain();

    // ------------------------------------------------------------------ Expense
    @Insert
    long insertExpense(Expense expense);

    @Update
    void updateExpense(Expense expense);

    @Delete
    void deleteExpense(Expense expense);

    @Query("SELECT * FROM expenses WHERE id = :id")
    Expense getExpense(int id);

    @Query("SELECT e.*, c.name AS cropName FROM expenses e JOIN crops c ON c.id = e.crop_id " +
            "ORDER BY e.date DESC, e.id DESC")
    List<ExpenseItem> getAllExpenseItems();

    @Query("SELECT e.*, c.name AS cropName FROM expenses e JOIN crops c ON c.id = e.crop_id " +
            "WHERE e.crop_id = :cropId ORDER BY e.date DESC, e.id DESC")
    List<ExpenseItem> getExpenseItemsByCrop(int cropId);

    @Query("SELECT * FROM expenses")
    List<Expense> getAllExpenses();

    @Query("SELECT COUNT(*) FROM expenses WHERE crop_id = :cropId")
    int countExpensesOfCrop(int cropId);

    // ------------------------------------------------------------------ Income
    @Insert
    long insertIncome(Income income);

    @Update
    void updateIncome(Income income);

    @Delete
    void deleteIncome(Income income);

    @Query("SELECT * FROM incomes WHERE id = :id")
    Income getIncome(int id);

    @Query("SELECT i.*, c.name AS cropName FROM incomes i JOIN crops c ON c.id = i.crop_id " +
            "ORDER BY i.date DESC, i.id DESC")
    List<IncomeItem> getAllIncomeItems();

    @Query("SELECT i.*, c.name AS cropName FROM incomes i JOIN crops c ON c.id = i.crop_id " +
            "WHERE i.crop_id = :cropId ORDER BY i.date DESC, i.id DESC")
    List<IncomeItem> getIncomeItemsByCrop(int cropId);

    @Query("SELECT * FROM incomes")
    List<Income> getAllIncomes();

    @Query("SELECT COUNT(*) FROM incomes WHERE crop_id = :cropId")
    int countIncomesOfCrop(int cropId);

    // ------------------------------------------------------------------ Worker
    @Insert
    long insertWorker(Worker worker);

    @Update
    void updateWorker(Worker worker);

    @Delete
    void deleteWorker(Worker worker);

    @Query("SELECT * FROM workers WHERE id = :id")
    Worker getWorker(int id);

    @Query("SELECT w.*, " +
            "IFNULL((SELECT SUM(a.wage) FROM attendance a WHERE a.worker_id = w.id), 0) AS totalWages, " +
            "IFNULL((SELECT SUM(d.amount) FROM advances d WHERE d.worker_id = w.id), 0) AS totalAdvance " +
            "FROM workers w ORDER BY w.name COLLATE NOCASE")
    List<WorkerSummary> getWorkerSummaries();

    @Query("SELECT * FROM workers ORDER BY name COLLATE NOCASE")
    List<Worker> getAllWorkers();

    // ------------------------------------------------------------------ Attendance
    @Insert
    long insertAttendance(Attendance attendance);

    @Update
    void updateAttendance(Attendance attendance);

    @Delete
    void deleteAttendance(Attendance attendance);

    @Query("SELECT a.*, w.name AS workerName, c.name AS cropName FROM attendance a " +
            "JOIN workers w ON w.id = a.worker_id JOIN crops c ON c.id = a.crop_id " +
            "WHERE a.crop_id = :cropId AND a.date = :date ORDER BY w.name COLLATE NOCASE")
    List<AttendanceItem> getAttendanceItemsForDay(int cropId, long date);

    @Query("SELECT a.*, w.name AS workerName, c.name AS cropName FROM attendance a " +
            "JOIN workers w ON w.id = a.worker_id JOIN crops c ON c.id = a.crop_id " +
            "WHERE a.worker_id = :workerId ORDER BY a.date DESC, a.id DESC")
    List<AttendanceItem> getAttendanceItemsByWorker(int workerId);

    @Query("SELECT a.*, w.name AS workerName, c.name AS cropName FROM attendance a " +
            "JOIN workers w ON w.id = a.worker_id JOIN crops c ON c.id = a.crop_id " +
            "ORDER BY a.date DESC, a.id DESC")
    List<AttendanceItem> getAllAttendanceItems();

    @Query("SELECT * FROM attendance WHERE crop_id = :cropId")
    List<Attendance> getAttendanceByCrop(int cropId);

    @Query("SELECT * FROM attendance")
    List<Attendance> getAllAttendancePlain();

    @Query("SELECT wage FROM attendance WHERE worker_id = :workerId ORDER BY date DESC, id DESC LIMIT 1")
    Double getLastWage(int workerId);

    @Query("SELECT * FROM attendance WHERE worker_id = :workerId AND crop_id = :cropId AND date = :date LIMIT 1")
    Attendance findAttendance(int workerId, int cropId, long date);

    @Query("SELECT * FROM attendance WHERE id = :id")
    Attendance getAttendance(int id);

    // ------------------------------------------------------------------ Advance
    @Insert
    long insertAdvance(Advance advance);

    @Update
    void updateAdvance(Advance advance);

    @Delete
    void deleteAdvance(Advance advance);

    @Query("SELECT * FROM advances WHERE id = :id")
    Advance getAdvance(int id);

    @Query("SELECT a.*, w.name AS workerName FROM advances a JOIN workers w ON w.id = a.worker_id " +
            "WHERE a.worker_id = :workerId ORDER BY a.date DESC, a.id DESC")
    List<AdvanceItem> getAdvanceItemsByWorker(int workerId);

    @Query("SELECT * FROM advances")
    List<Advance> getAllAdvances();

    @Query("SELECT a.*, w.name AS workerName FROM advances a JOIN workers w ON w.id = a.worker_id " +
            "ORDER BY a.date DESC, a.id DESC")
    List<AdvanceItem> getAllAdvanceItems();

    // ------------------------------------------------------------------ Reminder
    @Insert
    long insertReminder(Reminder reminder);

    @Update
    void updateReminder(Reminder reminder);

    @Delete
    void deleteReminder(Reminder reminder);

    @Query("SELECT * FROM reminders WHERE id = :id")
    Reminder getReminder(int id);

    @Query("SELECT r.*, IFNULL(c.name, '') AS cropName FROM reminders r " +
            "LEFT JOIN crops c ON c.id = r.crop_id ORDER BY r.date_time ASC")
    List<ReminderItem> getAllReminderItems();

    @Query("SELECT r.*, IFNULL(c.name, '') AS cropName FROM reminders r " +
            "LEFT JOIN crops c ON c.id = r.crop_id WHERE r.date_time >= :now " +
            "ORDER BY r.date_time ASC LIMIT :limit")
    List<ReminderItem> getUpcomingReminders(long now, int limit);

    @Query("SELECT * FROM reminders")
    List<Reminder> getAllReminders();

    // ------------------------------------------------------------------ PhotoNote
    @Insert
    long insertPhoto(PhotoNote photo);

    @Update
    void updatePhoto(PhotoNote photo);

    @Delete
    void deletePhoto(PhotoNote photo);

    @Query("SELECT * FROM photos WHERE id = :id")
    PhotoNote getPhoto(int id);

    @Query("SELECT p.*, c.name AS cropName FROM photos p JOIN crops c ON c.id = p.crop_id " +
            "ORDER BY p.date DESC, p.id DESC")
    List<PhotoItem> getAllPhotoItems();

    @Query("SELECT p.*, c.name AS cropName FROM photos p JOIN crops c ON c.id = p.crop_id " +
            "WHERE p.crop_id = :cropId ORDER BY p.date DESC, p.id DESC")
    List<PhotoItem> getPhotoItemsByCrop(int cropId);

    @Query("SELECT * FROM photos")
    List<PhotoNote> getAllPhotoNotes();

    // ------------------------------------------------------------------ Partner
    @Insert
    long insertPartner(Partner partner);

    @Update
    void updatePartner(Partner partner);

    @Delete
    void deletePartner(Partner partner);

    @Query("SELECT * FROM partners WHERE crop_id = :cropId ORDER BY id ASC")
    List<Partner> getPartnersByCrop(int cropId);

    @Query("SELECT * FROM partners")
    List<Partner> getAllPartners();

    // ------------------------------------------------------------------ Clear (restore / reset)
    @Query("DELETE FROM partners")
    void clearPartners();

    @Query("DELETE FROM photos")
    void clearPhotos();

    @Query("DELETE FROM reminders")
    void clearReminders();

    @Query("DELETE FROM advances")
    void clearAdvances();

    @Query("DELETE FROM attendance")
    void clearAttendance();

    @Query("DELETE FROM workers")
    void clearWorkers();

    @Query("DELETE FROM incomes")
    void clearIncomes();

    @Query("DELETE FROM expenses")
    void clearExpenses();

    @Query("DELETE FROM crops")
    void clearCrops();

    @Query("DELETE FROM farms")
    void clearFarms();

    /** Deletes every row from every table (children first). Must run inside a transaction. */
    default void clearAll() {
        clearPartners();
        clearPhotos();
        clearReminders();
        clearAdvances();
        clearAttendance();
        clearWorkers();
        clearIncomes();
        clearExpenses();
        clearCrops();
        clearFarms();
    }
}
