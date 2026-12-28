@file:OptIn(ExperimentalMaterial3Api::class)

package com.dukaanbill.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dukaanbill.app.data.*
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

internal val noInsets = WindowInsets(0, 0, 0, 0)

@Composable
fun SetupScreen(vm: AppViewModel) {
    var name by remember { mutableStateOf("") }; var gstin by remember { mutableStateOf("") }
    var addr by remember { mutableStateOf("") }; var state by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        GradientHeader {
            Spacer(Modifier.height(24.dp))
            Icon(Icons.Default.Storefront, null, tint = Color.White, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(12.dp))
            Text("DukaanBill", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(t("tagline"), color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(16.dp))
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(t("shop_name"), name, { name = it }); Field(t("gstin_opt"), gstin, { gstin = it })
            Field(t("address"), addr, { addr = it }); Field(t("state"), state, { state = it })
            Field(t("shop_phone"), phone, { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13) }, true)
            Button(
                onClick = { vm.saveShop(Shop(name = name, gstin = gstin, address = addr, state = state, phone = phone)) },
                enabled = name.isNotBlank() && state.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
            ) { Text(t("start")) }
        }
    }
}

@Composable
fun HomeScreen(vm: AppViewModel) {
    val go = LocalNav.current
    val sales by vm.todaySales.collectAsState(); val due by vm.totalDue.collectAsState()
    val low by vm.lowStock.collectAsState(); val shop by vm.shop.collectAsState()
    val bills by vm.bills.collectAsState()
    val clearedAt by vm.recentClearedAt.collectAsState()
    val recentBills = remember(bills, clearedAt) { bills.filter { it.date > clearedAt }.take(30) }
    val pendingList = bills.filter { it.total - it.paid > 0.009 }
    val lang = LocalLang.current
    val dayStart = remember(bills.size) {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayBills = bills.filter { it.date >= dayStart }
    Column(Modifier.fillMaxSize()) {
        GradientHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t("hello"), color = Color.White.copy(alpha = 0.85f))
                    Text(shop?.name ?: "", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = { go("settings") },
                    modifier = Modifier.offset(x = 8.dp).background(Color.White.copy(alpha = 0.18f), CircleShape)
                ) { Icon(Icons.Default.Settings, "Settings", tint = Color.White) }
            }
            Spacer(Modifier.height(14.dp))
            Text(t("today_sales"), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
            Text(money(sales), color = Color.White, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(
                tr("daily_line", lang).format(
                    todayBills.size, money(todayBills.filter { it.paymentMode == "CASH" }.sumOf { it.paid }),
                    money(todayBills.filter { it.paymentMode == "UPI" }.sumOf { it.paid }), money(todayBills.sumOf { it.total - it.paid })
                ),
                color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                t("pending_invoices") + " (${pendingList.size})", money(pendingList.sumOf { it.total - it.paid }),
                Icons.Default.Payments, Bad, Modifier.weight(1f), onClick = { vm.historyFilter.value = 2; go("history") }
            )
            StatCard(t("low_stock_items"), "${low.size}", Icons.Default.Warning, Warn, Modifier.weight(1f), onClick = { go("items") })
        }
        if (low.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            AppCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), onClick = { go("items") }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, null, tint = Warn)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        tr("low_alert", lang).format(low.take(3).joinToString { it.name } + (if (low.size > 3) " +" + (low.size - 3) else "")),
                        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAction(t("new_bill"), Icons.Default.ReceiptLong, { go("bill") }, Modifier.weight(1f))
            QuickAction(t("add_item"), Icons.Default.Add, { go("items") }, Modifier.weight(1f))
            QuickAction(t("khata"), Icons.Default.People, { go("khata") }, Modifier.weight(1f))
            QuickAction(t("reports"), Icons.Default.BarChart, { go("reports") }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(t("recent_bills"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (recentBills.isNotEmpty()) {
                TextButton(
                    onClick = { vm.clearRecentBills() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Clear recent", color = Bad, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (recentBills.isEmpty()) item { EmptyState(t("no_bills")) }
            items(recentBills) { b -> BillRow(b) }
        }
    }
}

@Composable
fun BillRow(b: Bill, onDelete: (() -> Unit)? = null) {
    val nav = LocalNav.current
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val due = b.total - b.paid
    val (key, col) = when {
        due <= 0.009 -> "st_paid" to Good
        b.paid <= 0.009 -> "st_pending" to Bad
        else -> "st_partial" to Warn
    }
    AppCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), onClick = { nav("billdetail/${b.id}") }) {
        Box {
            Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 32.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar("#", MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("#%05d".format(b.id), fontWeight = FontWeight.SemiBold)
                    Text("${fmt.format(Date(b.date))} \u2022 ${t(modeKey(b.paymentMode))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(money(b.total), fontWeight = FontWeight.Bold)
                    if (due > 0.009) Text("${t("due")} ${money(due)}", style = MaterialTheme.typography.bodySmall, color = Bad, fontWeight = FontWeight.SemiBold)
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.padding(start = 4.dp)) {
                        Icon(Icons.Default.Delete, "Delete bill", tint = Bad)
                    }
                }
            }
            Text(
                t(key).uppercase(), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).background(col, RoundedCornerShape(topStart = 20.dp, bottomEnd = 14.dp))
                    .padding(horizontal = 16.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun UpiQrDialog(upi: String, shopName: String, amount: Double, onDismiss: () -> Unit) {
    val bmp = remember(upi, amount) { QrUtil.make(QrUtil.upiUri(upi, shopName, amount, "Bill"), 600) }
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text(t("scan_to_pay"), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(bmp.asImageBitmap(), null, Modifier.size(260.dp).background(Color.White).padding(8.dp))
                Spacer(Modifier.height(10.dp))
                Text(money(amount), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(upi, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text(t("done")) } }
    )
}

@Composable
fun WeightDialog(item: Item, onDismiss: () -> Unit, onAdd: (Double) -> Unit) {
    val big = if (item.unit == "kg") "kg" else "L"
    val small = if (item.unit == "kg") "g" else "ml"
    var amt by remember(item) { mutableStateOf("") }
    var inSmall by remember(item) { mutableStateOf(true) }
    val v = amt.toDoubleOrNull() ?: 0.0
    val base = if (inSmall) v / 1000.0 else v
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text(item.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${money(item.price)} / $big", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Field(t("quantity"), amt, { amt = it }, true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = inSmall, onClick = { inSmall = true }, label = { Text(small) })
                    FilterChip(selected = !inSmall, onClick = { inSmall = false }, label = { Text(big) })
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100, 250, 500, 1000).forEach { n ->
                        AssistChip(onClick = { amt = n.toString(); inSmall = true }, label = { Text(if (n >= 1000) "${n / 1000} $big" else "$n $small") })
                    }
                }
                Text(money(base * item.price), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = { Button(onClick = { onAdd(base) }, enabled = base > 0) { Text(t("add_to_bill")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("cancel")) } }
    )
}

@Composable
fun BillScreen(vm: AppViewModel) {
    val lang = LocalLang.current
    val go = LocalNav.current
    val cart by vm.cart.collectAsState(); val totals by vm.totals.collectAsState()
    val all by vm.items.collectAsState(); val customers by vm.customers.collectAsState()
    val cust by vm.selectedCustomer.collectAsState(); val disc by vm.discount.collectAsState()
    val cats by vm.categoryList.collectAsState(); val premium by vm.premium.collectAsState()
    val upi by vm.upiId.collectAsState(); val shop by vm.shop.collectAsState()
    val freq by vm.frequent.collectAsState()
    var query by remember { mutableStateOf("") }; var mode by remember { mutableStateOf("CASH") }
    var paidText by remember { mutableStateOf("") }; var menu by remember { mutableStateOf(false) }
    var scan by remember { mutableStateOf(false) }
    var cat by remember { mutableStateOf<String?>(null) }
    var weightItem by remember { mutableStateOf<Item?>(null) }
    var showQr by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf(false) }
    var limitWarn by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    fun createInvoice() { vm.saveBill(mode, paidText.toDoubleOrNull() ?: totals.finalPayable) { paidText = ""; created = true } }
    val snack = remember { SnackbarHostState() }; val scope = rememberCoroutineScope()
    val pool = if (query.isNotBlank()) all.filter { it.name.contains(query, true) || it.barcode == query }
    else if (cat != null) all.filter { it.category == cat } else emptyList()
    val matches = pool.take(40)
    fun pick(i: Item) { if (i.unit == "pc") vm.addToCart(i) else weightItem = i; query = "" }

    if (scan) BarcodeScannerDialog(onClose = { scan = false }, onCode = { code ->
        scan = false
        vm.addByBarcode(code) { found ->
            if (found != null && found.unit != "pc") weightItem = found
            else scope.launch {
                snack.showSnackbar(if (found != null) tr("added_msg", lang).format(found.name) else tr("not_found", lang).format(code))
            }
        }
    })
    weightItem?.let { wi -> WeightDialog(wi, onDismiss = { weightItem = null }, onAdd = { q -> vm.addToCart(wi, q); weightItem = null }) }
    limitWarn?.let { (after, limit) ->
        AlertDialog(
            onDismissRequest = { limitWarn = null }, shape = RoundedCornerShape(28.dp),
            title = { Text(t("limit_title"), fontWeight = FontWeight.Bold) },
            text = { Text(tr("limit_msg", lang).format(money(limit), money(after))) },
            confirmButton = { Button(onClick = { limitWarn = null; createInvoice() }, colors = ButtonDefaults.buttonColors(containerColor = Bad)) { Text(t("create_anyway")) } },
            dismissButton = { TextButton(onClick = { limitWarn = null }) { Text(t("cancel")) } }
        )
    }

    if (created) {
        LaunchedEffect(Unit) { kotlinx.coroutines.delay(1500); created = false }
        androidx.compose.ui.window.Dialog(onDismissRequest = { created = false }) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BigTick()
                    Spacer(Modifier.height(16.dp))
                    Text(t("invoice_created"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (showQr) UpiQrDialog(upi, shop?.name ?: "", totals.finalPayable) { showQr = false }

    Scaffold(
        containerColor = Color.Transparent, contentWindowInsets = noInsets,
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            Surface(shadowElevation = 16.dp, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t("final_payable"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(money(totals.finalPayable), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (totals.discount > 0) Text("${t("discount")} ${money(totals.discount)}", style = MaterialTheme.typography.bodySmall)
                            if (totals.igst > 0) Text("${t("igst")} ${money(totals.igst)}", style = MaterialTheme.typography.bodySmall)
                            else Text("${t("cgst")} ${money(totals.cgst)} | ${t("sgst")} ${money(totals.sgst)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val paidAmt = paidText.toDoubleOrNull() ?: totals.finalPayable
                            val c0 = cust?.let { sc -> customers.find { it.id == sc.id } ?: sc }
                            val newDue = (totals.finalPayable - paidAmt).coerceAtLeast(0.0)
                            if (premium && c0 != null && c0.creditLimit > 0 && newDue > 0.009 && c0.balanceDue + newDue > c0.creditLimit)
                                limitWarn = (c0.balanceDue + newDue) to c0.creditLimit
                            else createInvoice()
                        },
                        enabled = cart.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
                    ) { Icon(Icons.Default.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text(t("save_bill")) }
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            ScreenTitle(t("new_bill"))
            Field(
                t("search_hint"), query, { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                trailing = { IconButton(onClick = { scan = true }) { Icon(Icons.Default.QrCodeScanner, t("scan"), tint = MaterialTheme.colorScheme.primary) } }
            )
            if (freq.isNotEmpty() && query.isBlank()) Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Star, null, tint = Warn, modifier = Modifier.size(18.dp))
                freq.forEach { fi -> AssistChip(onClick = { pick(fi) }, label = { Text(fi.name) }) }
            }
            if (cats.isNotEmpty()) Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = cat == null, onClick = { cat = null }, label = { Text(t("all")) })
                cats.forEach { cn -> FilterChip(selected = cat == cn, onClick = { cat = cn }, label = { Text(cn) }) }
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(matches) { i ->
                    AppCard(Modifier.fillMaxWidth(), onClick = { pick(i) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(i.name)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(i.name, fontWeight = FontWeight.Medium)
                                Text("${t("stock")} ${fmtQty(i.stock, i.unit)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(money(i.price) + (if (i.unit != "pc") " / " + unitLabel(i.unit) else ""), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (cart.isEmpty() && matches.isEmpty()) item { EmptyState(t("cart_empty")) }
                items(cart) { l ->
                    val step = if (l.unit == "pc") 1.0 else 0.25
                    AppCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(l.name, fontWeight = FontWeight.SemiBold)
                                Text(money(l.price) + (if (l.unit != "pc") "/" + unitLabel(l.unit) else "") + " \u2022 GST ${l.gstPercent}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(money(l.qty * l.price), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            FilledTonalIconButton(onClick = { vm.changeQty(l.itemId, -step) }) { Icon(Icons.Default.Remove, "-") }
                            Text(fmtQty(l.qty, l.unit), Modifier.padding(horizontal = 8.dp), fontWeight = FontWeight.Bold)
                            FilledTonalIconButton(onClick = { vm.changeQty(l.itemId, step) }) { Icon(Icons.Default.Add, "+") }
                        }
                    }
                }
                item {
                    AppCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box {
                                OutlinedButton(onClick = { menu = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Person, null); Spacer(Modifier.width(8.dp)); Text(cust?.name ?: t("walk_in"))
                                }
                                DropdownMenu(menu, { menu = false }) {
                                    DropdownMenuItem(text = { Text(t("walk_in")) }, onClick = { vm.selectedCustomer.value = null; menu = false })
                                    customers.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { vm.selectedCustomer.value = c; menu = false }) }
                                }
                            }
                            Field(t("discount_rs"), if (disc == 0.0) "" else disc.toString(), { vm.discount.value = it.toDoubleOrNull() ?: 0.0 }, true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("CASH", "UPI", "CARD").forEach { m -> FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(t(modeKey(m))) }) }
                            }
                            if (mode == "UPI") OutlinedButton(
                                onClick = {
                                    if (!premium) go("premium")
                                    else if (upi.isBlank()) scope.launch { snack.showSnackbar(tr("upi_missing", lang)) }
                                    else showQr = true
                                },
                                enabled = cart.isNotEmpty(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(if (premium) Icons.Default.QrCode else Icons.Default.Lock, null); Spacer(Modifier.width(8.dp)); Text(t("show_qr"))
                            }
                            Field(t("received_hint"), paidText, { paidText = it }, true)
                        }
                    }
                }
            }
        }
    }
}

private data class ItemDraft(val item: Item?, val barcode: String)

@Composable
fun ItemsScreen(vm: AppViewModel) {
    val list by vm.items.collectAsState(); val cats by vm.categoryList.collectAsState()
    var q by remember { mutableStateOf("") }
    var scan by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<ItemDraft?>(null) }
    var catSel by remember { mutableStateOf<String?>(null) }
    var onlyLow by remember { mutableStateOf(false) }
    var manage by remember { mutableStateOf(false) }
    val shown = list.filter {
        (catSel == null || it.category == catSel) && (!onlyLow || it.stock <= it.lowStockLevel) &&
            (q.isBlank() || it.name.contains(q, true) || it.barcode.contains(q))
    }

    if (scan) BarcodeScannerDialog(onClose = { scan = false }, onCode = { raw ->
        scan = false
        val code = raw.trim()
        draft = ItemDraft(list.find { it.barcode == code }, code)
    })
    draft?.let { d ->
        ItemDialog(d, list, cats, onDismiss = { draft = null },
            onSave = { vm.saveItem(it); if (it.category.isNotBlank()) vm.addCategory(it.category); draft = null },
            onDelete = { it?.let { x -> vm.deleteItem(x) }; draft = null })
    }
    if (manage) CategoryDialog(cats, list, onAdd = { vm.addCategory(it) }, onDelete = { vm.deleteCategory(it); if (catSel == it) catSel = null }, onDismiss = { manage = false })

    Scaffold(
        containerColor = Color.Transparent, contentWindowInsets = noInsets,
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallFloatingActionButton(onClick = { scan = true }, containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Icon(Icons.Default.QrCodeScanner, t("scan"))
                }
                ExtendedFloatingActionButton(onClick = { draft = ItemDraft(null, "") }) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(t("add_item"))
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            ScreenTitle(t("items_stock"))
            Field(
                t("search_scan"), q, { q = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                trailing = { IconButton(onClick = { scan = true }) { Icon(Icons.Default.QrCodeScanner, t("scan"), tint = MaterialTheme.colorScheme.primary) } }
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = catSel == null, onClick = { catSel = null }, label = { Text(t("all")) })
                FilterChip(selected = onlyLow, onClick = { onlyLow = !onlyLow }, label = { Text(t("low_stock")) })
                cats.forEach { cn -> FilterChip(selected = catSel == cn, onClick = { catSel = if (catSel == cn) null else cn }, label = { Text(cn) }) }
                IconButton(onClick = { manage = true }) { Icon(Icons.Default.Edit, t("manage_cat"), tint = MaterialTheme.colorScheme.primary) }
            }
            val groups = shown.groupBy { it.category }.toSortedMap(compareBy<String> { if (it.isBlank()) "~" else it.lowercase() })
            LazyColumn(contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 160.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (shown.isEmpty()) item { EmptyState(t("no_items")) }
                groups.forEach { (cname, its) ->
                    item(key = "h_$cname") {
                        Text(
                            (if (cname.isBlank()) t("no_category") else cname) + "  (${its.size})",
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                        )
                    }
                    items(its, key = { it.id }) { i ->
                        val isLow = i.stock <= i.lowStockLevel
                        AppCard(Modifier.fillMaxWidth(), onClick = { draft = ItemDraft(i, i.barcode) }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar(i.name)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(i.name, fontWeight = FontWeight.SemiBold)
                                    Text("GST ${i.gstPercent}%" + if (i.barcode.isNotBlank()) " \u2022 ${i.barcode}" else "",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(money(i.price) + (if (i.unit != "pc") " / " + unitLabel(i.unit) else ""), fontWeight = FontWeight.Bold)
                                    Pill("${t("stock")} ${fmtQty(i.stock, i.unit)}", if (isLow) Bad else Good)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDialog(cats: List<String>, all: List<Item>, onAdd: (String) -> Unit, onDelete: (String) -> Unit, onDismiss: () -> Unit) {
    var n by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text(t("manage_cat"), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Field(t("new_cat"), n, { n = it }, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onAdd(n); n = "" }, enabled = n.isNotBlank(), shape = RoundedCornerShape(14.dp)) { Text(t("add")) }
                }
                cats.forEach { cn ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(cn, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Text("${all.count { it.category == cn }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { onDelete(cn) }) { Icon(Icons.Default.Delete, null, tint = Bad) }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text(t("done")) } }
    )
}

@Composable
private fun ItemDialog(d: ItemDraft, all: List<Item>, cats: List<String>, onDismiss: () -> Unit, onSave: (Item) -> Unit, onDelete: (Item?) -> Unit) {
    val lang = LocalLang.current
    val it0 = d.item
    var n by remember(d) { mutableStateOf(it0?.name ?: "") }
    var b by remember(d) { mutableStateOf(d.barcode) }
    var h by remember(d) { mutableStateOf(it0?.hsn ?: "") }
    var p by remember(d) { mutableStateOf(it0?.price?.toString() ?: "") }
    var g by remember(d) { mutableStateOf(it0?.gstPercent?.toString() ?: "") }
    var s by remember(d) { mutableStateOf(it0?.stock?.toString() ?: "") }
    var cat by remember(d) { mutableStateOf(it0?.category ?: "") }
    var unit by remember(d) { mutableStateOf(it0?.unit ?: "pc") }
    var plus by remember(d) { mutableStateOf("") }
    var cp by remember(d) { mutableStateOf(it0?.costPrice?.takeIf { x -> x > 0 }?.let { x -> trimNum(x) } ?: "") }
    var scan by remember { mutableStateOf(false) }
    if (scan) BarcodeScannerDialog(onClose = { scan = false }, onCode = { b = it.trim(); scan = false })
    val dup = if (it0 == null && b.isNotBlank()) all.find { it.barcode == b } else null

    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text(if (it0 == null) t("new_item") else t("edit_item"), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(t("name"), n, { n = it })
                Field(t("category"), cat, { cat = it })
                if (cats.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { cn -> FilterChip(selected = cat == cn, onClick = { cat = cn }, label = { Text(cn) }) }
                }
                Text(t("unit"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = unit == "pc", onClick = { unit = "pc" }, label = { Text(t("unit_pc")) })
                    FilterChip(selected = unit == "kg", onClick = { unit = "kg" }, label = { Text(t("unit_kg")) })
                    FilterChip(selected = unit == "l", onClick = { unit = "l" }, label = { Text(t("unit_l")) })
                }
                Field(tr("price_per", lang).format(unitLabel(unit)), p, { p = it }, true)
                Field(t("cost_price"), cp, { cp = it }, true)
                Field(tr("stock_unit", lang).format(unitLabel(unit)), s, { s = it }, true)
                if (it0 != null) Field(t("add_stock"), plus, { plus = it }, true)
                Field(t("gst_pct"), g, { g = it }, true)
                Field(t("barcode"), b, { b = it }, trailing = {
                    IconButton(onClick = { scan = true }) { Icon(Icons.Default.QrCodeScanner, t("scan"), tint = MaterialTheme.colorScheme.primary) }
                })
                if (dup != null) Text(tr("exists_hint", lang).format(dup.name), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                Field(t("hsn"), h, { h = it })
                if (it0 != null) TextButton(onClick = { onDelete(it0) }) {
                    Icon(Icons.Default.Delete, null, tint = Bad); Spacer(Modifier.width(6.dp)); Text(t("delete_item"), color = Bad)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = it0 ?: Item(name = "", price = 0.0)
                    onSave(base.copy(name = n.trim(), barcode = b.trim(), hsn = h.trim(), category = cat.trim(), unit = unit,
                        price = p.toDoubleOrNull() ?: 0.0, gstPercent = g.toDoubleOrNull() ?: 0.0, costPrice = cp.toDoubleOrNull() ?: 0.0,
                        stock = (s.toDoubleOrNull() ?: 0.0) + (plus.toDoubleOrNull() ?: 0.0)))
                },
                enabled = n.isNotBlank() && p.isNotBlank()
            ) { Text(t("save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("cancel")) } }
    )
}

@Composable
fun KhataScreen(vm: AppViewModel) {
    val lang = LocalLang.current
    val smsSend = rememberSmsSender()
    val ctx = LocalContext.current
    val go = LocalNav.current
    val premium by vm.premium.collectAsState(); val shop by vm.shop.collectAsState()
    val upiNow by vm.upiId.collectAsState()
    val list by vm.customers.collectAsState(); val due by vm.totalDue.collectAsState()
    var q by remember { mutableStateOf("") }
    var add by remember { mutableStateOf(false) }
    var editCust by remember { mutableStateOf<Customer?>(null) }
    var deleteCust by remember { mutableStateOf<Customer?>(null) }
    var pay by remember { mutableStateOf<Customer?>(null) }
    var limitFor by remember { mutableStateOf<Customer?>(null) }
    val shown = if (q.isBlank()) list else list.filter { it.name.contains(q, true) || it.phone.contains(q) }
    Scaffold(
        containerColor = Color.Transparent, contentWindowInsets = noInsets,
        floatingActionButton = { ExtendedFloatingActionButton(onClick = { add = true }) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(t("add_customer")) } }
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { ScreenTitle(t("khata")) }
            item {
                AppCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text(t("total_due"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(money(due), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = if (due > 0) Bad else Good)
                    }
                }
            }
            item { Field(t("search_customer"), q, { q = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) }
            if (shown.isEmpty()) item { EmptyState(t("no_customers")) }
            items(shown) { c ->
                AppCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(c.name)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.SemiBold)
                                val sub = listOf(c.phone, c.address, c.state).filter { it.isNotBlank() }.joinToString(" \u2022 ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(money(c.balanceDue), fontWeight = FontWeight.Bold, color = if (c.balanceDue > 0) Bad else Good)
                            IconButton(onClick = { editCust = c }) {
                                Icon(Icons.Default.Edit, "Edit customer", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { deleteCust = c }) {
                                Icon(Icons.Default.Delete, "Delete customer", tint = Bad)
                            }
                        }
                        Text(
                            if (c.creditLimit > 0) tr("limit_line", lang).format(money(c.creditLimit)) else t("set_limit"),
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                            color = if (c.creditLimit > 0 && c.balanceDue > c.creditLimit) Bad else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).clickable { if (premium) limitFor = c else go("premium") }
                        )
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (c.phone.isNotBlank()) {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)
                                        .clickable { try { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + c.phone))) } catch (e: Exception) { } },
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Default.Call, t("call"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp)) }
                                WhatsAppButton {
                                    val msg = if (c.balanceDue > 0) reminderText(lang, c.name, shop?.name ?: "", shop?.phone ?: "", money(c.balanceDue), null, if (premium) upiNow else "") else friendlyText(lang, c.name, shop?.name ?: "", shop?.phone ?: "")
                                    sendWhatsApp(ctx, c.phone, msg)
                                }
                                SmsButton {
                                    val msg = if (c.balanceDue > 0) reminderSms(lang, c.name, shop?.name ?: "", shop?.phone ?: "", money(c.balanceDue), null, if (premium) upiNow else "") else friendlySms(lang, c.name, shop?.name ?: "", shop?.phone ?: "")
                                    smsSend(c.phone, msg)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { pay = c }) { Text(t("received_btn")) }
                        }
                    }
                }
            }
        }
    }
    if (add) {
        var n by remember { mutableStateOf("") }; var ph by remember { mutableStateOf("") }
        var addr by remember { mutableStateOf("") }; var st by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { add = false }, shape = RoundedCornerShape(28.dp),
            confirmButton = { Button(onClick = { vm.saveCustomer(Customer(name = n.trim(), phone = ph.trim(), address = addr.trim(), state = st.trim())); add = false }, enabled = n.isNotBlank()) { Text(t("save")) } },
            dismissButton = { TextButton(onClick = { add = false }) { Text(t("cancel")) } },
            title = { Text(t("new_customer"), fontWeight = FontWeight.Bold) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(t("name"), n, { n = it })
                Field(t("phone"), ph, { ph = it }, true)
                Field(t("address"), addr, { addr = it })
                Field(t("state"), st, { st = it })
            } })
    }
    editCust?.let { c ->
        var n by remember(c) { mutableStateOf(c.name) }
        var ph by remember(c) { mutableStateOf(c.phone) }
        var addr by remember(c) { mutableStateOf(c.address) }
        var st by remember(c) { mutableStateOf(c.state) }
        AlertDialog(
            onDismissRequest = { editCust = null }, shape = RoundedCornerShape(28.dp),
            title = { Text("Customer edit karein", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(t("name"), n, { n = it })
                    Field(t("phone"), ph, { ph = it }, true)
                    Field(t("address"), addr, { addr = it })
                    Field(t("state"), st, { st = it })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.saveCustomer(c.copy(name = n.trim(), phone = ph.trim(), address = addr.trim(), state = st.trim()))
                        editCust = null
                    },
                    enabled = n.isNotBlank()
                ) { Text(t("save")) }
            },
            dismissButton = { TextButton(onClick = { editCust = null }) { Text(t("cancel")) } }
        )
    }
    deleteCust?.let { c ->
        val hasDue = c.balanceDue > 0.009
        AlertDialog(
            onDismissRequest = { deleteCust = null }, shape = RoundedCornerShape(28.dp),
            title = { Text("Customer delete karein?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kya aap \"${c.name}\" ko delete karna chahte hain?")
                    if (hasDue) {
                        Text(
                            "Chetavni: Is customer par ${money(c.balanceDue)} udhaar baaki hai! Delete karne par iska khata record hat jayega.",
                            color = Bad, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.deleteCustomer(c); deleteCust = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Bad)
                ) { Text("Haan, delete karein") }
            },
            dismissButton = { TextButton(onClick = { deleteCust = null }) { Text(t("cancel")) } }
        )
    }
    limitFor?.let { c ->
        var lim by remember(c) { mutableStateOf(if (c.creditLimit > 0) trimNum(c.creditLimit) else "") }
        AlertDialog(onDismissRequest = { limitFor = null }, shape = RoundedCornerShape(28.dp),
            confirmButton = { Button(onClick = { vm.saveCustomer(c.copy(creditLimit = lim.toDoubleOrNull() ?: 0.0)); limitFor = null }) { Text(t("save")) } },
            dismissButton = { TextButton(onClick = { limitFor = null }) { Text(t("cancel")) } },
            title = { Text(c.name, fontWeight = FontWeight.Bold) }, text = { Field(t("limit_hint"), lim, { lim = it }, true) })
    }
    pay?.let { c ->
        var amt by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { pay = null }, shape = RoundedCornerShape(28.dp),
            confirmButton = { Button(onClick = { vm.receivePayment(c, amt.toDoubleOrNull() ?: 0.0, "CASH"); pay = null }) { Text(t("save")) } },
            dismissButton = { TextButton(onClick = { pay = null }) { Text(t("cancel")) } },
            title = { Text(tr("pay_from", lang).format(c.name), fontWeight = FontWeight.Bold) }, text = { Field(t("amount"), amt, { amt = it }, true) })
    }
}

@Composable
private fun RowScope.SummaryCard(title: String, count: Int, amount: Double, color: Color, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    AppCard(Modifier.weight(1f).border(2.dp, if (selected) color else Color.Transparent, RoundedCornerShape(20.dp)), onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = color) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$count", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(money(amount), style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun HistoryScreen(vm: AppViewModel) {
    val list by vm.bills.collectAsState()
    val f by vm.historyFilter.collectAsState()
    var q by remember { mutableStateOf("") }
    var deleteOne by remember { mutableStateOf<Bill?>(null) }
    var clearAllAsk by remember { mutableStateOf(false) }
    val pending = list.filter { it.total - it.paid > 0.009 }
    val complete = list.filter { it.total - it.paid <= 0.009 }
    val shown = (when (f) { 1 -> complete; 2 -> pending; else -> list }).filter { b ->
        q.isBlank() || "#%05d".format(b.id).contains(q.trim(), true) || b.total.toString().contains(q.trim())
    }

    deleteOne?.let { b ->
        AlertDialog(
            onDismissRequest = { deleteOne = null }, shape = RoundedCornerShape(28.dp),
            title = { Text("Bill delete karein?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Kya aap Bill #%05d (${money(b.total)}) ko delete karna chahte hain?\n\nChetavni: Isse aapka hisaab, report, stock aur customer ka khata bhi badlega (stock wapas judega aur baaki udhaar theek hoga).".format(b.id))
            },
            confirmButton = {
                Button(
                    onClick = { vm.deleteBillFromHistory(b.id); deleteOne = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Bad)
                ) { Text("Haan, delete karein") }
            },
            dismissButton = { TextButton(onClick = { deleteOne = null }) { Text(t("cancel")) } }
        )
    }

    if (clearAllAsk) {
        AlertDialog(
            onDismissRequest = { clearAllAsk = false }, shape = RoundedCornerShape(28.dp),
            title = { Text("Poori history clear karein?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Kya aap saare ${list.size} bills ko delete karna chahte hain?\n\nChetavni: Isse poora hisaab, report, stock aur customers ka khata badlega (har bill ka stock wapas judega aur baaki udhaar theek hoga).")
            },
            confirmButton = {
                Button(
                    onClick = { vm.clearAllBillHistory(); clearAllAsk = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Bad)
                ) { Text("Haan, poori history clear") }
            },
            dismissButton = { TextButton(onClick = { clearAllAsk = false }) { Text(t("cancel")) } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ScreenTitle(t("history_title")) }
            if (list.isNotEmpty()) {
                OutlinedButton(
                    onClick = { clearAllAsk = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Bad),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear all", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard(t("st_pending"), pending.size, pending.sumOf { it.total - it.paid }, Bad, f == 2, Icons.Default.Warning) { vm.historyFilter.value = if (f == 2) 0 else 2 }
            SummaryCard(t("st_paid"), complete.size, complete.sumOf { it.total }, Good, f == 1, Icons.Default.CheckCircle) { vm.historyFilter.value = if (f == 1) 0 else 1 }
        }
        Spacer(Modifier.height(10.dp))
        Field(t("search_bills"), q, { q = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = f == 0, onClick = { vm.historyFilter.value = 0 }, label = { Text(t("all")) })
            FilterChip(selected = f == 2, onClick = { vm.historyFilter.value = 2 }, label = { Text(t("st_pending")) })
            FilterChip(selected = f == 1, onClick = { vm.historyFilter.value = 1 }, label = { Text(t("st_paid")) })
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (shown.isEmpty()) item { EmptyState(t("no_bills")) }
            items(shown) { b -> BillRow(b, onDelete = { deleteOne = b }) }
        }
    }
}
