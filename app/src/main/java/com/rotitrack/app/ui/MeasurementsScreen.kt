package com.rotitrack.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rotitrack.app.data.Gender
import com.rotitrack.app.data.Measurement
import com.rotitrack.app.data.WeightGoal
import com.rotitrack.app.domain.Body
import com.rotitrack.app.domain.BodyPart
import com.rotitrack.app.domain.BodyRisk
import com.rotitrack.app.domain.Days
import com.rotitrack.app.i18n.I18n
import com.rotitrack.app.i18n.t
import com.rotitrack.app.store.AppStore
import java.time.format.DateTimeFormatter

@Composable
fun MeasurementsScreen(store: AppStore, onBack: () -> Unit) {
    val log = store.state.measurements
    val p = store.profile
    val todayKey = today
    val saved = log.firstOrNull { it.day == todayKey }
    val fields = remember(saved) {
        mutableStateMapOf<BodyPart, String>().apply {
            BodyPart.entries.forEach { part -> put(part, saved?.let(part::of)?.let(::fmt) ?: "") }
        }
    }
    var message by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    val date = DateTimeFormatter.ofPattern("d MMM yyyy", I18n.locale)
    fun label(day: String) = Days.parse(day).format(date)

    fun parse(s: String): Double? = s.replace(',', '.').toDoubleOrNull()

    SubScreen(t("Body measurements"), onBack) {
        Text(
            t("Measure once a week, in the morning before eating. Your waist can shrink even when the scale doesn't move."),
            style = Type.body.copy(color = Palette.inkSoft), modifier = Modifier.padding(bottom = 12.dp),
        )

        AppCard {
            Text(t("Today"), style = Type.title)
            Spacer(Modifier.height(4.dp))
            BodyPart.entries.forEach { part ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(part.emoji, fontSize = 20.sp, modifier = Modifier.width(34.dp))
                    Column(Modifier.weight(1f)) {
                        Text(part.label, style = Type.body.copy(fontWeight = FontWeight.Bold))
                        Text(part.hint, style = Type.small.copy(fontSize = 12.sp))
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        fields[part].orEmpty(),
                        { v -> fields[part] = v.filter { it.isDigit() || it == '.' || it == ',' }.take(5); message = null },
                        suffix = { Text("cm") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(116.dp),
                    )
                }
            }
            val values = BodyPart.entries.associateWith { parse(fields[it].orEmpty()) }
            val bad = values.filterValues { it != null && !Body.valid(it) }.keys
            val any = values.values.any { it != null }
            Spacer(Modifier.height(10.dp))
            PillButton(
                t("Save"),
                {
                    if (bad.isNotEmpty()) {
                        message = t("Check {0}: use cm between 10 and 250", bad.joinToString { it.label })
                    } else {
                        store.logMeasurement(BodyPart.entries.fold(Measurement(todayKey)) { m, part -> part.set(m, values[part]) })
                        message = t("Saved ✓")
                    }
                },
                Modifier.fillMaxWidth(), enabled = any,
            )
            message?.let {
                Text(it, style = Type.small.copy(color = if (bad.isEmpty()) Palette.leaf else Palette.danger), modifier = Modifier.padding(top = 8.dp))
            }
        }

        val waist = Body.latest(log, BodyPart.WAIST)
        val hip = Body.latest(log, BodyPart.HIP)
        if (waist != null) {
            SectionLabel(t("Health check"))
            AppCard {
                val limit = Body.waistLimit(p.gender)
                CheckLine(
                    t("Waist"), "${fmt(waist)} cm",
                    Body.waistRisk(waist, p.gender),
                    if (p.gender == Gender.MALE) t("Keep it under {0} cm (for Indian men)", limit) else t("Keep it under {0} cm (for Indian women)", limit),
                )
                val wht = round2(Body.waistToHeight(waist, p.heightCm))
                CheckLine(
                    t("Waist to height"), "%.2f".format(wht), Body.waistToHeightRisk(wht),
                    t("Keep your waist under half your height"),
                )
                if (hip != null) {
                    val whr = round2(Body.waistToHip(waist, hip))
                    CheckLine(
                        t("Waist to hip"), "%.2f".format(whr), Body.waistToHipRisk(whr, p.gender),
                        t("Healthy: under {0}", if (p.gender == Gender.MALE) "0.90" else "0.80"),
                        last = true,
                    )
                }
                Text(
                    t("Fat around the belly raises the risk of diabetes and heart disease more than weight alone."),
                    style = Type.small, modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        val changes = BodyPart.entries.mapNotNull { Body.change(log, it) }
        if (changes.isNotEmpty()) {
            SectionLabel(t("Your progress"))
            SettingsGroup {
                changes.forEachIndexed { i, c ->
                    val good = if (p.goal == WeightGoal.GAIN) c.change > 0 else c.change < 0
                    val color = when {
                        c.change == 0.0 -> Palette.muted
                        good -> Palette.leaf
                        else -> Palette.saffron
                    }
                    SettingsRow(
                        c.part.emoji, c.part.label,
                        subtitle = t("{0} cm → {1} cm since {2}", fmt(c.first), fmt(c.latest), label(c.firstDay)),
                        last = i == changes.lastIndex,
                        trailing = {
                            Text(
                                (if (c.change > 0) "+" else if (c.change < 0) "−" else "") + fmt(round1(kotlin.math.abs(c.change))) + " cm",
                                style = Type.title.copy(color = color),
                            )
                        },
                    )
                }
            }
        }

        if (log.isNotEmpty()) {
            SectionLabel(t("History"))
            SettingsGroup {
                val rows = log.asReversed()
                rows.forEachIndexed { i, m ->
                    SettingsRow(
                        "📏", label(m.day),
                        subtitle = BodyPart.entries.mapNotNull { part -> part.of(m)?.let { "${part.label} ${fmt(it)}" } }.joinToString(" · "),
                        last = i == rows.lastIndex,
                        trailing = {
                            Text(
                                "✕", fontSize = 18.sp, color = Palette.muted,
                                modifier = Modifier.clickable { deleting = m.day }.padding(8.dp),
                            )
                        },
                    )
                }
            }
        }
    }

    deleting?.let { day ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(t("Delete measurements?")) },
            text = { Text(label(day)) },
            confirmButton = { TextButton(onClick = { store.removeMeasurement(day); deleting = null }) { Text(t("Delete"), color = Palette.danger) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(t("Cancel")) } },
        )
    }
}

@Composable
private fun CheckLine(title: String, value: String, risk: BodyRisk, hint: String, last: Boolean = false) {
    val color: Color = when (risk) {
        BodyRisk.LOW -> Palette.leaf
        BodyRisk.MODERATE -> Palette.saffron
        BodyRisk.HIGH -> Palette.danger
    }
    Column(Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Type.title, modifier = Modifier.weight(1f))
            Text(value, style = Type.title)
            Spacer(Modifier.width(8.dp))
            Badge(risk.label, color)
        }
        Text(hint, style = Type.small, modifier = Modifier.padding(top = 2.dp))
    }
    if (!last) Divider()
}

private fun round1(v: Double) = Math.round(v * 10) / 10.0

/** Risk is judged on the number shown, so "0.80" never reads as both healthy and high. */
private fun round2(v: Double) = Math.round(v * 100) / 100.0
