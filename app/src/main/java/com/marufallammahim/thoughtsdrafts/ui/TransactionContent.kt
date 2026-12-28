package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marufallammahim.thoughtsdrafts.data.TransactionEntity
import com.marufallammahim.thoughtsdrafts.data.TransactionMath
import com.marufallammahim.thoughtsdrafts.ui.components.maskingTape
import com.marufallammahim.thoughtsdrafts.ui.components.paperPress
import com.marufallammahim.thoughtsdrafts.ui.components.softExtruded
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import java.math.BigDecimal
import java.text.DateFormat
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionContent(
    transactions: List<TransactionEntity>,
    month: YearMonth,
    incomeMinor: Long,
    expenseMinor: Long,
    currencySymbol: String,
    onMonthChange: (YearMonth) -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (String) -> Unit,
    quickAddSignal: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = LocalThoughtsDraftsColors.current
    var filter by rememberSaveable { mutableStateOf("All") }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TransactionEntity?>(null) }
    LaunchedEffect(quickAddSignal) { if (quickAddSignal > 0) { editing = null; sheetOpen = true } }
    val monthLabel = month.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.forLanguageTag(androidx.compose.ui.text.intl.Locale.current.toLanguageTag())))
    val filtered = remember(transactions, filter) {
        when (filter) {
            "Income" -> transactions.filter { it.type == TransactionEntity.TYPE_INCOME }
            "Expense" -> transactions.filter { it.type == TransactionEntity.TYPE_EXPENSE }
            "All" -> transactions
            else -> transactions.filter { it.category == filter }
        }
    }
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonthChange(month.minusMonths(1)) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month", tint = colors.ink)
            }
            Text(monthLabel, Modifier.weight(1f), color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            IconButton(onClick = { onMonthChange(month.plusMonths(1)) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month", tint = colors.ink)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryCard("Balance", currencySymbol, incomeMinor - expenseMinor, colors.mustard, Modifier.weight(1f))
            SummaryCard("Income", currencySymbol, incomeMinor, colors.teal, Modifier.weight(1f), "+")
            SummaryCard("Expense", currencySymbol, expenseMinor, colors.coral, Modifier.weight(1f), "−")
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            (listOf("All", "Income", "Expense") + TransactionEntity.CATEGORIES.toList()).forEach { value ->
                val selected = filter == value
                Box(
                    Modifier.height(36.dp)
                        .background(if (selected) { if (colors.isAmoled) colors.mustard.copy(alpha = .18f) else colors.mustard } else colors.surface, RoundedCornerShape(50))
                        .border(if (selected && colors.isAmoled) 2.dp else 1.dp, if (selected && colors.isAmoled) colors.mustard else colors.border, RoundedCornerShape(50))
                        .paperPress(onClick = { filter = value })
                        .padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center
                ) { Text(value, color = colors.ink, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) }
            }
        }
        if (filtered.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = colors.mutedInk, modifier = Modifier.size(34.dp))
                Text("No transactions this month", color = colors.ink, fontWeight = FontWeight.SemiBold)
                Text("Tap + to add income or an expense.", color = colors.mutedInk)
            }
        } else {
            val groups = remember(filtered) {
                filtered.groupBy { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it.occurredAt)) }
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                groups.forEach { (date, entries) ->
                    item(key = "date-$date") {
                        Text(date, Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 2.dp), color = colors.mutedInk, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    items(entries, key = { it.id }) { transaction ->
                        TransactionRow(transaction, currencySymbol) { editing = transaction; sheetOpen = true }
                    }
                }
            }
        }
    }
    if (sheetOpen) {
        ModalBottomSheet(onDismissRequest = { sheetOpen = false; editing = null }, containerColor = colors.surface) {
            TransactionQuickAddSheet(
                existing = editing,
                currencySymbol = currencySymbol,
                onSave = { onSave(it); sheetOpen = false; editing = null },
                onDelete = { id -> onDelete(id); sheetOpen = false; editing = null }
            )
        }
    }
}

@Composable
private fun SummaryCard(title: String, currency: String, amountMinor: Long, fill: androidx.compose.ui.graphics.Color, modifier: Modifier, prefix: String = "") {
    val colors = LocalThoughtsDraftsColors.current
    Column(
        modifier.heightIn(min = 72.dp).softExtruded(cornerRadius = 6.dp)
            .background(if (colors.isAmoled) colors.surface else fill, RoundedCornerShape(6.dp))
            .then(if (colors.isAmoled) Modifier.border(1.dp, fill, RoundedCornerShape(6.dp)) else Modifier.maskingTape(widthFraction = .16f, angleDegrees = -6f))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, color = if (colors.isAmoled) colors.mutedInk else colors.ink, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        Text(prefix + currency + formatMinor(amountMinor), color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2)
    }
}

@Composable
private fun TransactionRow(transaction: TransactionEntity, currencySymbol: String, onClick: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val isIncome = transaction.type == TransactionEntity.TYPE_INCOME
    val icon = when (transaction.category) {
        "Food" -> Icons.Filled.Fastfood
        "Travel" -> Icons.Filled.DirectionsBus
        "Groceries" -> Icons.Filled.ShoppingCart
        "Bills" -> Icons.Filled.ReceiptLong
        "Salary" -> Icons.Filled.AccountBalanceWallet
        else -> Icons.Filled.Category
    }
    val time = remember(transaction.occurredAt) { SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(transaction.occurredAt)) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp)
            .background(colors.surface, RoundedCornerShape(8.dp))
            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
            .paperPress(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(Modifier.size(40.dp).background(colors.paper, RoundedCornerShape(9.dp)).border(1.dp, colors.border, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = transaction.category, tint = colors.ink, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(transaction.title, color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            Text(listOf(time, transaction.noteText).filter { it.isNotBlank() }.joinToString(" · "), color = colors.mutedInk, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        Text((if (isIncome) "+" else "−") + currencySymbol + formatMinor(transaction.amountMinor), color = colors.ink, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionQuickAddSheet(
    existing: TransactionEntity?,
    currencySymbol: String,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = LocalThoughtsDraftsColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var type by remember(existing?.id) { mutableStateOf(existing?.type ?: TransactionEntity.TYPE_EXPENSE) }
    var amountText by remember(existing?.id) { mutableStateOf(existing?.amountMinor?.let { BigDecimal.valueOf(it, 2).stripTrailingZeros().toPlainString() }.orEmpty()) }
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var note by remember(existing?.id) { mutableStateOf(existing?.noteText.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Food") }
    var occurredAt by remember(existing?.id) { mutableStateOf(existing?.occurredAt ?: System.currentTimeMillis()) }
    var datePickerOpen by remember { mutableStateOf(false) }
    var amountInputError by remember { mutableStateOf(false) }
    LaunchedEffect(existing?.id) {
        if (existing == null) {
            kotlinx.coroutines.delay(180)
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (existing == null) "Quick Add" else "Edit Transaction", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(TransactionEntity.TYPE_EXPENSE to "− Expense", TransactionEntity.TYPE_INCOME to "+ Income").forEachIndexed { index, pair ->
                SegmentedButton(
                    selected = type == pair.first,
                    onClick = { type = pair.first },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                ) { Text(pair.second) }
            }
        }
        Row(Modifier.fillMaxWidth().background(colors.paper, RoundedCornerShape(10.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(currencySymbol, color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = amountText,
                onValueChange = { candidate ->
                    if (TransactionMath.isValidAmountInput(candidate)) {
                        amountText = candidate
                        amountInputError = false
                    } else amountInputError = true
                },
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = colors.ink, fontWeight = FontWeight.Bold),
                decorationBox = { inner -> Box { if (amountText.isEmpty()) Text("0.00", color = colors.mutedInk, fontSize = 28.sp); inner() } }
            )
        }
        if (amountInputError) Text("Use digits and one decimal point, with up to 2 decimal places.", color = colors.coral, style = MaterialTheme.typography.bodySmall)
        Text("Category", color = colors.ink, fontWeight = FontWeight.SemiBold)
        TransactionEntity.CATEGORIES.toList().chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { item ->
                    val selected = category == item
                    val categoryIcon = when (item) {
                        "Food" -> Icons.Filled.Fastfood
                        "Travel" -> Icons.Filled.DirectionsBus
                        "Groceries" -> Icons.Filled.ShoppingCart
                        "Bills" -> Icons.Filled.ReceiptLong
                        "Salary" -> Icons.Filled.AccountBalanceWallet
                        else -> Icons.Filled.Category
                    }
                    Column(
                        Modifier.weight(1f).heightIn(min = 56.dp)
                            .background(if (selected) { if (colors.isAmoled) colors.mustard.copy(alpha = .18f) else colors.mustard } else colors.surface, RoundedCornerShape(8.dp))
                            .border(if (selected && colors.isAmoled) 2.dp else 1.dp, if (selected && colors.isAmoled) colors.mustard else colors.border, RoundedCornerShape(8.dp))
                            .paperPress(onClick = { category = item }).padding(horizontal = 4.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(categoryIcon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(19.dp))
                        Text(item, color = colors.ink, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, style = MaterialTheme.typography.labelSmall)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        BasicTextField(
            value = title, onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth().background(colors.paper, RoundedCornerShape(8.dp)).padding(12.dp),
            singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
            decorationBox = { inner -> Box { if (title.isEmpty()) Text("Note / title (optional)", color = colors.mutedInk); inner() } }
        )
        BasicTextField(
            value = note, onValueChange = { note = it },
            modifier = Modifier.fillMaxWidth().background(colors.paper, RoundedCornerShape(8.dp)).padding(12.dp),
            singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
            decorationBox = { inner -> Box { if (note.isEmpty()) Text("Details (optional)", color = colors.mutedInk); inner() } }
        )
        OutlinedButton(onClick = { datePickerOpen = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(DateFormat.getDateInstance().format(Date(occurredAt)), color = colors.ink)
        }
        val amountMinor = TransactionMath.parseAmountMinor(amountText) ?: 0L
        Button(
            onClick = {
                val now = System.currentTimeMillis()
                onSave(
                    TransactionEntity(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        title = title.trim().ifBlank { category },
                        amountMinor = amountMinor,
                        type = type,
                        category = category,
                        noteText = note.trim(),
                        occurredAt = occurredAt,
                        createdAt = existing?.createdAt ?: now,
                        updatedAt = now
                    )
                )
            },
            enabled = amountMinor > 0L && !amountInputError,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) { Text(if (existing == null) "Save Transaction" else "Save Changes") }
        if (existing != null) {
            TextButton(onClick = { onDelete(existing.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = colors.coral)
                Text("Delete transaction", color = colors.coral)
            }
        }
    }
    if (datePickerOpen) {
        val state = rememberDatePickerState(initialSelectedDateMillis = occurredAt)
        DatePickerDialog(
            onDismissRequest = { datePickerOpen = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { occurredAt = it }; datePickerOpen = false }) { Text("Set date") } },
            dismissButton = { TextButton(onClick = { datePickerOpen = false }) { Text("Cancel") } }
        ) { DatePicker(state) }
    }
}

private fun formatMinor(amountMinor: Long): String =
    DecimalFormat("#,##0.##").format(BigDecimal.valueOf(amountMinor, 2))
