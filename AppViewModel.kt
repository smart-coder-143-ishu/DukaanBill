package com.dukaanbill.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dukaanbill.app.data.*
import com.dukaanbill.app.domain.*
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.util.Calendar

data class BillDetail(val bill: Bill, val lines: List<BillItem>, val customer: Customer?, val cats: Map<Long, String> = emptyMap())

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val prefs = app.getSharedPreferences("settings", 0)

    private val defaultCats = setOf("Grains (Anaj)", "Pulses (Dal)", "Vegetables (Sabji)", "Biscuits & Snacks", "Spices (Masale)", "Dairy", "Beverages", "Others")
    init {
        if (!prefs.getBoolean("cats_seeded", false)) prefs.edit().putStringSet("cats", defaultCats).putBoolean("cats_seeded", true).apply()
    }
    val customCats = MutableStateFlow(prefs.getStringSet("cats", emptySet())?.toSet() ?: emptySet())
    fun addCategory(name: String) {
        val n = name.trim()
        if (n.isBlank()) return
        val s = customCats.value + n
        customCats.value = s
        prefs.edit().putStringSet("cats", s).apply()
    }
    fun deleteCategory(name: String) {
        val s = customCats.value - name
        customCats.value = s
        prefs.edit().putStringSet("cats", s).apply()
        viewModelScope.launch { db.itemDao().clearCategory(name) }
    }

    val historyFilter = MutableStateFlow(0)
    fun onboarded() = prefs.getBoolean("onboarded", false)
    fun finishOnboarding() { prefs.edit().putBoolean("onboarded", true).apply() }

    // Sirf dashboard ki recent bills list chhupane ke liye timestamp filter (Bill History safe rahegi)
    val recentClearedAt = MutableStateFlow(prefs.getLong("recent_cleared_at", 0L))
    fun clearRecentBills() {
        val now = System.currentTimeMillis()
        recentClearedAt.value = now
        prefs.edit().putLong("recent_cleared_at", now).apply()
    }

    fun cancelBill(id: Long, onDone: () -> Unit) = viewModelScope.launch {
        val b = db.billDao().byId(id) ?: return@launch
        db.billDao().itemsFor(id).forEach { db.itemDao().addStock(it.itemId, it.qty) }
        val out = b.total - b.paid
        b.customerId?.let { if (out > 0.009) db.customerDao().addBalance(it, -out) }
        db.billDao().deletePayments(id); db.billDao().deleteLines(id); db.billDao().deleteBill(id)
        onDone()
    }

    // Bill history se ek bill delete: stock wapas jude aur customer ka baaki udhaar theek ho (cancel se alag function)
    fun deleteBillFromHistory(id: Long, onDone: () -> Unit = {}) = viewModelScope.launch {
        val b = db.billDao().byId(id) ?: return@launch
        db.billDao().itemsFor(id).forEach { db.itemDao().addStock(it.itemId, it.qty) }
        val due = (b.total - b.paid).coerceAtLeast(0.0)
        b.customerId?.let { cid ->
            if (due > 0.009) db.customerDao().addBalance(cid, -due)
        }
        db.billDao().deletePayments(id)
        db.billDao().deleteLines(id)
        db.billDao().deleteBill(id)
        onDone()
    }

    // Poori bill history clear: har bill ka stock aur baaki udhaar revert karke delete kare
    fun clearAllBillHistory(onDone: () -> Unit = {}) = viewModelScope.launch {
        val all = db.billDao().allOnce()
        for (b in all) {
            db.billDao().itemsFor(b.id).forEach { db.itemDao().addStock(it.itemId, it.qty) }
            val due = (b.total - b.paid).coerceAtLeast(0.0)
            b.customerId?.let { cid ->
                if (due > 0.009) db.customerDao().addBalance(cid, -due)
            }
        }
        db.billDao().deleteAllBillPayments()
        db.billDao().deleteAllLines()
        db.billDao().deleteAllBills()
        onDone()
    }

    fun backupTo(uri: android.net.Uri, onDone: (Boolean) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val app = getApplication<Application>()
        val ok = try {
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
            app.getDatabasePath("dukaanbill.db").inputStream().use { i -> app.contentResolver.openOutputStream(uri)!!.use { o -> i.copyTo(o) } }
            true
        } catch (e: Exception) { false }
        withContext(Dispatchers.Main) { onDone(ok) }
    }

    fun restoreFrom(uri: android.net.Uri, onDone: (Boolean) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val app = getApplication<Application>()
        val ok = try {
            val tmp = java.io.File(app.cacheDir, "restore.db")
            app.contentResolver.openInputStream(uri)!!.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            val head = tmp.inputStream().use { ins -> ByteArray(15).also { ins.read(it) } }
            if (String(head) != "SQLite format 3") false else {
                db.close()
                val f = app.getDatabasePath("dukaanbill.db")
                java.io.File(f.path + "-wal").delete(); java.io.File(f.path + "-shm").delete()
                tmp.copyTo(f, true)
                true
            }
        } catch (e: Exception) { false }
        withContext(Dispatchers.Main) { onDone(ok) }
    }
    fun settleBill(id: Long, amount: Double, onDone: () -> Unit = {}) = viewModelScope.launch {
        val b = db.billDao().byId(id) ?: return@launch
        val due = (b.total - b.paid).coerceAtLeast(0.0)
        val pay = amount.coerceIn(0.0, due)
        if (pay <= 0.0) return@launch
        val np = b.paid + pay
        db.billDao().updatePaid(id, np, if (b.total - np <= 0.009) "PAID" else "DUE")
        b.customerId?.let {
            db.customerDao().addBalance(it, -pay)
            db.billDao().insertPayment(Payment(customerId = it, billId = id, amount = pay, mode = "CASH"))
        }
        onDone()
    }

    val themeMode = MutableStateFlow(prefs.getInt("theme", 0))
    val lang = MutableStateFlow(prefs.getString("lang", "en") ?: "en")
    val logoRev = MutableStateFlow(0)
    val premium = MutableStateFlow(prefs.getBoolean("premium", false))
    val upiId = MutableStateFlow(prefs.getString("upi", "") ?: "")
    val footerNote = MutableStateFlow(prefs.getString("note", "") ?: "")
    fun setUpi(v: String) { upiId.value = v; prefs.edit().putString("upi", v).apply() }
    fun setNote(v: String) { footerNote.value = v; prefs.edit().putString("note", v).apply() }
    fun setPremium(b: Boolean) { premium.value = b; prefs.edit().putBoolean("premium", b).apply() }

    fun setTheme(m: Int) { themeMode.value = m; prefs.edit().putInt("theme", m).apply() }
    fun setLang(l: String) { lang.value = l; prefs.edit().putString("lang", l).apply() }
    fun setLogo(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        LogoStore.save(getApplication(), uri); logoRev.value = logoRev.value + 1
    }
    fun removeLogo() = viewModelScope.launch(Dispatchers.IO) {
        LogoStore.delete(getApplication()); logoRev.value = logoRev.value + 1
    }
    suspend fun billDetail(id: Long): BillDetail? = withContext(Dispatchers.IO) {
        val b = db.billDao().byId(id) ?: return@withContext null
        val ls = db.billDao().itemsFor(id)
        val cats = ls.map { it.itemId }.distinct().associateWith { db.itemDao().byId(it)?.category ?: "" }
        BillDetail(b, ls, b.customerId?.let { db.customerDao().byId(it) }, cats)
    }

    val shop = db.shopDao().shop().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val items = db.itemDao().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val frequent = combine(db.billDao().topItemIds(), items) { ids, its -> ids.mapNotNull { id -> its.firstOrNull { it.id == id } } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val categoryList = combine(items, customCats) { its, cs ->
        (cs + its.map { it.category }).filter { it.isNotBlank() }.distinct().sortedBy { it.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val lowStock = db.itemDao().lowStock().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val customers = db.customerDao().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val totalDue = db.customerDao().totalDue().stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)
    val bills = db.billDao().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val headerStyle = MutableStateFlow(prefs.getInt("inv_header", 0))
    fun setHeaderStyle(i: Int) { headerStyle.value = i; prefs.edit().putInt("inv_header", i).apply() }
    val invFont = MutableStateFlow(prefs.getInt("inv_font", 0))
    fun setInvFont(i: Int) { invFont.value = i; prefs.edit().putInt("inv_font", i).apply() }
    val smsDetect = MutableStateFlow(prefs.getBoolean("sms_detect", false))
    fun setSmsDetect(b: Boolean) { smsDetect.value = b; prefs.edit().putBoolean("sms_detect", b).apply() }
    val wmOn = MutableStateFlow(prefs.getBoolean("wm_on", false))
    fun setWmOn(b: Boolean) { wmOn.value = b; prefs.edit().putBoolean("wm_on", b).apply() }
    val wmText = MutableStateFlow(prefs.getString("wm_text", "") ?: "")
    fun setWmText(s: String) { wmText.value = s; prefs.edit().putString("wm_text", s).apply() }
    val allLines = db.billDao().allLines().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val invoiceTheme = MutableStateFlow(prefs.getInt("inv_theme", 0))
    fun setInvoiceTheme(i: Int) { invoiceTheme.value = i; prefs.edit().putInt("inv_theme", i).apply() }
    val topItems = db.billDao().topItems().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val todaySales = db.billDao().salesSince(startOfToday()).stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    private val _cart = MutableStateFlow<List<CartLine>>(emptyList())
    val cart = _cart.asStateFlow()
    val discount = MutableStateFlow(0.0)
    val selectedCustomer = MutableStateFlow<Customer?>(null)

    val totals = combine(_cart, discount, shop, selectedCustomer) { c, d, s, cu ->
        GstCalculator.calculate(c, d, s?.state ?: "", cu?.state ?: "")
    }.stateIn(viewModelScope, SharingStarted.Eagerly, GstCalculator.calculate(emptyList(), 0.0, "", ""))

    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun saveShop(s: Shop) = viewModelScope.launch { db.shopDao().save(s) }
    fun saveItem(i: Item) = viewModelScope.launch {
        if (i.id == 0L && i.barcode.isNotBlank()) {
            val ex = db.itemDao().byBarcode(i.barcode)
            if (ex != null) { db.itemDao().save(ex.copy(stock = ex.stock + i.stock)); return@launch }
        }
        db.itemDao().save(i)
    }
    fun deleteItem(i: Item) = viewModelScope.launch { db.itemDao().delete(i) }
    fun saveCustomer(c: Customer) = viewModelScope.launch { db.customerDao().save(c) }
    fun deleteCustomer(c: Customer) = viewModelScope.launch { db.customerDao().delete(c) }

    fun addToCart(item: Item, qty: Double = 1.0) {
        val cur = _cart.value
        val ex = cur.find { it.itemId == item.id }
        _cart.value = if (ex != null) cur.map { if (it.itemId == item.id) it.copy(qty = it.qty + qty) else it }
        else cur + CartLine(item.id, item.name, qty, item.price, item.gstPercent, item.unit)
    }
    fun addByBarcode(code: String, onResult: (Item?) -> Unit) = viewModelScope.launch {
        val found = db.itemDao().byBarcode(code.trim())
        if (found != null && found.unit == "pc") addToCart(found)
        onResult(found)
    }
    fun changeQty(id: Long, delta: Double) {
        _cart.value = _cart.value.map { if (it.itemId == id) it.copy(qty = it.qty + delta) else it }.filter { it.qty > 0 }
    }
    fun clearCart() { _cart.value = emptyList(); discount.value = 0.0; selectedCustomer.value = null }

    /** paid < total -> remainder goes to customer's khata (udhaar). */
    fun saveBill(mode: String, paid: Double, onDone: () -> Unit) = viewModelScope.launch {
        val t = totals.value
        val lines = _cart.value
        if (lines.isEmpty()) return@launch
        val cust = selectedCustomer.value
        val due = (t.finalPayable - paid).coerceAtLeast(0.0)
        val billId = db.billDao().insertBill(Bill(
            customerId = cust?.id, subtotal = t.originalTotal, discount = t.discount,
            gstTotal = t.includedGst, total = t.finalPayable, paymentMode = mode, paid = paid,
            status = if (due > 0) "DUE" else "PAID"))
        db.billDao().insertItems(lines.map { BillItem(billId = billId, itemId = it.itemId, name = it.name, qty = it.qty, price = it.price, gstPercent = it.gstPercent, unit = it.unit, cost = db.itemDao().byId(it.itemId)?.costPrice ?: 0.0) })
        lines.forEach { db.itemDao().reduceStock(it.itemId, it.qty) }
        if (cust != null && due > 0) db.customerDao().addBalance(cust.id, due)
        clearCart()
        onDone()
    }

    fun receivePayment(c: Customer, amount: Double, mode: String) = viewModelScope.launch {
        db.billDao().insertPayment(Payment(customerId = c.id, amount = amount, mode = mode))
        db.customerDao().addBalance(c.id, -amount)
    }
}
