package com.marufallammahim.thoughtsdrafts.ui

import com.marufallammahim.thoughtsdrafts.data.TransactionMath
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marufallammahim.thoughtsdrafts.data.TransactionEntity
import com.marufallammahim.thoughtsdrafts.ui.components.maskingTape
import com.marufallammahim.thoughtsdrafts.ui.components.MotionSpecs
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import com.marufallammahim.thoughtsdrafts.ui.components.SkeletonBlock
import com.marufallammahim.thoughtsdrafts.ui.components.SkeletonRows
import com.marufallammahim.thoughtsdrafts.ui.components.calmSelectionPop
import com.marufallammahim.thoughtsdrafts.ui.components.subtleShake
import com.marufallammahim.thoughtsdrafts.ui.components.paperPress
import com.marufallammahim.thoughtsdrafts.ui.components.softExtruded
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import java.math.BigDecimal
import java.text.DateFormat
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
    onQuickAddConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    val colors = LocalThoughtsDraftsColors.current
    var filter by rememberSaveable { mutableStateOf("All") }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TransactionEntity?>(null) }
    var monthDirection by remember { mutableIntStateOf(1) }
    var filterAnimationInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(filter) {
        if (!filterAnimationInitialized) { filterAnimationInitialized = true; return@LaunchedEffect }
        delay(MotionSpecs.ChipMillis.toLong())
        AppDiagnostics.recordAnim("Transactions", "filter_pill", MotionSpecs.ChipMillis.toLong())
    }
    LaunchedEffect(quickAddSignal) {
        if (quickAddSignal > 0) {
            editing = null
            sheetOpen = true
            onQuickAddConsumed()
        }
    }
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
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { AppDiagnostics.recordTap("Transactions", "month_prev"); monthDirection = -1; onMonthChange(month.minusMonths(1)) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month", tint = colors.ink)
            }
            AnimatedContent(targetState = monthLabel, modifier = Modifier.weight(1f), contentAlignment = Alignment.Center, transitionSpec = { (slideInHorizontally(tween(180)) { monthDirection * it / 2 } + fadeIn(tween(140))) togetherWith (slideOutHorizontally(tween(180)) { -monthDirection * it / 2 } + fadeOut(tween(120))) }, label = "tx-month-slide") { label ->
                Text(label, modifier = Modifier.fillMaxWidth(), color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { AppDiagnostics.recordTap("Transactions", "month_next"); monthDirection = 1; onMonthChange(month.plusMonths(1)) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month", tint = colors.ink)
            }
        }
        if (isLoading) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { SkeletonBlock(Modifier.weight(1f).fillMaxHeight().height(68.dp)) }
            }
        } else {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryCard("Balance", currencySymbol, incomeMinor - expenseMinor, colors.mustard, Modifier.weight(1f))
                SummaryCard("Income", currencySymbol, incomeMinor, colors.teal, Modifier.weight(1f), "+")
                SummaryCard("Expense", currencySymbol, expenseMinor, colors.coral, Modifier.weight(1f), "−")
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf("All", "Income", "Expense") + TransactionEntity.CATEGORIES.toList()).forEach { value ->
                val selected = filter == value
                val chipBg by animateColorAsState(if (selected) { if (colors.isAmoled) colors.mustard.copy(alpha = .18f) else colors.mustard } else colors.surface, tween(MotionSpecs.ChipMillis), label = "tx-filter-bg")
                val chipBorder by animateColorAsState(if (selected && colors.isAmoled) colors.mustard else colors.border, tween(MotionSpecs.ChipMillis), label = "tx-filter-border")
                Box(
                    Modifier.heightIn(min = 36.dp).defaultMinSize(minWidth = 64.dp)
                        .background(chipBg, RoundedCornerShape(50))
                        .border(if (selected && colors.isAmoled) 2.dp else 1.dp, chipBorder, RoundedCornerShape(50))
                        .calmSelectionPop(selected).paperPress(onClick = { if (filter != value) AppDiagnostics.recordTap("Transactions", "filter_change"); filter = value })
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) { Text(value, color = colors.ink, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) }
            }
        }
        if (isLoading) {
            SkeletonRows(count = 4, modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp))
        } else if (filtered.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = colors.mutedInk, modifier = Modifier.size(34.dp))
                Text("No transactions this month", color = colors.ink, fontWeight = FontWeight.SemiBold)
                Text("Tap + to add income or an expense.", color = colors.mutedInk)
            }
        } else {
            val groups = remember(filtered) {
                filtered.groupBy { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it.occurredAt)) }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(top = 2.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                groups.forEach { (date, entries) ->
                    item(key = "date-$date") {
                        Text(date, Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 2.dp), color = colors.mutedInk, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    items(entries, key = { it.id }, contentType = { "transaction-row" }) { transaction ->
                        TransactionRow(transaction, currencySymbol, Modifier.animateItem(fadeInSpec = tween(160), fadeOutSpec = tween(150)), onDelete = { onDelete(transaction.id) }) { AppDiagnostics.recordTap("Transactions", "open_edit"); editing = transaction; sheetOpen = true }
                    }
                }
            }
        }
    }
    if (sheetOpen) {
        ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { sheetOpen = false; editing = null }, containerColor = colors.surface) {
            TransactionQuickAddSheet(
                existing = editing,
                currencySymbol = currencySymbol,
                onSave = { onSave(it); sheetOpen = false; editing = null },
                onDelete = { id -> AppDiagnostics.recordTap("Transactions", "delete_transaction"); onDelete(id); sheetOpen = false; editing = null }
            )
        }
    }
}

@Composable
private fun SummaryCard(title: String, currency: String, amountMinor: Long, fill: androidx.compose.ui.graphics.Color, modifier: Modifier, prefix: String = "") {
    val colors = LocalThoughtsDraftsColors.current
    val accent = if (title == "Balance") { if (amountMinor < 0L) colors.coral else colors.teal } else fill
    val accentBg by animateColorAsState(if (title == "Balance" && colors.isAmoled) accent.copy(alpha = .16f) else if (title == "Balance") accent.copy(alpha = .22f) else if (colors.isAmoled) colors.surface else fill, tween(240), label = "summary-accent-bg")
    val accentBorder by animateColorAsState(accent, tween(240), label = "summary-accent-border")
    Column(
        modifier.fillMaxHeight().heightIn(min = 72.dp).softExtruded(cornerRadius = 6.dp)
            .background(accentBg, RoundedCornerShape(6.dp))
            .then(if (colors.isAmoled || title == "Balance") Modifier.border(1.dp, accentBorder, RoundedCornerShape(6.dp)) else Modifier.maskingTape(widthFraction = .16f, angleDegrees = -6f))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = if (colors.isAmoled) colors.mutedInk else colors.ink, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        AnimatedContent(targetState = prefix + currency + TransactionMath.formatMinor(amountMinor), transitionSpec = { (androidx.compose.animation.slideInVertically(tween(MotionSpecs.CounterMillis)) { it / 2 } + fadeIn(tween(140))) togetherWith (androidx.compose.animation.slideOutVertically(tween(MotionSpecs.CounterMillis)) { -it / 2 } + fadeOut(tween(120))) }, label = "summary-counter") { value -> Text(value, color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionRow(transaction: TransactionEntity, currencySymbol: String, modifier: Modifier = Modifier, onDelete: () -> Unit, onClick: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val isIncome = transaction.type == TransactionEntity.TYPE_INCOME
    val icon = when (transaction.category) {
        "Food" -> Icons.Filled.Fastfood
        "Travel" -> Icons.Filled.DirectionsBus
        "Groceries" -> Icons.Filled.ShoppingCart
        "Bills" -> Icons.Outlined.Description
        "Salary" -> Icons.Filled.AccountBalanceWallet
        else -> Icons.Filled.Category
    }
    val time = remember(transaction.occurredAt) { SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(transaction.occurredAt)) }
    val dismissState = rememberSwipeToDismissBoxState(positionalThreshold = { distance -> distance * .72f })
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Row(Modifier.fillMaxSize().background(colors.coral, RoundedCornerShape(8.dp)).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete transaction", tint = Color.White)
            }
        },
        onDismiss = { direction -> if (direction == SwipeToDismissBoxValue.EndToStart) onDelete() }
    ) {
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
        Column(Modifier.weight(1f).widthIn(min = 0.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(transaction.title, color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(time, transaction.noteText).filter { it.isNotBlank() }.joinToString(" · "), color = colors.mutedInk, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text((if (isIncome) "+" else "−") + currencySymbol + TransactionMath.formatMinor(transaction.amountMinor), color = colors.ink, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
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
    var amountShakeTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(existing?.id) {
        if (existing == null) {
            kotlinx.coroutines.delay(180)
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val typeAccent by animateColorAsState(if (type == TransactionEntity.TYPE_INCOME) colors.teal else colors.coral, tween(200), label = "tx-type-accent")
    Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (existing == null) "Quick Add" else "Edit Transaction", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(44.dp).background(colors.paper, RoundedCornerShape(10.dp)).padding(3.dp)) {
            val slotWidth = maxWidth / 2f
            val thumbOffset by animateDpAsState(if (type == TransactionEntity.TYPE_INCOME) slotWidth else 0.dp, MotionSpecs.SlideSpring, label = "tx-type-thumb")
            Box(Modifier.offset(x = thumbOffset).width(slotWidth).fillMaxHeight().background(typeAccent, RoundedCornerShape(8.dp)))
            Row(Modifier.fillMaxSize()) {
                listOf(TransactionEntity.TYPE_EXPENSE to "− Expense", TransactionEntity.TYPE_INCOME to "+ Income").forEach { pair ->
                    Box(Modifier.weight(1f).fillMaxHeight().paperPress(onClick = { type = pair.first }), contentAlignment = Alignment.Center) {
                        Text(pair.second, color = if (type == pair.first) Color.White else colors.ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(colors.paper, RoundedCornerShape(10.dp)).padding(12.dp).subtleShake(amountShakeTrigger), verticalAlignment = Alignment.CenterVertically) {
            Text(currencySymbol, color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = amountText,
                onValueChange = { candidate ->
                    if (TransactionMath.isValidAmountInput(candidate)) {
                        amountText = candidate
                        amountInputError = false
                    } else { amountInputError = true; amountShakeTrigger++ }
                },
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = colors.ink, fontWeight = FontWeight.Bold),
                decorationBox = { inner -> Box { if (amountText.isEmpty()) Text("0.00", color = colors.mutedInk, fontSize = 28.sp); inner() } }
            )
        }
        AnimatedVisibility(visible = amountInputError, enter = expandVertically(tween(140)) + fadeIn(tween(120)), exit = shrinkVertically(tween(110)) + fadeOut(tween(100))) { Text("Use up to 10 digits and at most 2 decimal places. Amount must fit the supported limit.", color = colors.coral, style = MaterialTheme.typography.bodySmall) }
        Text("Category", color = colors.ink, fontWeight = FontWeight.SemiBold)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TransactionEntity.CATEGORIES.toList().chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    val selected = category == item
                    val categoryIcon = when (item) {
                        "Food" -> Icons.Filled.Fastfood
                        "Travel" -> Icons.Filled.DirectionsBus
                        "Groceries" -> Icons.Filled.ShoppingCart
                        "Bills" -> Icons.Outlined.Description
                        "Salary" -> Icons.Filled.AccountBalanceWallet
                        else -> Icons.Filled.Category
                    }
                    val categoryBg by animateColorAsState(if (selected) { if (colors.isAmoled) colors.mustard.copy(alpha = .18f) else colors.mustard } else colors.surface, tween(150), label = "category-bg")
                    val categoryBorder by animateColorAsState(if (selected && colors.isAmoled) colors.mustard else colors.border, tween(150), label = "category-border")
                    val categoryScale by animateFloatAsState(if (selected) 1.15f else 1f, MotionSpecs.TactileSpring, label = "category-icon-pop")
                    Column(
                        Modifier.weight(1f).heightIn(min = 56.dp)
                            .background(categoryBg, RoundedCornerShape(8.dp))
                            .border(if (selected && colors.isAmoled) 2.dp else 1.dp, categoryBorder, RoundedCornerShape(8.dp))
                            .paperPress(onClick = { category = item }).padding(horizontal = 4.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(categoryIcon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(19.dp).graphicsLayer { scaleX = categoryScale; scaleY = categoryScale })
                        Text(item, color = colors.ink, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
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
        }
        val amountMinor = TransactionMath.parseAmountMinor(amountText) ?: 0L
        Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), 
            colors = ButtonDefaults.buttonColors(containerColor = typeAccent),
            onClick = {
                val parsedAmount = TransactionMath.parseAmountMinor(amountText)
                if (parsedAmount == null) {
                    amountInputError = true
                    amountShakeTrigger++
                    return@Button
                }
                val now = System.currentTimeMillis()
                onSave(
                    TransactionEntity(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        title = title.trim().ifBlank { category },
                        amountMinor = parsedAmount,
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
                Spacer(Modifier.width(6.dp))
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


