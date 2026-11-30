package com.rotitrack.app.ui

import com.rotitrack.app.i18n.t
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rotitrack.app.data.Activity
import com.rotitrack.app.data.Diet
import com.rotitrack.app.data.Gender
import com.rotitrack.app.data.Profile
import com.rotitrack.app.data.Region
import com.rotitrack.app.data.WeightGoal
import kotlin.math.roundToInt

@Composable
fun FormLabel(text: String) = Text(text, style = Type.title.copy(color = Palette.inkSoft), modifier = Modifier.padding(top = 18.dp, bottom = 10.dp))

@Composable
private fun Tile(emoji: String, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier.height(84.dp).clip(RoundedCornerShape(18.dp))
            .background(if (selected) Palette.brand else Palette.card)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, fontSize = 24.sp)
        Text(label, style = Type.small.copy(color = if (selected) Color.White else Palette.inkSoft), textAlign = TextAlign.Center)
    }
}

/** Body data and diet preferences. Used by onboarding and the Me tab. */
@Composable
fun ProfileForm(p: Profile, onChange: (Profile) -> Unit, showWeight: Boolean = true) {
    FormLabel(t("Gender"))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(Triple(Gender.FEMALE, "👩", t("Female")), Triple(Gender.MALE, "👨", t("Male")), Triple(Gender.OTHER, "🧑", t("Other")))
            .forEach { (g, e, l) -> Tile(e, l, p.gender == g, { onChange(p.copy(gender = g)) }, Modifier.weight(1f)) }
    }

    FormLabel(t("Body"))
    AppCard {
        if (showWeight) {
            Text(t("Weight"), style = Type.small)
            EditableStepper(p.weightKg, t("{0} kg", "").trim(), 25.0, 250.0, 0.5, decimals = true) { onChange(p.copy(weightKg = it)) }
            Spacer(Modifier.height(10.dp))
        }
        Text(t("Height"), style = Type.small)
        EditableStepper(p.heightCm.toDouble(), t("{0} cm", "").trim(), 120.0, 220.0, 1.0) { onChange(p.copy(heightCm = it.roundToInt())) }
        Spacer(Modifier.height(10.dp))
        Text(t("Age"), style = Type.small)
        EditableStepper(p.age.toDouble(), t("{0} years", "").trim(), 12.0, 100.0, 1.0) { onChange(p.copy(age = it.roundToInt())) }
        Text(t("Tap a number to type it, or use − and +."), style = Type.small, modifier = Modifier.padding(top = 10.dp))
    }

    FormLabel(t("Goal"))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        WeightGoal.entries.forEach { g -> Tile(g.emoji, g.label, p.goal == g, { onChange(p.copy(goal = g)) }, Modifier.weight(1f)) }
    }

    FormLabel(t("Activity"))
    AppCard {
        Activity.entries.forEachIndexed { i, a ->
            if (i > 0) Divider()
            Row(
                Modifier.fillMaxWidth().clickable { onChange(p.copy(activity = a)) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(a.label, style = Type.title)
                    Text(a.hint, style = Type.small)
                }
                Radio(p.activity == a)
            }
        }
    }

    FormLabel(t("Food preference"))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(Triple(Diet.VEG, "🥦", t("Veg")), Triple(Diet.EGG, "🥚", t("Egg")), Triple(Diet.NONVEG, "🍗", t("Non-veg")))
            .forEach { (d, e, l) -> Tile(e, l, p.diet == d, { onChange(p.copy(diet = d)) }, Modifier.weight(1f)) }
    }

    FormLabel(t("Cuisine for meal plans"))
    ChipRow(Region.entries.toList(), p.region, label = { it.label }, onSelect = { onChange(p.copy(region = it)) })
}

@Composable
fun Radio(selected: Boolean) {
    Box(
        Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (selected) Palette.brand else Palette.track, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(12.dp).clip(CircleShape).background(Palette.brand))
    }
}

/**
 * − and + buttons around a number you can also tap and type. Typed values inside [min]..[max]
 * apply as you type; when you leave the field, anything else is brought into range.
 */
@Composable
fun EditableStepper(
    value: Double,
    unit: String,
    min: Double,
    max: Double,
    step: Double,
    decimals: Boolean = false,
    onChange: (Double) -> Unit,
) {
    fun show(v: Double) = if (decimals) fmt(v) else v.roundToInt().toString()
    fun snap(v: Double) = ((v.coerceIn(min, max) / step).roundToInt() * step).coerceIn(min, max)
    var text by remember { mutableStateOf(show(value)) }
    var focused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    LaunchedEffect(value) { if (!focused) text = show(value) }

    fun commit() {
        val v = text.replace(',', '.').toDoubleOrNull()?.let(::snap) ?: value
        text = show(v)
        if (v != value) onChange(v)
    }

    fun bump(by: Double) {
        val v = snap(value + by)
        text = show(v)
        onChange(v)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundButton({ bump(-step) }, size = 38.dp, color = Palette.chip) { Text("−", style = Type.h2.copy(color = Palette.brand)) }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                text,
                { s ->
                    var dot = false
                    text = s.filter { c ->
                        when {
                            c.isDigit() -> true
                            decimals && (c == '.' || c == ',') && !dot -> { dot = true; true }
                            else -> false
                        }
                    }.take(if (decimals) 5 else 3)
                    text.replace(',', '.').toDoubleOrNull()?.takeIf { it in min..max }?.let { if (it != value) onChange(it) }
                },
                singleLine = true,
                textStyle = Type.title.copy(textAlign = TextAlign.Center, fontSize = 20.sp),
                cursorBrush = SolidColor(Palette.brand),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                modifier = Modifier.width(84.dp).clip(RoundedCornerShape(12.dp)).background(Palette.chip)
                    .border(1.5.dp, if (focused) Palette.brand else Color.Transparent, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .onFocusChanged { f ->
                        if (focused && !f.isFocused) commit()
                        focused = f.isFocused
                    },
            )
            Spacer(Modifier.width(8.dp))
            Text(unit, style = Type.title)
        }
        RoundButton({ bump(step) }, size = 38.dp, color = Palette.chip) { Text("+", style = Type.h2.copy(color = Palette.brand)) }
    }
}
