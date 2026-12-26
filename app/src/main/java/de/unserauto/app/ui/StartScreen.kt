package de.unserauto.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.unserauto.app.R
import de.unserauto.app.data.HaError
import de.unserauto.app.data.VehicleState
import de.unserauto.app.ui.theme.AppColors
import java.time.Instant

private val CardShape = RoundedCornerShape(20.dp)
private val ChipShape = RoundedCornerShape(10.dp)

/** Everything the start screen needs; built by MainActivity from the view model. */
data class StartUi(
    val name: String?,
    val vehicle: VehicleState?,
    val error: HaError?,
    val command: CommandPhase?,
    val now: Instant,
    val waking: Boolean,
    val wakeLockMinutes: Int,
)

@Composable
fun StartScreen(
    ui: StartUi,
    onRefresh: () -> Unit,
    onWake: () -> Unit,
    onSettings: () -> Unit,
    onAction: (Action) -> Unit,
    onUnlockRequest: () -> Unit,
    onSchedules: () -> Unit,
) {
    val v = ui.vehicle
    val online = ui.error == null && v != null
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(ui.name, v?.minutesSinceData(ui.now), ui.waking, ui.wakeLockMinutes, canWake = online, onWake, onSettings)
        ui.error?.let { ErrorCard(it, onRefresh, onSettings) }
        if (v != null) {
            BatteryCard(v, dimmed = !online)
            if (online && !v.remoteEnabled) {
                Text(stringResource(R.string.remote_disabled), style = MaterialTheme.typography.bodyLarge, color = AppColors.StatusError)
            }
            TileGrid(v, ui, enabled = online && v.remoteEnabled, onAction, onUnlockRequest)
            NextClimateRow(v.nextClimate, onSchedules)
        }
        Spacer(Modifier.height(8.dp))
        ConnectionLine(ui.error, v != null)
    }
}

@Composable
private fun Header(
    name: String?,
    minutesAgo: Long?,
    waking: Boolean,
    wakeLockMinutes: Int,
    canWake: Boolean,
    onWake: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                name ?: stringResource(R.string.default_vehicle_name),
                style = MaterialTheme.typography.titleLarge,
                color = AppColors.Text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                when {
                    minutesAgo == null -> stringResource(R.string.updated_unknown)
                    minutesAgo < 1 -> stringResource(R.string.updated_just_now)
                    minutesAgo < 60 -> stringResource(R.string.updated_minutes_ago, minutesAgo.toInt())
                    minutesAgo < 48 * 60 -> stringResource(R.string.updated_hours_ago, (minutesAgo / 60).toInt())
                    else -> stringResource(R.string.updated_days_ago, (minutesAgo / (24 * 60)).toInt())
                },
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextMuted,
            )
            when {
                waking -> Text(stringResource(R.string.wake_running), style = MaterialTheme.typography.bodySmall, color = AppColors.Accent)
                wakeLockMinutes > 0 -> Text(
                    stringResource(R.string.wake_locked, wakeLockMinutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextMuted,
                )
            }
        }
        RoundIconButton(
            R.drawable.ms_refresh,
            stringResource(R.string.wake_action),
            enabled = canWake && !waking && wakeLockMinutes == 0,
            onClick = onWake,
        )
        Spacer(Modifier.width(8.dp))
        RoundIconButton(R.drawable.ms_settings, stringResource(R.string.action_settings), onClick = onSettings)
    }
}

@Composable
private fun RoundIconButton(@DrawableRes icon: Int, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
        modifier = Modifier.size(44.dp),
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(
                painterResource(icon),
                contentDescription = label,
                tint = if (enabled) AppColors.Text else AppColors.TextDisabled,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ErrorCard(error: HaError, onRetry: () -> Unit, onSettings: () -> Unit) {
    val (title, body) = when (error) {
        HaError.Unreachable -> R.string.error_offline_title to R.string.error_offline_body
        HaError.Unauthorized -> R.string.error_unauthorized_title to R.string.error_unauthorized_body
        HaError.NoVehicle -> R.string.error_vehicle_title to R.string.setup_err_vehicle
        HaError.CleartextBlocked -> R.string.error_offline_title to R.string.setup_err_cleartext
        else -> R.string.error_generic_title to R.string.error_generic_body
    }
    Surface(
        shape = CardShape,
        color = AppColors.ErrorSurface,
        border = BorderStroke(1.dp, AppColors.ErrorBorder),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = AppColors.StatusError)
            Text(stringResource(body), style = MaterialTheme.typography.bodyLarge, color = AppColors.Text)
            if (error == HaError.Unreachable) {
                Text(stringResource(R.string.error_offline_hint), style = MaterialTheme.typography.bodyLarge, color = AppColors.Text)
            }
            Button(
                onClick = if (error == HaError.Unauthorized) onSettings else onRetry,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(
                    stringResource(if (error == HaError.Unauthorized) R.string.action_open_settings else R.string.action_retry),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatteryCard(v: VehicleState, dimmed: Boolean) {
    val textColor = if (dimmed) AppColors.TextMuted else AppColors.Text
    Surface(shape = CardShape, color = AppColors.Surface, border = BorderStroke(1.dp, AppColors.Border)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.battery), style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            v.batteryPercent?.toString() ?: stringResource(R.string.value_unknown),
                            style = MaterialTheme.typography.displayLarge,
                            color = textColor,
                        )
                        Text(
                            "%",
                            style = MaterialTheme.typography.titleLarge,
                            color = AppColors.TextMuted,
                            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.range), style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
                    Text(
                        v.rangeKm?.let { stringResource(R.string.range_value, it) } ?: stringResource(R.string.value_unknown),
                        style = MaterialTheme.typography.headlineSmall,
                        color = textColor,
                    )
                }
            }
            BatteryBar(v.batteryPercent ?: 0, limitPercent = if (v.chargeLimit80 == true) 80 else null)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                v.locked?.let { locked ->
                    StatusChip(
                        if (locked) R.drawable.ms_lock else R.drawable.ms_lock_open,
                        stringResource(if (locked) R.string.status_locked else R.string.status_unlocked),
                    )
                }
                v.outsideTempC?.let { t ->
                    StatusChip(R.drawable.ms_thermostat, stringResource(R.string.status_outside_temp, Math.round(t).toString()))
                }
                v.pluggedIn?.let { plugged ->
                    val text = when {
                        v.charging == true -> R.string.status_charging
                        plugged -> R.string.status_plugged
                        else -> R.string.status_not_plugged
                    }
                    StatusChip(R.drawable.ms_power_off, stringResource(text), color = if (v.charging == true) AppColors.StatusOk else AppColors.Text)
                }
            }
        }
    }
}

@Composable
private fun BatteryBar(percent: Int, limitPercent: Int?) {
    Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Border)) {
            if (percent > 0) {
                Box(
                    Modifier.fillMaxWidth(percent.coerceIn(0, 100) / 100f).height(8.dp)
                        .clip(RoundedCornerShape(4.dp)).background(AppColors.BatteryBar),
                )
            }
        }
        if (limitPercent != null) {
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(limitPercent.toFloat()))
                Box(Modifier.width(2.dp).height(16.dp).background(AppColors.TextMuted))
                Spacer(Modifier.weight((100 - limitPercent).toFloat().coerceAtLeast(0.01f)))
            }
        }
    }
}

@Composable
private fun StatusChip(@DrawableRes icon: Int, text: String, color: Color = AppColors.Text) {
    Row(
        modifier = Modifier.clip(ChipShape).background(AppColors.SurfaceRaised).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

/** Subtitle and look of a tile while a command for it runs or just finished; null if none. */
private data class TileOverride(val text: Int, val color: Color, val busy: Boolean)

private fun overrideFor(tile: Tile, command: CommandPhase?): TileOverride? {
    if (command == null || command.action.tile != tile) return null
    return when (command) {
        is CommandPhase.Sending -> TileOverride(R.string.cmd_sending, AppColors.TextMuted, busy = true)
        is CommandPhase.Waiting -> TileOverride(waitingText(command.action), AppColors.TextMuted, busy = true)
        is CommandPhase.Succeeded -> TileOverride(okText(command.action), AppColors.StatusOk, busy = false)
        is CommandPhase.Failed -> TileOverride(R.string.cmd_failed, AppColors.StatusError, busy = false)
    }
}

@StringRes
private fun waitingText(a: Action): Int = when (a) {
    Action.CLIMATE_START -> R.string.cmd_wait_climate_start
    Action.CLIMATE_STOP -> R.string.cmd_wait_climate_stop
    Action.LOCK -> R.string.cmd_wait_lock
    Action.UNLOCK -> R.string.cmd_wait_unlock
    Action.CHARGE_LIMIT_ON -> R.string.cmd_wait_limit_on
    Action.CHARGE_LIMIT_OFF -> R.string.cmd_wait_limit_off
    Action.LIGHTS -> R.string.cmd_wait_lights
}

@StringRes
private fun okText(a: Action): Int = when (a) {
    Action.CLIMATE_START -> R.string.cmd_ok_climate_start
    Action.CLIMATE_STOP -> R.string.cmd_ok_climate_stop
    Action.LOCK -> R.string.cmd_ok_lock
    Action.UNLOCK -> R.string.cmd_ok_unlock
    Action.CHARGE_LIMIT_ON -> R.string.cmd_ok_limit_on
    Action.CHARGE_LIMIT_OFF -> R.string.cmd_ok_limit_off
    Action.LIGHTS -> R.string.cmd_ok_lights
}

@Composable
private fun TileGrid(
    v: VehicleState,
    ui: StartUi,
    enabled: Boolean,
    onAction: (Action) -> Unit,
    onUnlockRequest: () -> Unit,
) {
    val busy = ui.command is CommandPhase.Sending || ui.command is CommandPhase.Waiting || v.commandPending
    val offered = v.availableActions()

    // Climate
    val climateMinutes = v.climateMinutesLeft(ui.now)
    val climateOn = v.climateOn == true
    val climateAction = if (climateOn) Action.CLIMATE_STOP else Action.CLIMATE_START
    val climateSub = when {
        climateOn && climateMinutes != null && climateMinutes > 0 -> stringResource(R.string.tile_climate_running, climateMinutes)
        climateOn -> stringResource(R.string.tile_climate_done)
        else -> stringResource(R.string.tile_climate_ready)
    }

    // Doors
    val locked = v.locked != false
    val doorAction = if (locked) Action.UNLOCK else Action.LOCK

    // Charge limit
    val limitOn = v.chargeLimit80 == true
    val limitAction = if (limitOn) Action.CHARGE_LIMIT_OFF else Action.CHARGE_LIMIT_ON

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile(
                icon = R.drawable.ms_mode_fan,
                title = stringResource(R.string.tile_climate),
                subtitle = climateSub,
                active = climateOn,
                available = enabled && !busy && climateAction in offered,
                unavailableText = stringResource(unavailableText(climateAction, v, ui.error, busy)),
                override = overrideFor(Tile.CLIMATE, ui.command),
                onClick = { onAction(climateAction) },
                modifier = Modifier.weight(1f),
            )
            ActionTile(
                icon = if (locked) R.drawable.ms_lock_open else R.drawable.ms_lock,
                title = stringResource(if (locked) R.string.tile_unlock else R.string.tile_lock),
                subtitle = stringResource(if (locked) R.string.tile_unlock_sub else R.string.tile_lock_sub),
                active = false,
                available = enabled && !busy && doorAction in offered,
                unavailableText = stringResource(unavailableText(doorAction, v, ui.error, busy)),
                override = overrideFor(Tile.DOORS, ui.command),
                onClick = { if (doorAction == Action.UNLOCK) onUnlockRequest() else onAction(Action.LOCK) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile(
                icon = R.drawable.ms_battery_charging_80,
                title = stringResource(R.string.tile_charge_limit),
                subtitle = stringResource(if (limitOn) R.string.tile_charge_limit_on else R.string.tile_charge_limit_off),
                active = false,
                toggle = limitOn,
                available = enabled && !busy && limitAction in offered,
                unavailableText = stringResource(unavailableText(limitAction, v, ui.error, busy)),
                override = overrideFor(Tile.CHARGE_LIMIT, ui.command),
                onClick = { onAction(limitAction) },
                modifier = Modifier.weight(1f),
            )
            ActionTile(
                icon = R.drawable.ms_lightbulb,
                title = stringResource(R.string.tile_lights),
                subtitle = stringResource(R.string.tile_lights_sub),
                active = false,
                available = enabled && !busy && Action.LIGHTS in offered,
                unavailableText = stringResource(unavailableText(Action.LIGHTS, v, ui.error, busy)),
                override = overrideFor(Tile.LIGHTS, ui.command),
                onClick = { onAction(Action.LIGHTS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Why a tile cannot be used right now. */
@StringRes
private fun unavailableText(action: Action, v: VehicleState, error: HaError?, busy: Boolean): Int = when {
    error != null -> R.string.tile_offline
    !v.remoteEnabled -> R.string.tile_blocked
    busy -> R.string.tile_busy
    action == Action.CLIMATE_START && v.batteryPercent != null && v.batteryPercent <= 20 -> R.string.tile_battery_low
    else -> R.string.tile_unavailable
}

/** Which actions HA currently offers (button not "unavailable"), by action. */
private fun VehicleState.availableActions(): Set<Action> = Action.entries.filter { a ->
    available.any { it.endsWith(buttonSuffix(a)) }
}.toSet()

private fun buttonSuffix(a: Action): String = when (a) {
    Action.CLIMATE_START -> "_vorklimatisierung_starten"
    Action.CLIMATE_STOP -> "_vorklimatisierung_stoppen"
    Action.LOCK -> "_turen_verriegeln"
    Action.UNLOCK -> "_turen_entriegeln"
    Action.CHARGE_LIMIT_ON -> "_charge_limit_80_on"
    Action.CHARGE_LIMIT_OFF -> "_charge_limit_80_off"
    Action.LIGHTS -> "_standlicht"
}

@Composable
private fun ActionTile(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    active: Boolean,
    available: Boolean,
    unavailableText: String,
    override: TileOverride?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    toggle: Boolean? = null,
) {
    val disabledLook = !available && override == null
    val background = when {
        active -> AppColors.Accent
        disabledLook -> Color(0xFF15181A)
        else -> AppColors.Surface
    }
    val content = when {
        active -> AppColors.OnAccent
        disabledLook -> AppColors.TextDisabled
        else -> AppColors.Text
    }
    val subColor = when {
        override != null && !active -> override.color
        active -> AppColors.OnAccent
        disabledLook -> AppColors.TextDisabled
        else -> AppColors.TextMuted
    }
    val sub = override?.let { stringResource(it.text) } ?: if (disabledLook && !active) unavailableText else subtitle
    Surface(
        onClick = onClick,
        enabled = available,
        shape = CardShape,
        color = background,
        border = if (active) null else BorderStroke(1.dp, if (disabledLook) Color(0xFF23272B) else AppColors.Border),
        modifier = modifier.fillMaxHeight().heightIn(min = 132.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(28.dp))
                Spacer(Modifier.weight(1f))
                if (toggle != null) ToggleIndicator(toggle, dimmed = disabledLook)
            }
            Spacer(Modifier.weight(1f).heightIn(min = 28.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = content)
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = subColor,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun ToggleIndicator(on: Boolean, dimmed: Boolean) {
    val track = when {
        dimmed -> AppColors.SurfaceRaised
        on -> AppColors.Accent
        else -> AppColors.SurfaceRaised
    }
    Box(
        Modifier.size(width = 40.dp, height = 24.dp).clip(RoundedCornerShape(12.dp)).background(track).padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(if (on && !dimmed) AppColors.OnAccent else AppColors.TextDisabled))
    }
}

@Composable
private fun NextClimateRow(text: String?, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = AppColors.Surface, border = BorderStroke(1.dp, AppColors.Border)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(R.drawable.ms_schedule), contentDescription = null, tint = AppColors.TextMuted, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.sched_title), style = MaterialTheme.typography.bodyMedium, color = AppColors.Text)
                Text(
                    text?.let { stringResource(R.string.next_climate) + ": " + it } ?: stringResource(R.string.sched_open),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextMuted,
                )
            }
            Icon(painterResource(R.drawable.ms_chevron_right), contentDescription = null, tint = AppColors.TextMuted, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ConnectionLine(error: HaError?, hasData: Boolean) {
    Row(
        Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val (dot, text) = when {
            error != null -> AppColors.StatusError to R.string.not_connected
            hasData -> AppColors.StatusOk to R.string.connected_home
            else -> AppColors.TextDisabled to R.string.connecting_home
        }
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(stringResource(text), style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnlockSheet(bottomInset: androidx.compose.ui.unit.Dp, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = AppColors.Surface) {
        Column(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(AppColors.SurfaceRaised),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ms_lock_open), contentDescription = null, tint = AppColors.Text, modifier = Modifier.size(30.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.unlock_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = AppColors.Text,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.unlock_body), style = MaterialTheme.typography.bodyLarge, color = AppColors.TextMuted)
            }
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.unlock_confirm), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AppColors.BorderStrong),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.action_cancel), color = AppColors.Text, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
