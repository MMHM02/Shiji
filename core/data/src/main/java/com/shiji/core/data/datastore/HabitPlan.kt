package com.shiji.core.data.datastore

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class HabitPlan(
    val id: String,
    val name: String,
    val startDate: LocalDate,
    val durationDays: Int?,
    val completedDates: Set<LocalDate> = emptySet()
) {
    init {
        require(name.isNotBlank() && (durationDays == null || durationDays > 0))
    }

    val endDate: LocalDate? get() = durationDays?.let { startDate.plusDays(it.toLong() - 1) }
    fun includes(date: LocalDate): Boolean = date >= startDate && endDate?.let { date <= it } != false
}

internal fun decodeHabits(raw: String?): List<HabitPlan> {
    if (raw == null) return emptyList()
    val records = JSONArray(raw)
    return List(records.length()) { index ->
        val item = records.getJSONObject(index)
        val dates = item.getJSONArray("done")
        HabitPlan(item.getString("id"), item.getString("name"), LocalDate.ofEpochDay(item.getLong("start")),
            if (item.isNull("duration")) null else item.getInt("duration"), List(dates.length()) { LocalDate.ofEpochDay(dates.getLong(it)) }.toSet())
    }
}

internal fun encodeHabits(habits: List<HabitPlan>): String = JSONArray(habits.map { habit ->
    JSONObject().put("id", habit.id).put("name", habit.name).put("start", habit.startDate.toEpochDay())
        .put("duration", habit.durationDays).put("done", JSONArray(habit.completedDates.sorted().map { it.toEpochDay() }))
}).toString()
