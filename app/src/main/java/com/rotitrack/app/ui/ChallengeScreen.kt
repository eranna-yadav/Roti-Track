package com.rotitrack.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rotitrack.app.domain.Challenge30
import com.rotitrack.app.domain.Days
import com.rotitrack.app.i18n.I18n
import com.rotitrack.app.i18n.t
import com.rotitrack.app.store.AppStore
import java.time.format.DateTimeFormatter

/** Home and Profile: join the challenge, or see how far you've come. */
@Composable
fun ChallengeCard(store: AppStore, onOpen: () -> Unit) {
    val start = store.state.challenge.startDay
    if (start == null) {
        AppCard(color = Palette.saffronSoft, onClick = onOpen) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🔥", fontSize = 30.sp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(t("30-Day Challenge"), style = Type.title)
                    Text(t("Eat well, drink your water and move every day for 30 days."), style = Type.small)
                }
            }
            PillButton(
                t("Start the challenge"), { store.startChallenge(); onOpen() },
                Modifier.fillMaxWidth().padding(top = 12.dp), color = Palette.saffron, height = 44.dp,
            )
        }
        return
    }
    val done = store.challengeDays().size
    val tasks = store.challengeTasks()
    AppCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChallengeRing(done, 60.dp)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(if (done >= Challenge30.DAYS) t("🏆 Challenge complete!") else t("30-Day Challenge"), style = Type.title)
                Text(
                    if (done >= Challenge30.DAYS) t("All 30 days done. Amazing!")
                    else t("{0} of 30 days · {1} days to go", done, Challenge30.DAYS - done),
                    style = Type.small,
                )
                ChallengeBar(done, Modifier.padding(top = 8.dp))
            }
        }
        if (done < Challenge30.DAYS) {
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskChip("🍛", t("Meals"), tasks.meals, Modifier.weight(1f))
                TaskChip("💧", t("Water"), tasks.water, Modifier.weight(1f))
                TaskChip("🚶", t("Move"), tasks.move, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ChallengeScreen(store: AppStore, onBack: () -> Unit) {
    val c = store.state.challenge
    var leaving by remember { mutableStateOf(false) }
    val date = DateTimeFormatter.ofPattern("d MMM", I18n.locale)

    SubScreen(t("30-Day Challenge"), onBack) {
        if (c.startDay == null) {
            AppCard(color = Palette.saffronSoft) {
                Text("🔥", fontSize = 40.sp)
                Text(t("Build habits that last"), style = Type.h2, modifier = Modifier.padding(top = 6.dp))
                Text(
                    t("Complete 3 small tasks a day. After 30 days they become habits, and your weight follows."),
                    style = Type.body.copy(color = Palette.inkSoft), modifier = Modifier.padding(top = 6.dp),
                )
                PillButton(t("Start the challenge"), { store.startChallenge() }, Modifier.fillMaxWidth().padding(top = 14.dp), color = Palette.saffron)
            }
            Rules()
            if (c.completed > 0) Text(t("Challenges completed: {0} 🏅", c.completed), style = Type.title, modifier = Modifier.padding(top = 16.dp))
            return@SubScreen
        }

        val days = store.challengeDays()
        val done = days.size
        val tasks = store.challengeTasks()
        val finished = done >= Challenge30.DAYS
        val todayDone = days.lastOrNull() == today

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChallengeRing(done, 84.dp)
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(if (finished) t("🏆 Challenge complete!") else t("Day {0} of 30", (done + if (todayDone) 0 else 1).coerceAtMost(30)), style = Type.h2)
                    Text(
                        if (finished) t("All 30 days done. Amazing!") else t("{0} of 30 days · {1} days to go", done, Challenge30.DAYS - done),
                        style = Type.small,
                    )
                    Text(t("Started {0}", Days.parse(c.startDay).format(date)), style = Type.small)
                }
            }
            ChallengeBar(done, Modifier.padding(top = 14.dp))
        }

        if (finished) {
            AppCard(color = Palette.leafSoft) {
                Text(t("You did it! 🎉"), style = Type.h2)
                Text(
                    t("30 days of eating well, drinking water and moving. You've earned the 30-day champion badge."),
                    style = Type.body.copy(color = Palette.inkSoft), modifier = Modifier.padding(top = 6.dp),
                )
                PillButton(t("Start a new challenge"), { store.endChallenge(); store.startChallenge() }, Modifier.fillMaxWidth().padding(top = 14.dp), color = Palette.leaf)
            }
        } else {
            SectionLabel(if (todayDone) t("Today ✓ Done!") else t("Today's tasks · {0} of 3", tasks.count))
            SettingsGroup {
                TaskRow("🍛", t("Log at least 2 meals"), t("Breakfast, lunch, snack or dinner"), tasks.meals)
                TaskRow("💧", t("Drink your water goal"), t("{0} of {1} ml", n(store.waterTotal(today)), n(store.profile.waterGoalMl)), tasks.water)
                TaskRow(
                    "🚶", t("Move your body"),
                    t("{0} minutes of exercise, or {1} steps", Challenge30.MOVE_MINUTES, n(store.prefs.stepGoal)),
                    tasks.move, last = true,
                )
            }
        }

        SectionLabel(t("Your 30 days"))
        AppCard {
            (0 until 5).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0 until 6).forEach { col ->
                        val n = row * 6 + col
                        val filled = n < done
                        val next = n == done && !finished
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                                .background(if (filled) Palette.saffron else if (next) Palette.saffronSoft else Palette.chip),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (filled) {
                                Text("✓", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            } else {
                                Text("${n + 1}", style = Type.small.copy(color = if (next) Palette.saffron else Palette.muted))
                            }
                        }
                    }
                }
            }
            Text(t("Missed a day? No problem. Only completed days count, so just carry on."), style = Type.small, modifier = Modifier.padding(top = 10.dp))
        }

        Rules()

        if (!finished) {
            Text(
                t("Leave the challenge"), style = Type.body.copy(color = Palette.danger, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable { leaving = true }.padding(vertical = 20.dp),
            )
        }
    }

    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            title = { Text(t("Leave the challenge?")) },
            text = { Text(t("Your progress in this challenge will be lost. Your food, water and exercise logs stay.")) },
            confirmButton = { TextButton(onClick = { store.endChallenge(); leaving = false }) { Text(t("Leave"), color = Palette.danger) } },
            dismissButton = { TextButton(onClick = { leaving = false }) { Text(t("Cancel")) } },
        )
    }
}

@Composable
private fun Rules() {
    SectionLabel(t("How it works"))
    AppCard {
        listOf(
            "🍛" to t("Log at least 2 meals in the app"),
            "💧" to t("Reach your daily water goal"),
            "🚶" to t("Exercise for 20 minutes, or reach your step goal"),
            "✅" to t("Do all 3 and the day counts"),
            "🏅" to t("Finish 30 days to earn the 30-day champion badge"),
        ).forEach { (e, s) ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(e, fontSize = 18.sp, modifier = Modifier.width(32.dp))
                Text(s, style = Type.body)
            }
        }
    }
}

@Composable
private fun TaskRow(emoji: String, title: String, sub: String, done: Boolean, last: Boolean = false) {
    SettingsRow(
        emoji, title, subtitle = sub, last = last,
        trailing = {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(if (done) Palette.leaf else Palette.chip),
                contentAlignment = Alignment.Center,
            ) { if (done) Text("✓", color = Color.White, fontWeight = FontWeight.ExtraBold) }
        },
    )
}

@Composable
private fun TaskChip(emoji: String, label: String, done: Boolean, modifier: Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(if (done) Palette.leafSoft else Palette.chip).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (done) "✅" else emoji, fontSize = 13.sp)
        Spacer(Modifier.width(4.dp))
        Text(label, style = Type.small.copy(color = if (done) Palette.leaf else Palette.inkSoft), maxLines = 1)
    }
}

@Composable
private fun ChallengeBar(done: Int, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Palette.track)) {
        Box(Modifier.fillMaxWidth((done / Challenge30.DAYS.toFloat()).coerceIn(0.03f, 1f)).height(8.dp).clip(RoundedCornerShape(50)).background(Palette.saffron))
    }
}

@Composable
private fun ChallengeRing(done: Int, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = 7.dp.toPx()
            val arc = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(Palette.track, 0f, 360f, false, Offset(stroke / 2, stroke / 2), arc, style = Stroke(stroke))
            drawArc(
                Palette.saffron, -90f, 360f * (done / Challenge30.DAYS.toFloat()).coerceIn(0.02f, 1f), false,
                Offset(stroke / 2, stroke / 2), arc, style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Text("🔥", fontSize = (size.value / 2.6f).sp)
    }
}

private fun n(v: Int) = "%,d".format(java.util.Locale.ENGLISH, v)
