package com.rotitrack.app.domain

import com.rotitrack.app.data.Gender
import com.rotitrack.app.data.Measurement
import com.rotitrack.app.i18n.t

/** A body part measured with a tape, in cm. */
enum class BodyPart(private val labelEn: String, private val hintEn: String, val emoji: String) {
    WAIST("Waist", "At the navel, breathing out normally", "⭕"),
    HIP("Hips", "Around the widest part of the hips", "🍑"),
    CHEST("Chest", "Around the fullest part of the chest", "👕"),
    ARM("Arm", "Around the middle of the upper arm", "💪"),
    THIGH("Thigh", "Around the widest part of one thigh", "🦵"),
    NECK("Neck", "Just below the Adam's apple", "🧣");

    val label: String get() = t(labelEn)
    val hint: String get() = t(hintEn)

    fun of(m: Measurement): Double? = when (this) {
        WAIST -> m.waist
        HIP -> m.hip
        CHEST -> m.chest
        ARM -> m.arm
        THIGH -> m.thigh
        NECK -> m.neck
    }

    fun set(m: Measurement, cm: Double?): Measurement = when (this) {
        WAIST -> m.copy(waist = cm)
        HIP -> m.copy(hip = cm)
        CHEST -> m.copy(chest = cm)
        ARM -> m.copy(arm = cm)
        THIGH -> m.copy(thigh = cm)
        NECK -> m.copy(neck = cm)
    }
}

enum class BodyRisk(private val labelEn: String) {
    LOW("Healthy"), MODERATE("A little high"), HIGH("High");

    val label: String get() = t(labelEn)
}

/** First and latest value of one part, for the progress list. */
data class PartChange(val part: BodyPart, val firstDay: String, val first: Double, val latestDay: String, val latest: Double) {
    val change: Double get() = latest - first
}

object Body {
    /** Sensible tape readings in cm; anything outside is a typo. */
    val RANGE = 10.0..250.0

    fun valid(cm: Double): Boolean = cm in RANGE

    /** Merges [m] into the log: the same day's entry keeps parts that [m] leaves empty. */
    fun merge(log: List<Measurement>, m: Measurement): List<Measurement> {
        val old = log.firstOrNull { it.day == m.day }
        val merged = if (old == null) m else BodyPart.entries.fold(old) { acc, p -> p.of(m)?.let { p.set(acc, it) } ?: acc }
        return (log.filterNot { it.day == m.day } + merged).filter { e -> BodyPart.entries.any { it.of(e) != null } }.sortedBy { it.day }
    }

    fun latest(log: List<Measurement>, part: BodyPart): Double? = log.lastOrNull { part.of(it) != null }?.let(part::of)

    fun change(log: List<Measurement>, part: BodyPart): PartChange? {
        val with = log.filter { part.of(it) != null }
        if (with.size < 2) return null
        val a = with.first()
        val b = with.last()
        return PartChange(part, a.day, part.of(a)!!, b.day, part.of(b)!!)
    }

    fun waistToHip(waist: Double, hip: Double): Double = waist / hip

    /** WHO cut-offs for waist-to-hip ratio. */
    fun waistToHipRisk(ratio: Double, gender: Gender): BodyRisk = if (gender == Gender.MALE) {
        when {
            ratio < 0.90 -> BodyRisk.LOW
            ratio < 1.0 -> BodyRisk.MODERATE
            else -> BodyRisk.HIGH
        }
    } else {
        when {
            ratio < 0.80 -> BodyRisk.LOW
            ratio < 0.85 -> BodyRisk.MODERATE
            else -> BodyRisk.HIGH
        }
    }

    fun waistToHeight(waist: Double, heightCm: Int): Double = waist / heightCm

    /** Keep your waist under half your height. */
    fun waistToHeightRisk(ratio: Double): BodyRisk = when {
        ratio < 0.5 -> BodyRisk.LOW
        ratio < 0.6 -> BodyRisk.MODERATE
        else -> BodyRisk.HIGH
    }

    /** The waist limit for Indian adults: 90 cm for men, 80 cm for women. */
    fun waistLimit(gender: Gender): Int = if (gender == Gender.MALE) 90 else 80

    /** Under the limit is healthy; up to 8 cm over is a little high. */
    fun waistRisk(waist: Double, gender: Gender): BodyRisk {
        val limit = waistLimit(gender)
        return when {
            waist < limit -> BodyRisk.LOW
            waist < limit + 8 -> BodyRisk.MODERATE
            else -> BodyRisk.HIGH
        }
    }
}
