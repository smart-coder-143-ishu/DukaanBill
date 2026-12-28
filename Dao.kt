package com.dukaanbill.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao interface ShopDao {
    @Query("SELECT * FROM Shop WHERE id=1") fun shop(): Flow<Shop?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(s: Shop)
}

@Dao interface ItemDao {
    @Query("SELECT * FROM Item ORDER BY name") fun all(): Flow<List<Item>>
    @Query("SELECT * FROM Item WHERE stock <= lowStockLevel") fun lowStock(): Flow<List<Item>>
    @Query("SELECT * FROM Item WHERE barcode=:code ORDER BY id LIMIT 1") suspend fun byBarcode(code: String): Item?
    @Query("UPDATE Item SET stock = stock + :qty WHERE id=:id") suspend fun addStock(id: Long, qty: Double)
    @Query("SELECT * FROM Item WHERE id=:id") suspend fun byId(id: Long): Item?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(i: Item): Long
    @Delete suspend fun delete(i: Item)
    @Query("UPDATE Item SET category = '' WHERE category = :c") suspend fun clearCategory(c: String)
    @Query("UPDATE Item SET stock = stock - :qty WHERE id=:id") suspend fun reduceStock(id: Long, qty: Double)
}

@Dao interface CustomerDao {
    @Query("SELECT * FROM Customer ORDER BY name") fun all(): Flow<List<Customer>>
    @Query("SELECT IFNULL(SUM(balanceDue),0) FROM Customer") fun totalDue(): Flow<Double>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(c: Customer): Long
    @Delete suspend fun delete(c: Customer)
    @Query("SELECT * FROM Customer WHERE id=:id") suspend fun byId(id: Long): Customer?
    @Query("UPDATE Customer SET balanceDue = balanceDue + :delta WHERE id=:id") suspend fun addBalance(id: Long, delta: Double)
}

data class TopItem(val name: String, val total: Double)

@Dao interface BillDao {
    @Query("SELECT name AS name, SUM(qty * price) AS total FROM BillItem GROUP BY name ORDER BY total DESC LIMIT 5") fun topItems(): Flow<List<TopItem>>
    @Query("SELECT * FROM Bill ORDER BY date DESC") fun all(): Flow<List<Bill>>
    @Query("SELECT * FROM Bill ORDER BY date DESC") suspend fun allOnce(): List<Bill>
    @Query("SELECT IFNULL(SUM(total),0) FROM Bill WHERE date >= :from") fun salesSince(from: Long): Flow<Double>
    @Query("SELECT * FROM Bill WHERE id=:id") suspend fun byId(id: Long): Bill?
    @Query("SELECT * FROM BillItem WHERE billId=:id") suspend fun itemsFor(id: Long): List<BillItem>
    @Query("SELECT itemId FROM BillItem GROUP BY itemId ORDER BY COUNT(*) DESC LIMIT 10") fun topItemIds(): Flow<List<Long>>
    @Query("SELECT * FROM Bill WHERE total - paid > 0.009 ORDER BY date DESC") suspend fun pendingBills(): List<Bill>
    @Query("SELECT * FROM BillItem") fun allLines(): Flow<List<BillItem>>
    @Query("DELETE FROM Bill WHERE id=:id") suspend fun deleteBill(id: Long)
    @Query("DELETE FROM BillItem WHERE billId=:id") suspend fun deleteLines(id: Long)
    @Query("DELETE FROM Payment WHERE billId=:id") suspend fun deletePayments(id: Long)
    @Query("DELETE FROM Bill") suspend fun deleteAllBills()
    @Query("DELETE FROM BillItem") suspend fun deleteAllLines()
    @Query("DELETE FROM Payment WHERE billId IS NOT NULL") suspend fun deleteAllBillPayments()
    @Query("UPDATE Bill SET paid=:paid, status=:status WHERE id=:id") suspend fun updatePaid(id: Long, paid: Double, status: String)
    @Insert suspend fun insertBill(b: Bill): Long
    @Insert suspend fun insertItems(items: List<BillItem>)
    @Insert suspend fun insertPayment(p: Payment)
}
