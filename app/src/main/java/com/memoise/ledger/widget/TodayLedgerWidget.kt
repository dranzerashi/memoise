package com.memoise.ledger.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.LocalSize
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.room.Room
import com.memoise.ledger.MainActivity
import com.memoise.ledger.data.database.EntryEntity
import com.memoise.ledger.data.database.MemoiseDatabase
import com.memoise.ledger.domain.model.EntryStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Color

private val Paper = Color(0xFFF5F1E7)
private val Ink = Color(0xFF282C23)
private val MutedInk = Color(0xFF66695D)
private val Olive = Color(0xFF737B4A)
private val Rule = Color(0xFFD9D3C5)

class TodayLedgerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(220.dp, 140.dp),
            DpSize(250.dp, 220.dp),
            DpSize(340.dp, 340.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val entries = withContext(Dispatchers.IO) {
            val database = Room.databaseBuilder(
                context,
                MemoiseDatabase::class.java,
                "memoise-ledger.db",
            ).addMigrations(*MemoiseDatabase.ALL_MIGRATIONS).build()
            try {
                database.entryDao().entriesOnDay(today.toEpochDay())
            } finally {
                database.close()
            }
        }
        val dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))

        provideContent {
            val availableHeight = LocalSize.current.height
            val visibleEntryCount = when {
                availableHeight < 180.dp -> 2
                availableHeight < 280.dp -> 4
                else -> 7
            }
            val openTodayIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Paper))
                    .cornerRadius(20.dp)
                    .padding(14.dp),
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity(openTodayIntent)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "TODAY",
                            style = TextStyle(
                                color = ColorProvider(Olive),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = dateLabel,
                            style = TextStyle(
                                color = ColorProvider(Ink),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                    Text(
                        text = "${entries.size}",
                        style = TextStyle(
                            color = ColorProvider(MutedInk),
                            fontSize = 13.sp,
                        ),
                    )
                }

                Spacer(GlanceModifier.height(8.dp))
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ColorProvider(Rule)),
                ) {}
                Spacer(GlanceModifier.height(6.dp))

                if (entries.isEmpty()) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .clickable(
                                actionStartActivity(
                                    Intent(context, MainActivity::class.java).apply {
                                        action = MainActivity.ACTION_QUICK_CAPTURE
                                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                    },
                                ),
                            )
                            .semantics { contentDescription = "No entries today. Tap to add an entry." },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Nothing on today",
                            style = TextStyle(color = ColorProvider(MutedInk), fontSize = 14.sp),
                        )
                        Text(
                            text = "+ Add entry",
                            style = TextStyle(color = ColorProvider(Olive), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        )
                    }
                } else {
                    Column(modifier = GlanceModifier.fillMaxSize()) {
                        entries.take(visibleEntryCount).forEachIndexed { index, entry ->
                            TodayEntryRow(context, entry)
                            if (index < minOf(entries.size, visibleEntryCount) - 1) {
                                Spacer(GlanceModifier.height(4.dp))
                            }
                        }
                        if (entries.size > visibleEntryCount) {
                            Spacer(GlanceModifier.height(3.dp))
                            Text(
                                text = "+ ${entries.size - visibleEntryCount} more",
                                style = TextStyle(color = ColorProvider(MutedInk), fontSize = 11.sp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayEntryRow(context: Context, entry: EntryEntity) {
    val openEntryIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_OPEN_ENTRY
        putExtra(MainActivity.EXTRA_ENTRY_ID, entry.id)
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val detail = when {
        entry.status == EntryStatus.COMPLETED -> "Done"
        entry.status == EntryStatus.CANCELLED -> "Cancelled"
        entry.status == EntryStatus.IN_PROGRESS -> "In progress"
        entry.scheduledTime != null -> entry.scheduledTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
        else -> null
    }

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity(openEntryIntent))
            .semantics { contentDescription = listOfNotNull(entry.title, detail).joinToString(", ") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .width(6.dp)
                .height(6.dp)
                .background(ColorProvider(Olive))
                .cornerRadius(3.dp),
        ) {}
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = entry.title,
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
            style = TextStyle(color = ColorProvider(Ink), fontSize = 13.sp),
        )
        if (detail != null) {
            Spacer(GlanceModifier.width(8.dp))
            Text(
                text = detail,
                maxLines = 1,
                style = TextStyle(color = ColorProvider(MutedInk), fontSize = 11.sp),
            )
        }
    }
}

class TodayLedgerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayLedgerWidget()
}
