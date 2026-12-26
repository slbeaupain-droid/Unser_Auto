package de.unserauto.app.ui

import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.unserauto.app.R
import de.unserauto.app.data.CommandFailure
import de.unserauto.app.ui.theme.AppColors

/** Says what did not work, why, and what to do. Stays until the user closes it. */
@Composable
fun FailureDialog(notice: FailureNotice, onDismiss: () -> Unit) {
    val name = stringResource(notice.action?.nameText() ?: R.string.name_wake)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        title = {
            Text(
                stringResource(if (notice.reason.outcomeUnknown) R.string.fail_title_unknown else R.string.fail_title, name),
                style = MaterialTheme.typography.titleLarge,
                color = AppColors.Text,
            )
        },
        text = {
            Text(stringResource(notice.reason.text()), style = MaterialTheme.typography.bodyLarge, color = AppColors.Text)
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok), color = AppColors.Accent) }
        },
    )
}

@StringRes
private fun Action.nameText(): Int = when (this) {
    Action.CLIMATE_START -> R.string.name_climate_start
    Action.CLIMATE_STOP -> R.string.name_climate_stop
    Action.LOCK -> R.string.tile_lock
    Action.UNLOCK -> R.string.tile_unlock
    Action.CHARGE_LIMIT_ON -> R.string.name_limit_on
    Action.CHARGE_LIMIT_OFF -> R.string.name_limit_off
    Action.LIGHTS -> R.string.tile_lights
}

@StringRes
private fun CommandFailure.text(): Int = when (this) {
    CommandFailure.DOOR_OPEN -> R.string.fail_door_open
    CommandFailure.DOOR_OPEN_OR_KEY -> R.string.fail_door_open_or_key
    CommandFailure.KEY_INSIDE -> R.string.fail_key_inside
    CommandFailure.ENGINE_RUNNING -> R.string.fail_engine_running
    CommandFailure.ALREADY_DONE -> R.string.fail_already_done
    CommandFailure.WAIT_BEFORE_RESEND -> R.string.fail_wait
    CommandFailure.CAR_COMMUNICATION -> R.string.fail_car_communication
    CommandFailure.RATE_LIMIT -> R.string.fail_rate_limit
    CommandFailure.PRIVACY -> R.string.fail_privacy
    CommandFailure.NOT_COMPATIBLE -> R.string.fail_not_compatible
    CommandFailure.REFUSED -> R.string.fail_refused
    CommandFailure.TIMEOUT -> R.string.fail_timeout
    CommandFailure.UNCLEAR -> R.string.fail_unclear
    CommandFailure.BUSY -> R.string.fail_busy
    CommandFailure.BLOCKED -> R.string.remote_disabled
    CommandFailure.NOT_SENT -> R.string.fail_not_sent
    CommandFailure.UNAUTHORIZED -> R.string.error_unauthorized_body
    CommandFailure.UNREACHABLE -> R.string.fail_unreachable
}
