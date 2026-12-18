package com.financetracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.financetracker.data.model.Bill;

import java.util.List;

@Dao
public interface BillDao {

    @Insert
    void insert(Bill bill);

    @Update
    void update(Bill bill);

    @Delete
    void delete(Bill bill);

    // All bills ordered by due date (soonest first)
    @Query("SELECT * FROM bills ORDER BY dueDate ASC")
    LiveData<List<Bill>> getAllBills();

    // Unpaid bills only (for the alerts badge count)
    @Query("SELECT * FROM bills WHERE isPaid = 0 ORDER BY dueDate ASC")
    LiveData<List<Bill>> getUnpaidBills();

    // Bills due within the next N days (for WorkManager reminder checks)
    // :fromDate = now in ms, :toDate = now + (days * 86400000)
    @Query("SELECT * FROM bills WHERE isPaid = 0 AND dueDate BETWEEN :fromDate AND :toDate")
    List<Bill> getBillsDueSoon(long fromDate, long toDate);

    // Mark a bill as paid
    @Query("UPDATE bills SET isPaid = 1 WHERE id = :billId")
    void markAsPaid(int billId);

    // Mark a bill as unpaid (undo)
    @Query("UPDATE bills SET isPaid = 0 WHERE id = :billId")
    void markAsUnpaid(int billId);
}
