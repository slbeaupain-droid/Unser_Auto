package de.unserauto.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.unserauto.app.data.CommandFailure
import de.unserauto.app.data.CommandResult
import de.unserauto.app.data.HaClient
import de.unserauto.app.data.HaError
import de.unserauto.app.data.SecureStore
import de.unserauto.app.data.VehicleEntities
import de.unserauto.app.data.VehicleState
import de.unserauto.app.data.Schedule
import de.unserauto.app.data.ScheduleWriter
import de.unserauto.app.data.HaState
import de.unserauto.app.ui.theme.AccentChoice
import de.unserauto.app.ui.theme.AppColors
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Remote actions. Each one presses exactly one button entity in Home Assistant. */
enum class Action { CLIMATE_START, CLIMATE_STOP, LOCK, UNLOCK, CHARGE_LIMIT_ON, CHARGE_LIMIT_OFF, LIGHTS }

/** The four tiles on the start screen. */
enum class Tile { CLIMATE, DOORS, CHARGE_LIMIT, LIGHTS }

val Action.tile: Tile
    get() = when (this) {
        Action.CLIMATE_START, Action.CLIMATE_STOP -> Tile.CLIMATE
        Action.LOCK, Action.UNLOCK -> Tile.DOORS
        Action.CHARGE_LIMIT_ON, Action.CHARGE_LIMIT_OFF -> Tile.CHARGE_LIMIT
        Action.LIGHTS -> Tile.LIGHTS
    }

sealed interface CommandPhase {
    val action: Action

    data class Sending(override val action: Action) : CommandPhase
    data class Waiting(override val action: Action) : CommandPhase
    data class Succeeded(override val action: Action, val at: Instant) : CommandPhase
    data class Failed(override val action: Action, val at: Instant) : CommandPhase
}

/** A failed command to explain to the user; [action] is null for waking the car. */
data class FailureNotice(val action: Action?, val reason: CommandFailure)

data class SetupForm(
    val url: String,
    val name: String,
    val hasStoredToken: Boolean,
    val busy: Boolean = false,
    val error: SetupError? = null,
)

enum class SetupError { INVALID_URL, TOKEN_MISSING, UNAUTHORIZED, UNREACHABLE, CLEARTEXT, NO_VEHICLE, BAD_RESPONSE }

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SecureStore(app)
    private var client: HaClient? = null
    private var entities: VehicleEntities? = null
    private val refreshLock = Mutex()

    /** Non-null while the setup/settings screen is shown. */
    var setup by mutableStateOf<SetupForm?>(null)
        private set

    var vehicleName by mutableStateOf(store.vehicleName)
        private set

    var vehicle by mutableStateOf<VehicleState?>(null)
        private set

    /** Last connection problem; null when the last refresh worked. */
    var connectionError by mutableStateOf<HaError?>(null)
        private set

    var command by mutableStateOf<CommandPhase?>(null)
        private set

    /** Climate schedules from HA; null when HA has no schedule helpers. */
    var schedules by mutableStateOf<List<Schedule>?>(null)
        private set

    /** First free schedule slot, or null when all are used. */
    var freeSlot by mutableStateOf<Int?>(null)
        private set

    /** True while the schedule list is shown. */
    var showSchedules by mutableStateOf(false)
        private set

    /** The schedule being edited or created; null when the editor is closed. */
    var editing by mutableStateOf<Schedule?>(null)
        private set

    /** True while a schedule change is written to HA. */
    var scheduleBusy by mutableStateOf(false)
        private set

    /** Error of the last schedule change, shown on the schedule screens. */
    var scheduleError by mutableStateOf<HaError?>(null)
        private set

    /** The failure currently explained in a dialog; stays until the user closes it. */
    var failure by mutableStateOf<FailureNotice?>(null)
        private set

    /** True while the wake-up request is being sent. */
    var waking by mutableStateOf(false)
        private set

    /** Epoch millis of the last wake-up from this phone (persisted, so a restart does not reset the lock). */
    var lastWakeMillis by mutableStateOf(store.lastWakeMillis)
        private set

    init {
        AppColors.accentChoice = AccentChoice.entries.firstOrNull { it.name == store.accent } ?: AccentChoice.PETROL
        val saved = store.load()
        if (saved == null) {
            setup = SetupForm(url = DEFAULT_URL, name = store.vehicleName.orEmpty(), hasStoredToken = false)
        } else {
            client = HaClient(saved.baseUrl, saved.token)
        }
    }

    // ---- Setup ----------------------------------------------------------------------------

    fun openSettings() {
        val saved = store.load()
        setup = SetupForm(
            url = saved?.baseUrl ?: DEFAULT_URL,
            name = store.vehicleName.orEmpty(),
            hasStoredToken = saved != null,
        )
    }

    fun closeSettings() {
        if (client != null) setup = null
    }

    fun disconnect() {
        store.clear()
        client = null
        entities = null
        vehicle = null
        command = null
        setup = SetupForm(url = DEFAULT_URL, name = store.vehicleName.orEmpty(), hasStoredToken = false)
    }

    fun connect(url: String, token: String, name: String) {
        val form = setup ?: return
        val baseUrl = HaClient.parseBaseUrl(url)
        if (baseUrl == null) {
            setup = form.copy(error = SetupError.INVALID_URL)
            return
        }
        val effectiveToken = token.trim().ifEmpty { if (form.hasStoredToken) store.load()?.token.orEmpty() else "" }
        if (effectiveToken.isEmpty()) {
            setup = form.copy(error = SetupError.TOKEN_MISSING)
            return
        }
        setup = form.copy(url = url, name = name, busy = true, error = null)
        viewModelScope.launch {
            val candidate = HaClient(baseUrl, effectiveToken)
            val error = try {
                val states = candidate.states()
                val found = VehicleEntities.discover(states)
                if (found == null) {
                    SetupError.NO_VEHICLE
                } else {
                    store.save(SecureStore.Connection(baseUrl, effectiveToken))
                    store.vehicleName = name.ifBlank { null }
                    vehicleName = store.vehicleName
                    client = candidate
                    entities = found
                    vehicle = VehicleState.from(states, found)
                    applySchedules(states)
                    connectionError = null
                    null
                }
            } catch (e: HaError) {
                e.toSetupError()
            }
            setup = if (error == null) null else setup?.copy(busy = false, error = error)
        }
    }

    fun setAccent(choice: AccentChoice) {
        AppColors.accentChoice = choice
        store.accent = choice.name
    }

    // ---- Status ---------------------------------------------------------------------------

    /** Reads the current state. Safe to call often; concurrent calls are skipped. */
    suspend fun refresh() {
        val c = client ?: return
        if (!refreshLock.tryLock()) return
        try {
            val states = c.states()
            val e = entities ?: VehicleEntities.discover(states) ?: throw HaError.NoVehicle
            entities = e
            vehicle = VehicleState.from(states, e)
            applySchedules(states)
            connectionError = null
        } catch (e: HaError) {
            connectionError = e
        } finally {
            refreshLock.unlock()
        }
    }

    private fun applySchedules(states: Map<String, HaState>) {
        if (Schedule.supported(states)) {
            schedules = Schedule.from(states)
            freeSlot = Schedule.freeSlot(states)
        } else {
            schedules = null
            freeSlot = null
        }
    }

    // ---- Schedules ------------------------------------------------------------------------

    fun openSchedules() {
        scheduleError = null
        showSchedules = true
    }

    fun closeSchedules() {
        if (editing != null) {
            editing = null
            scheduleError = null
        } else {
            showSchedules = false
        }
    }

    fun newSchedule() {
        val slot = freeSlot ?: return
        scheduleError = null
        editing = Schedule(
            slot = slot,
            name = "",
            departure = java.time.LocalTime.of(7, 15),
            days = Schedule.DAY_KEYS.keys.take(5).toSet(),
            once = false,
            active = true,
        )
    }

    fun editSchedule(s: Schedule) {
        scheduleError = null
        editing = s
    }

    fun saveSchedule(s: Schedule) = writeSchedule(closeEditor = true) { it.save(s) }

    fun setScheduleActive(s: Schedule, active: Boolean) {
        schedules = schedules?.map { if (it.slot == s.slot) it.copy(active = active) else it }
        writeSchedule(closeEditor = false) { it.setActive(s.slot, active) }
    }

    fun deleteSchedule(s: Schedule) = writeSchedule(closeEditor = true) { it.remove(s.slot) }

    private fun writeSchedule(closeEditor: Boolean, block: suspend (ScheduleWriter) -> Unit) {
        val c = client ?: return
        if (scheduleBusy) return
        scheduleBusy = true
        scheduleError = null
        viewModelScope.launch {
            try {
                block(ScheduleWriter(c))
                if (closeEditor) editing = null
                delay(800)
            } catch (e: HaError) {
                scheduleError = e
            } finally {
                scheduleBusy = false
                refresh()
            }
        }
    }

    fun refreshNow() {
        viewModelScope.launch { refresh() }
    }

    // ---- Commands -------------------------------------------------------------------------

    /**
     * Presses one button in HA and waits for the car's answer. Only one command at a time and
     * never repeated automatically: Stellantis blocks remote commands that come too often.
     */
    fun send(action: Action) {
        val c = client ?: return
        val e = entities ?: return
        val current = command
        if (current is CommandPhase.Sending || current is CommandPhase.Waiting) return
        if (vehicle?.commandPending == true) return
        val entityId = when (action) {
            Action.CLIMATE_START -> e.climateStart
            Action.CLIMATE_STOP -> e.climateStop
            Action.LOCK -> e.lock
            Action.UNLOCK -> e.unlock
            Action.CHARGE_LIMIT_ON -> e.chargeLimitOn
            Action.CHARGE_LIMIT_OFF -> e.chargeLimitOff
            Action.LIGHTS -> e.lights
        }
        val wantLocked = when (action) {
            Action.LOCK -> true
            Action.UNLOCK -> false
            else -> null
        }
        val statusBefore = vehicle?.commandStatusChanged
        failure = null
        command = CommandPhase.Sending(action)
        viewModelScope.launch {
            try {
                c.callService("button", "press", entityId)
            } catch (err: HaError) {
                fail(action, sendFailure(err, statusBefore))
                return@launch
            }
            command = CommandPhase.Waiting(action)
            val deadline = System.currentTimeMillis() + COMMAND_TIMEOUT_MS
            while (System.currentTimeMillis() < deadline) {
                delay(COMMAND_POLL_MS)
                refresh()
                val v = vehicle ?: continue
                if (v.commandPending || v.commandStatus == null || !v.statusChangedSince(statusBefore)) continue
                when (val result = CommandResult.parse(v.commandStatus, wantLocked)) {
                    CommandResult.InProgress -> Unit
                    CommandResult.Success -> {
                        command = CommandPhase.Succeeded(action, Instant.now())
                        return@launch
                    }
                    is CommandResult.Failure -> {
                        fail(action, result.reason)
                        return@launch
                    }
                }
            }
            fail(action, if (connectionError == null) CommandFailure.TIMEOUT else CommandFailure.UNREACHABLE)
        }
    }

    fun dismissFailure() {
        failure = null
    }

    private fun fail(action: Action, reason: CommandFailure) {
        command = CommandPhase.Failed(action, Instant.now())
        failure = FailureNotice(action, reason)
    }

    private fun VehicleState.statusChangedSince(before: String?) =
        commandStatusChanged != null && commandStatusChanged != before

    /** Finds out why Home Assistant did not accept a button press. */
    private suspend fun sendFailure(err: HaError, statusBefore: String?): CommandFailure = when (err) {
        HaError.Unauthorized -> CommandFailure.UNAUTHORIZED
        HaError.Unreachable -> CommandFailure.UNREACHABLE
        is HaError.BadResponse -> {
            // The REST answer carries no reason, but the integration often records one.
            refresh()
            val v = vehicle
            val recorded = if (v != null && v.statusChangedSince(statusBefore)) CommandResult.parse(v.commandStatus) else null
            when {
                recorded is CommandResult.Failure && recorded.reason != CommandFailure.UNCLEAR -> recorded.reason
                v?.commandPending == true -> CommandFailure.BUSY
                v?.remoteEnabled == false -> CommandFailure.BLOCKED
                else -> CommandFailure.NOT_SENT
            }
        }
        HaError.CleartextBlocked, HaError.NoVehicle -> CommandFailure.NOT_SENT
    }

    /** Minutes until the refresh button may wake the car again, or 0 if it may now. */
    fun wakeLockMinutesLeft(nowMillis: Long): Int {
        val left = lastWakeMillis + WAKE_LOCK_MS - nowMillis
        return if (left <= 0) 0 else ((left + 59_999) / 60_000).toInt()
    }

    /**
     * Wakes the car so it sends fresh data. Allowed once every 5 minutes: Stellantis blocks
     * remote access when a car is woken too often (the integration allows 6 per 20 minutes).
     */
    fun wake() {
        val c = client ?: return
        val e = entities ?: return
        if (waking || wakeLockMinutesLeft(System.currentTimeMillis()) > 0) return
        if (vehicle?.available?.contains(e.wake) != true) {
            failure = FailureNotice(null, if (vehicle?.commandPending == true) CommandFailure.BUSY else CommandFailure.BLOCKED)
            refreshNow()
            return
        }
        val statusBefore = vehicle?.commandStatusChanged
        waking = true
        viewModelScope.launch {
            try {
                c.callService("button", "press", e.wake)
                val now = System.currentTimeMillis()
                lastWakeMillis = now
                store.lastWakeMillis = now
                delay(15_000)
                refresh()
                delay(30_000)
                refresh()
                val v = vehicle
                if (v != null && command == null && !v.commandPending && v.statusChangedSince(statusBefore)) {
                    val result = CommandResult.parse(v.commandStatus)
                    if (result is CommandResult.Failure && result.reason != CommandFailure.UNCLEAR) {
                        failure = FailureNotice(null, result.reason)
                    }
                }
            } catch (err: HaError) {
                failure = FailureNotice(null, sendFailure(err, statusBefore))
            } finally {
                waking = false
            }
        }
    }

    /** Clears a finished command after it has been shown for a while. */
    fun expireFinishedCommand(now: Instant) {
        val at = when (val c = command) {
            is CommandPhase.Succeeded -> c.at
            is CommandPhase.Failed -> c.at
            else -> return
        }
        if (now.isAfter(at.plusSeconds(RESULT_VISIBLE_SECONDS))) command = null
    }

    private fun HaError.toSetupError(): SetupError = when (this) {
        HaError.Unauthorized -> SetupError.UNAUTHORIZED
        HaError.Unreachable -> SetupError.UNREACHABLE
        HaError.CleartextBlocked -> SetupError.CLEARTEXT
        HaError.NoVehicle -> SetupError.NO_VEHICLE
        is HaError.BadResponse -> SetupError.BAD_RESPONSE
    }

    companion object {
        const val DEFAULT_URL = "http://192.168.188.142:8123"
        private const val COMMAND_POLL_MS = 4_000L
        private const val COMMAND_TIMEOUT_MS = 180_000L
        private const val RESULT_VISIBLE_SECONDS = 20L
        const val REFRESH_INTERVAL_MS = 60_000L
        const val WAKE_LOCK_MS = 5 * 60_000L
    }
}
