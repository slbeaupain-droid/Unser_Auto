package de.unserauto.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.unserauto.app.R
import de.unserauto.app.ui.theme.AppColors
import de.unserauto.app.ui.theme.UnserAutoTheme

/** What the start screen shows. Filled from Home Assistant later; [Sample] until then. */
data class VehicleState(
    val minutesSinceUpdate: Int,
    val batteryPercent: Int,
    val rangeKm: Int,
    val locked: Boolean,
    val insideTempC: Int,
    val pluggedIn: Boolean,
    val climateMinutesLeft: Int?,
    val chargeLimitOn: Boolean,
    val nextClimate: String?,
) {
    companion object {
        val Sample = VehicleState(
            minutesSinceUpdate = 2,
            batteryPercent = 78,
            rangeKm = 312,
            locked = true,
            insideTempC = 6,
            pluggedIn = false,
            climateMinutesLeft = 14,
            chargeLimitOn = true,
            nextClimate = "Montag, 7:15 Uhr",
        )
    }
}

private val CardShape = RoundedCornerShape(20.dp)
private val ChipShape = RoundedCornerShape(10.dp)

@Composable
fun StartScreen(state: VehicleState, isPreview: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(state.minutesSinceUpdate)
        BatteryCard(state)
        TileGrid(state)
        state.nextClimate?.let { NextClimateRow(it) }
        Spacer(Modifier.height(8.dp))
        ConnectionLine(isPreview)
    }
}

@Composable
private fun Header(minutesSinceUpdate: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.default_vehicle_name),
                style = MaterialTheme.typography.titleLarge,
                color = AppColors.Text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.updated_minutes_ago, minutesSinceUpdate),
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextMuted,
            )
        }
        RoundIconButton(R.drawable.ms_refresh, stringResource(R.string.action_refresh)) {}
        Spacer(Modifier.width(8.dp))
        RoundIconButton(R.drawable.ms_settings, stringResource(R.string.action_settings)) {}
    }
}

@Composable
private fun RoundIconButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
        modifier = Modifier.size(44.dp),
    ) {
        IconButton(onClick = onClick) {
            Icon(painterResource(icon), contentDescription = label, tint = AppColors.Text, modifier = Modifier.size(22.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatteryCard(state: VehicleState) {
    Surface(shape = CardShape, color = AppColors.Surface, border = BorderStroke(1.dp, AppColors.Border)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.battery), style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${state.batteryPercent}", style = MaterialTheme.typography.displayLarge, color = AppColors.Text)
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
                        stringResource(R.string.range_value, state.rangeKm),
                        style = MaterialTheme.typography.headlineSmall,
                        color = AppColors.Text,
                    )
                }
            }
            BatteryBar(state.batteryPercent, limitPercent = if (state.chargeLimitOn) 80 else null)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(
                    if (state.locked) R.drawable.ms_lock else R.drawable.ms_lock_open,
                    stringResource(if (state.locked) R.string.status_locked else R.string.status_unlocked),
                )
                StatusChip(R.drawable.ms_thermostat, stringResource(R.string.status_inside_temp, state.insideTempC))
                StatusChip(
                    R.drawable.ms_power_off,
                    stringResource(if (state.pluggedIn) R.string.status_plugged else R.string.status_not_plugged),
                )
            }
        }
    }
}

@Composable
private fun BatteryBar(percent: Int, limitPercent: Int?) {
    Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Border)) {
            Box(
                Modifier.fillMaxWidth(percent.coerceIn(0, 100) / 100f).height(8.dp)
                    .clip(RoundedCornerShape(4.dp)).background(AppColors.BatteryBar),
            )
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
private fun StatusChip(@DrawableRes icon: Int, text: String) {
    Row(
        modifier = Modifier.clip(ChipShape).background(AppColors.SurfaceRaised).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = AppColors.Text, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = AppColors.Text)
    }
}

@Composable
private fun TileGrid(state: VehicleState) {
    val climateRunning = state.climateMinutesLeft != null
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile(
                icon = R.drawable.ms_mode_fan,
                title = stringResource(R.string.tile_climate),
                subtitle = if (climateRunning) {
                    stringResource(R.string.tile_climate_running, state.climateMinutesLeft ?: 0)
                } else {
                    stringResource(R.string.tile_climate_ready)
                },
                active = climateRunning,
                modifier = Modifier.weight(1f),
            )
            ActionTile(
                icon = if (state.locked) R.drawable.ms_lock_open else R.drawable.ms_lock,
                title = stringResource(if (state.locked) R.string.tile_unlock else R.string.tile_lock),
                subtitle = stringResource(if (state.locked) R.string.tile_unlock_sub else R.string.tile_lock_sub),
                active = false,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile(
                icon = R.drawable.ms_battery_charging_80,
                title = stringResource(R.string.tile_charge_limit),
                subtitle = stringResource(if (state.chargeLimitOn) R.string.tile_charge_limit_on else R.string.tile_charge_limit_off),
                active = false,
                toggle = state.chargeLimitOn,
                modifier = Modifier.weight(1f),
            )
            ActionTile(
                icon = R.drawable.ms_lightbulb,
                title = stringResource(R.string.tile_lights),
                subtitle = stringResource(R.string.tile_lights_sub),
                active = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ActionTile(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    toggle: Boolean? = null,
    onClick: () -> Unit = {},
) {
    val background = if (active) AppColors.Accent else AppColors.Surface
    val content = if (active) AppColors.OnAccent else AppColors.Text
    val subContent = if (active) AppColors.OnAccent else AppColors.TextMuted
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = background,
        border = if (active) null else BorderStroke(1.dp, AppColors.Border),
        modifier = modifier.heightIn(min = 132.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(28.dp))
                Spacer(Modifier.weight(1f))
                if (toggle != null) ToggleIndicator(toggle)
            }
            Spacer(Modifier.height(28.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = content)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subContent)
        }
    }
}

@Composable
private fun ToggleIndicator(on: Boolean) {
    Box(
        Modifier.size(width = 40.dp, height = 24.dp).clip(RoundedCornerShape(12.dp))
            .background(if (on) AppColors.Accent else AppColors.SurfaceRaised)
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(if (on) AppColors.OnAccent else AppColors.TextDisabled))
    }
}

@Composable
private fun NextClimateRow(whenText: String) {
    Surface(
        onClick = {},
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(R.drawable.ms_schedule), contentDescription = null, tint = AppColors.TextMuted, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.next_climate), style = MaterialTheme.typography.bodyMedium, color = AppColors.Text)
                Text(whenText, style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
            }
            Icon(painterResource(R.drawable.ms_chevron_right), contentDescription = null, tint = AppColors.TextMuted, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ConnectionLine(isPreview: Boolean) {
    Row(
        Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val dot: Color = if (isPreview) AppColors.TextDisabled else AppColors.StatusOk
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(
            stringResource(if (isPreview) R.string.preview_notice else R.string.connected_home),
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.TextMuted,
        )
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun StartScreenPreview() {
    UnserAutoTheme { StartScreen(VehicleState.Sample, isPreview = true) }
}
