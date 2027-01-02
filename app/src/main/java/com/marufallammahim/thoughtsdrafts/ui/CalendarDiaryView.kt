package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.TransactionEntity
import com.marufallammahim.thoughtsdrafts.data.TransactionMath
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.components.MotionSpecs
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import com.marufallammahim.thoughtsdrafts.ui.components.SkeletonRows
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle


internal fun calendarDayCellKey(month: YearMonth, index: Int, date: LocalDate?): String =
    date?.toString() ?: "blank-$month-$index"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDiaryView(
    notes: List<NoteEntity>,
    transactions: List<TransactionEntity>,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    currencySymbol: String,
    onOpenNote: (NoteEntity) -> Unit,
    onDismiss: () -> Unit,
    loading: Boolean = false
) {
    val colors = LocalThoughtsDraftsColors.current
    val locale = LocalLocale.current.platformLocale
    var selectedDate by remember(month) { mutableStateOf(month.atDay(1)) }
    var monthDirection by remember { mutableStateOf(1) }
    LaunchedEffect(month) {
        delay(180)
        AppDiagnostics.recordAnim("CalendarDiary", "month_slide", 180L)
    }
    val zone = remember { ZoneId.systemDefault() }
    fun dateOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val noteDates = remember(notes, zone) { notes.map { dateOf(it.updatedAt) }.toSet() }
    val transactionDates = remember(transactions, zone) { transactions.map { dateOf(it.occurredAt) }.toSet() }
    val offset = month.atDay(1).dayOfWeek.value - 1
    val days = (List(offset) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) })

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "diary-header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Diary", Modifier.weight(1f), color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { monthDirection = -1; onMonthChange(month.minusMonths(1)); selectedDate = month.minusMonths(1).atDay(1) }) { Text("‹", color = colors.ink, fontSize = 22.sp) }
                    AnimatedContent(
                        targetState = month,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            (slideInHorizontally(tween(180)) { monthDirection * it / 3 } + fadeIn(tween(160))) togetherWith
                                (slideOutHorizontally(tween(180)) { -monthDirection * it / 3 } + fadeOut(tween(120)))
                        },
                        label = "diary-month-slide"
                    ) { displayedMonth ->
                        Text(displayedMonth.month.getDisplayName(TextStyle.FULL, locale) + " " + displayedMonth.year, color = colors.ink, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { monthDirection = 1; onMonthChange(month.plusMonths(1)); selectedDate = month.plusMonths(1).atDay(1) }) { Text("›", color = colors.ink, fontSize = 22.sp) }
                }
            }
            item(key = "diary-weekdays") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                        Text(it, Modifier.weight(1f), color = colors.mutedInk, textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 11.sp)
                    }
                }
            }
            item(key = "diary-calendar") {
                Column(Modifier.fillMaxWidth()) {
                    days.chunked(7).forEachIndexed { weekIndex, week ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            week.forEachIndexed { dayIndex, date ->
                                if (date == null) {
                                    Spacer(Modifier.size(42.dp))
                                } else {
                                    val hasContent = date in noteDates || date in transactionDates
                                    val selected = date == selectedDate
                                    val bg by animateColorAsState(if (selected) colors.mustard else Color.Transparent, tween(140), label = "diary-day")
                                    val dayScale by animateFloatAsState(if (selected) 1.10f else 1f, tween(160), label = "diary-selected-day-scale")
                                    Column(
                                        Modifier.size(42.dp).graphicsLayer { scaleX = dayScale; scaleY = dayScale }
                                            .padding(2.dp).background(bg, CircleShape).clickable { selectedDate = date },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(date.dayOfMonth.toString(), color = if (selected) Color(0xFF1F1F1C) else colors.ink, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                        Box(Modifier.size(4.dp).background(if (hasContent) colors.coral else Color.Transparent, CircleShape))
                                    }
                                }
                            }
                            repeat((7 - week.size).coerceAtLeast(0)) { Spacer(Modifier.size(42.dp)) }
                        }
                    }
                }
            }
            item(key = "diary-day-entries") {
                if (loading) {
                    SkeletonRows(count = 3, modifier = Modifier.fillMaxWidth())
                } else {
                    val dayNotes = notes.filter { dateOf(it.updatedAt) == selectedDate }.sortedByDescending { it.updatedAt }
                    val dayTransactions = transactions.filter { dateOf(it.occurredAt) == selectedDate }.sortedByDescending { it.occurredAt }
                    Column(Modifier.fillMaxWidth().animateContentSize(MotionSpecs.ContentSpring)) {
                        Text(selectedDate.toString(), color = colors.ink, fontWeight = FontWeight.SemiBold)
                        AnimatedVisibility(
                            visible = dayNotes.isNotEmpty() || dayTransactions.isNotEmpty(),
                            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                            exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                        ) {
                            Column {
                                dayNotes.forEach { note ->
                                    TextButton(onClick = { onOpenNote(note); onDismiss() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                        Column(Modifier.fillMaxWidth()) {
                                            Text(NotePresentation.homeCardTitle(note.title, note.body), color = colors.ink, fontWeight = FontWeight.SemiBold)
                                            Text(NotePresentation.homePreview(note.body).take(80), color = colors.mutedInk, fontSize = 11.sp)
                                        }
                                    }
                                }
                                dayTransactions.forEach { transaction ->
                                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(transaction.title, Modifier.weight(1f), color = colors.ink)
                                        Text(currencySymbol + TransactionMath.formatMinor(transaction.amountMinor), color = colors.mutedInk, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        if (dayNotes.isEmpty() && dayTransactions.isEmpty()) {
                            Text("Nothing recorded on this day.", color = colors.mutedInk, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item(key = "diary-bottom-space") { Spacer(Modifier.height(16.dp)) }
        }
    }
}
