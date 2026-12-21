package de.unserauto.app.data

import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Locale
import org.json.JSONObject

/**
 * Climate schedules kept in Home Assistant (package vorklimatisierung.yaml, slots 1..4).
 * HA stores the departure time; its automation starts the climate 30 minutes earlier.
 */
data class Schedule(
    val slot: Int,
    val name: String,
    val departure: LocalTime,
    val days: Set<DayOfWeek>,
    val once: Boolean,
    val active: Boolean,
) {
    val start: LocalTime get() = departure.minusMinutes(LEAD_MINUTES)

    companion object {
        const val SLOTS = 4
        const val LEAD_MINUTES = 30L
        const val MAX_NAME = 30

        /** HA helper suffix for each weekday. */
        val DAY_KEYS = linkedMapOf(
            DayOfWeek.MONDAY to "mo",
            DayOfWeek.TUESDAY to "di",
            DayOfWeek.WEDNESDAY to "mi",
            DayOfWeek.THURSDAY to "do",
            DayOfWeek.FRIDAY to "fr",
            DayOfWeek.SATURDAY to "sa",
            DayOfWeek.SUNDAY to "so",
        )

        fun boolId(slot: Int, key: String) = "input_boolean.vorklima_${slot}_$key"
        fun departureId(slot: Int) = "input_datetime.vorklima_${slot}_abfahrt"
        fun nameId(slot: Int) = "input_text.vorklima_${slot}_name"
        const val SCRIPT_REMOVE = "script.vorklima_zeitplan_entfernen"

        /** True when Home Assistant has the schedule helpers at all. */
        fun supported(states: Map<String, HaState>) = states.containsKey(boolId(1, "angelegt"))

        /** Occupied slots, in slot order. Slots with unreadable values are skipped. */
        fun from(states: Map<String, HaState>): List<Schedule> = (1..SLOTS).mapNotNull { n ->
            fun on(key: String) = states[boolId(n, key)]?.state == "on"
            if (!on("angelegt")) return@mapNotNull null
            val time = states[departureId(n)]?.state?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                ?: return@mapNotNull null
            Schedule(
                slot = n,
                name = states[nameId(n)]?.state.orEmpty().take(MAX_NAME),
                departure = time.withSecond(0).withNano(0),
                days = DAY_KEYS.filter { (_, key) -> on(key) }.keys,
                once = on("einmalig"),
                active = on("aktiv"),
            )
        }

        /** First free slot, or null when all four are used. */
        fun freeSlot(states: Map<String, HaState>): Int? =
            (1..SLOTS).firstOrNull { states[boolId(it, "angelegt")]?.state == "off" }
    }
}

/** Writes schedules through the helpers; a non-admin HA user is allowed to call these services. */
class ScheduleWriter(private val client: HaClient) {

    suspend fun save(s: Schedule) {
        val n = s.slot
        client.callService("input_text", "set_value", Schedule.nameId(n), mapOf("value" to s.name.take(Schedule.MAX_NAME)))
        client.callService(
            "input_datetime", "set_datetime", Schedule.departureId(n),
            mapOf("time" to String.format(Locale.ROOT, "%02d:%02d:00", s.departure.hour, s.departure.minute)),
        )
        Schedule.DAY_KEYS.forEach { (day, key) -> setBool(n, key, day in s.days) }
        setBool(n, "einmalig", s.once)
        setBool(n, "angelegt", true)
        setBool(n, "aktiv", s.active)
    }

    suspend fun setActive(slot: Int, active: Boolean) = setBool(slot, "aktiv", active)

    suspend fun remove(slot: Int) {
        client.callService(
            "script", "turn_on", Schedule.SCRIPT_REMOVE,
            mapOf("variables" to JSONObject().put("nummer", slot)),
        )
    }

    private suspend fun setBool(slot: Int, key: String, on: Boolean) =
        client.callService("input_boolean", if (on) "turn_on" else "turn_off", Schedule.boolId(slot, key))
}
