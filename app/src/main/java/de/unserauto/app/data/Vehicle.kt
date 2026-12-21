package de.unserauto.app.data

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime

/**
 * Entity ids of one car from the Stellantis Vehicles integration.
 * All ids start with a per-car prefix (derived from the VIN); it is discovered, never typed in.
 * Mapping documented in docs/ha-antwort-app-verbindung.md.
 */
class VehicleEntities(private val prefix: String) {
    val battery = "sensor.${prefix}_batterie"
    val range = "sensor.${prefix}_reichweite"
    val outsideTemp = "sensor.${prefix}_temperatur"
    val doors = "binary_sensor.${prefix}_turen"
    val plugged = "binary_sensor.${prefix}_ladekabel_angeschlossen"
    val charging = "binary_sensor.${prefix}_batterie_ladt"
    val climate = "binary_sensor.${prefix}_vorklimatisierung"
    val chargeLimit80 = "binary_sensor.${prefix}_battery_charging_limit_80"
    val commandPending = "binary_sensor.${prefix}_befehl_ausstehend"
    val commandStatus = "sensor.${prefix}_befehlsstatus"
    val remoteEnabled = "binary_sensor.${prefix}_fahrzeug_aus_der_entfernung_bedienen"

    val climateStart = "button.${prefix}_vorklimatisierung_starten"
    val climateStop = "button.${prefix}_vorklimatisierung_stoppen"
    val lock = "button.${prefix}_turen_verriegeln"
    val unlock = "button.${prefix}_turen_entriegeln"
    val chargeLimitOn = "button.${prefix}_charge_limit_80_on"
    val chargeLimitOff = "button.${prefix}_charge_limit_80_off"
    val lights = "button.${prefix}_standlicht"
    val wake = "button.${prefix}_aufwecken"

    companion object {
        private const val LOCK_SUFFIX = "_turen_verriegeln"
        private val PREFIX_PATTERN = Regex("^[a-z0-9_]{1,64}$")

        /** Finds the car by its lock button. Returns null if there is none or more than one. */
        fun discover(states: Map<String, HaState>): VehicleEntities? {
            val prefixes = states.keys
                .filter { it.startsWith("button.") && it.endsWith(LOCK_SUFFIX) }
                .map { it.removePrefix("button.").removeSuffix(LOCK_SUFFIX) }
                .filter { PREFIX_PATTERN.matches(it) }
            return prefixes.singleOrNull()?.let { VehicleEntities(it) }
        }

        /** Next planned climate start as text, provided by the HA package "vorklimatisierung". */
        const val NEXT_CLIMATE_SENSOR = "sensor.grandland_nachste_vorklimatisierung"
    }
}

/** What the app shows, read from Home Assistant. Unknown values are null. */
data class VehicleState(
    val batteryPercent: Int?,
    val rangeKm: Int?,
    val outsideTempC: Double?,
    val locked: Boolean?,
    val pluggedIn: Boolean?,
    val charging: Boolean?,
    val climateOn: Boolean?,
    /** When HA saw the climate switch on; used for the 30-minute timer. */
    val climateSince: Instant?,
    val chargeLimit80: Boolean?,
    val commandPending: Boolean,
    val commandStatus: String?,
    val commandStatusChanged: String?,
    val remoteEnabled: Boolean,
    val dataTime: Instant?,
    val nextClimate: String?,
    val available: Set<String>,
) {
    companion object {
        fun from(states: Map<String, HaState>, e: VehicleEntities): VehicleState {
            fun st(id: String) = states[id]?.state?.takeUnless { it == "unavailable" || it == "unknown" || it.isEmpty() }
            fun bool(id: String) = when (st(id)) { "on" -> true; "off" -> false; else -> null }
            fun number(id: String) = st(id)?.toDoubleOrNull()

            val buttons = listOf(e.climateStart, e.climateStop, e.lock, e.unlock, e.chargeLimitOn, e.chargeLimitOff, e.lights, e.wake)
            val climateOn = bool(e.climate)
            return VehicleState(
                batteryPercent = number(e.battery)?.let { Math.round(it).toInt() }?.coerceIn(0, 100),
                rangeKm = number(e.range)?.let { Math.round(it).toInt() }?.coerceAtLeast(0),
                outsideTempC = number(e.outsideTemp),
                locked = bool(e.doors)?.not(), // device_class lock: off = locked
                pluggedIn = bool(e.plugged),
                charging = bool(e.charging),
                climateOn = climateOn,
                climateSince = if (climateOn == true) parseTime(states[e.climate]?.lastChanged) else null,
                chargeLimit80 = bool(e.chargeLimit80),
                commandPending = bool(e.commandPending) == true,
                commandStatus = st(e.commandStatus),
                commandStatusChanged = states[e.commandStatus]?.lastChanged,
                remoteEnabled = bool(e.remoteEnabled) == true,
                dataTime = parseTime(states[e.battery]?.attributes?.optString("Zuletzt aktualisiert")),
                nextClimate = st(VehicleEntities.NEXT_CLIMATE_SENSOR)?.take(80),
                available = buttons.filter { states[it] != null && states[it]?.state != "unavailable" }.toSet(),
            )
        }

        fun parseTime(text: String?): Instant? {
            if (text.isNullOrBlank()) return null
            return runCatching { OffsetDateTime.parse(text).toInstant() }.getOrNull()
                ?: runCatching { Instant.parse(text) }.getOrNull()
        }
    }

    /** Minutes left of the 30-minute climate session, or null when it is not running. */
    fun climateMinutesLeft(now: Instant): Int? {
        if (climateOn != true) return null
        val since = climateSince ?: return null
        val left = CLIMATE_SESSION_MINUTES - Duration.between(since, now).toMinutes()
        return left.toInt().coerceAtLeast(0)
    }

    fun minutesSinceData(now: Instant): Long? = dataTime?.let { Duration.between(it, now).toMinutes().coerceAtLeast(0) }
}

const val CLIMATE_SESSION_MINUTES = 30L
