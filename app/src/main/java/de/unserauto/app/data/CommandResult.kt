package de.unserauto.app.data

import java.util.Locale

/** Why a command did not work, in terms the UI can explain. */
enum class CommandFailure {
    // Reported by the car
    DOOR_OPEN,
    DOOR_OPEN_OR_KEY,
    KEY_INSIDE,
    ENGINE_RUNNING,
    ALREADY_DONE,
    WAIT_BEFORE_RESEND,
    CAR_COMMUNICATION,
    RATE_LIMIT,
    PRIVACY,
    NOT_COMPATIBLE,
    REFUSED,

    // No clear answer: the command may or may not have been carried out
    TIMEOUT,
    UNCLEAR,

    // Never reached the car, or not known to have
    BUSY,
    BLOCKED,
    NOT_SENT,
    UNAUTHORIZED,
    UNREACHABLE,
    ;

    /** True when nobody can say whether the car acted; the user has to check the car. */
    val outcomeUnknown: Boolean get() = this == TIMEOUT || this == UNCLEAR || this == UNREACHABLE
}

sealed interface CommandResult {
    data object Success : CommandResult
    data object InProgress : CommandResult
    data class Failure(val reason: CommandFailure) : CommandResult

    companion object {
        /** Texts of the integration's command status (German translation) and its untranslated keys. */
        private val RESULTS: Map<String, CommandResult> = buildMap {
            fun add(result: CommandResult, vararg texts: String) = texts.forEach { put(it, result) }
            fun fail(reason: CommandFailure, vararg texts: String) = add(Failure(reason), *texts)

            add(Success, "abgeschlossen", "0", "1")
            add(
                InProgress,
                "akzeptiert", "900", "fahrzeug aufwecken", "901", "status wird geprüft", "902", "weitergeleitet", "903",
            )
            fail(CommandFailure.DOOR_OPEN, "verworfen - tür offen", "doors_discarded_door_open")
            fail(CommandFailure.DOOR_OPEN_OR_KEY, "abgelehnt - tür offen oder schlüssel im fahrzeug", "doors_request_refused")
            fail(CommandFailure.KEY_INSIDE, "abgelehnt - schlüssel im fahrzeug", "doors_cid_inside")
            fail(
                CommandFailure.ENGINE_RUNNING,
                "verworfen - motor läuft", "stop verworfen - motor läuft", "warning_discarded_sev_not_stop",
                "precond_discarded_sev_not_stop", "precond_stop_discarded_sev_not_stop", "charging_discarded_sev_not_stop",
            )
            fail(
                CommandFailure.ALREADY_DONE,
                "verworfen - läuft bereits", "precond_discarded_already_ongoing",
                "stop verworfen - läuft nicht", "precond_stop_discarded_not_ongoing",
            )
            fail(CommandFailure.WAIT_BEFORE_RESEND, "bereits ausgeführt - kurz warten", "warning_wait_before_resend", "doppelt", "502")
            fail(
                CommandFailure.CAR_COMMUNICATION,
                "verworfen - kommunikationsproblem", "precond_discarded_communication_problem",
                "verworfen - kommunikationsproblem mit ladesystem", "charging_discarded_communication_problem",
            )
            fail(CommandFailure.RATE_LIMIT, "ratenlimit überschritten (6 pro 20 minuten)", "rate_limit")
            fail(CommandFailure.PRIVACY, "privacy aktiviert", "422")
            fail(CommandFailure.NOT_COMPATIBLE, "nicht kompatibel", "not_compatible")
            fail(CommandFailure.TIMEOUT, "zeitüberschreitung", "300")
            fail(
                CommandFailure.REFUSED,
                "fehlgeschlagen", "failed", "fehler", "500", "abgelehnt - unbekannter grund", "doors_unknown_reason",
                "verworfen - ladesystem im standby", "charging_discarded_standby",
            )
        }

        private val DOORS_LOCKED = setOf("alle türen verriegelt", "doors_state_locked")
        private val DOORS_UNLOCKED = setOf("alle türen entriegelt", "doors_state_unlocked")

        /**
         * Reads "<command>: <result>". Only an explicit confirmation counts as success; any text
         * this app does not know is [CommandFailure.UNCLEAR], never a success.
         *
         * @param wantLocked true for lock, false for unlock, null for other commands
         */
        fun parse(status: String?, wantLocked: Boolean? = null): CommandResult {
            val text = status?.substringAfterLast(": ")?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val reported = when (text) {
                in DOORS_LOCKED -> true
                in DOORS_UNLOCKED -> false
                else -> return RESULTS[text] ?: Failure(CommandFailure.UNCLEAR)
            }
            return if (reported == wantLocked) Success else Failure(CommandFailure.UNCLEAR)
        }
    }
}
