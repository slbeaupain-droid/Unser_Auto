package de.unserauto.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.unserauto.app.data.HaClient
import de.unserauto.app.data.HaError
import de.unserauto.app.data.SecureStore
import de.unserauto.app.data.VehicleEntities
import de.unserauto.app.data.VehicleState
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
    data class Failed(override val action: Action, val at: Instant, val reason: HaError?) : CommandPhase
}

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

    init {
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
                    connectionError = null
                    null
                }
            } catch (e: HaError) {
                e.toSetupError()
            }
            setup = if (error == null) null else setup?.copy(busy = false, error = error)
        }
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
            connectionError = null
        } catch (e: HaError) {
            connectionError = e
        } finally {
            refreshLock.unlock()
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
        val statusBefore = vehicle?.commandStatusChanged
        command = CommandPhase.Sending(action)
        viewModelScope.launch {
            try {
                c.callService("button", "press", entityId)
            } catch (err: HaError) {
                command = CommandPhase.Failed(action, Instant.now(), err)
                return@launch
            }
            command = CommandPhase.Waiting(action)
            val deadline = System.currentTimeMillis() + COMMAND_TIMEOUT_MS
            while (System.currentTimeMillis() < deadline) {
                delay(COMMAND_POLL_MS)
                refresh()
                val v = vehicle ?: continue
                if (!v.commandPending && v.commandStatusChanged != null && v.commandStatusChanged != statusBefore) {
                    val failed = v.commandStatus?.contains("fehl", ignoreCase = true) == true
                    command = if (failed) {
                        CommandPhase.Failed(action, Instant.now(), null)
                    } else {
                        CommandPhase.Succeeded(action, Instant.now())
                    }
                    return@launch
                }
            }
            command = CommandPhase.Failed(action, Instant.now(), null)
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
        const val REFRESH_INTERVAL_MS = 45_000L
    }
}
