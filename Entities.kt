package com.dukaanbill.app.data

import androidx.room.*

@Entity data class Shop(@PrimaryKey val id: Int = 1, val name: String, val gstin: String, val address: String, val state: String, val phone: String = "")

@Entity data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, val barcode: String = "", val hsn: String = "",
    val price: Double, val mrp: Double = 0.0, val gstPercent: Double = 0.0,
    val stock: Double = 0.0, val lowStockLevel: Double = 5.0,
    val category: String = "", val unit: String = "pc", val costPrice: Double = 0.0
)

@Entity data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, val phone: String = "", val state: String = "", val balanceDue: Double = 0.0,
    val creditLimit: Double = 0.0,
    val address: String = ""
)

@Entity data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long = System.currentTimeMillis(), val customerId: Long? = null,
    val subtotal: Double, val discount: Double, val gstTotal: Double, val total: Double,
    val paymentMode: String, val paid: Double, val status: String = "PAID"
)

@Entity data class BillItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long, val itemId: Long, val name: String,
    val qty: Double, val price: Double, val gstPercent: Double,
    val unit: String = "pc", val cost: Double = 0.0
)

@Entity data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long, val billId: Long? = null,
    val amount: Double, val date: Long = System.currentTimeMillis(), val mode: String
)
