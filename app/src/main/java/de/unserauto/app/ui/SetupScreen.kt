package de.unserauto.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import de.unserauto.app.R
import de.unserauto.app.ui.theme.AccentChoice
import de.unserauto.app.ui.theme.AppColors
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription

@Composable
fun SetupScreen(
    form: SetupForm,
    isSettings: Boolean,
    onConnect: (url: String, token: String, name: String) -> Unit,
    onCancel: () -> Unit,
    onDisconnect: () -> Unit,
    accent: AccentChoice,
    onAccentChange: (AccentChoice) -> Unit,
) {
    var url by rememberSaveable { mutableStateOf(form.url) }
    var name by rememberSaveable { mutableStateOf(form.name) }
    // The token is deliberately not saveable: it must not end up in the saved instance state.
    var token by androidx.compose.runtime.remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(if (isSettings) R.string.settings_title else R.string.setup_title),
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.Text,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        )
        Text(stringResource(R.string.setup_intro), style = MaterialTheme.typography.bodyLarge, color = AppColors.TextMuted)

        Field(
            value = url,
            onValueChange = { url = it },
            label = stringResource(R.string.setup_url),
            keyboardType = KeyboardType.Uri,
        )
        Field(
            value = token,
            onValueChange = { token = it },
            label = stringResource(R.string.setup_token),
            keyboardType = KeyboardType.Password,
            secret = true,
        )
        Text(
            stringResource(if (form.hasStoredToken) R.string.setup_token_keep else R.string.setup_token_hint),
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.TextMuted,
        )
        Field(
            value = name,
            onValueChange = { name = it.take(30) },
            label = stringResource(R.string.setup_name),
            keyboardType = KeyboardType.Text,
        )

        ColorPicker(accent, onAccentChange)

        form.error?.let { error ->
            Text(
                stringResource(error.message()),
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.StatusError,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.ErrorSurface, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            )
        }

        Button(
            onClick = { onConnect(url, token, name) },
            enabled = !form.busy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (form.busy) {
                CircularProgressIndicator(color = AppColors.OnAccent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Text(stringResource(if (isSettings) R.string.setup_save else R.string.setup_connect), style = MaterialTheme.typography.labelLarge)
            }
        }

        if (isSettings) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AppColors.BorderStrong),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(stringResource(R.string.action_cancel), color = AppColors.Text, style = MaterialTheme.typography.labelLarge)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDisconnect) {
                    Text(stringResource(R.string.setup_disconnect), color = AppColors.StatusError)
                }
            }
        }

        Text(stringResource(R.string.setup_privacy), style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
    }
}

@Composable
private fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    secret: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrectEnabled = false),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = AppColors.Text,
            unfocusedTextColor = AppColors.Text,
            focusedBorderColor = AppColors.Accent,
            unfocusedBorderColor = AppColors.BorderStrong,
            focusedLabelColor = AppColors.Accent,
            unfocusedLabelColor = AppColors.TextMuted,
            cursorColor = AppColors.Accent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColorPicker(selected: AccentChoice, onSelect: (AccentChoice) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.setup_color), style = MaterialTheme.typography.bodyMedium, color = AppColors.Text)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
            AccentChoice.entries.forEach { choice ->
                val label = stringResource(choice.label())
                val isSelected = choice == selected
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(2.dp, if (isSelected) AppColors.Text else androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(choice.accent)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(choice) })
                        .semantics { contentDescription = label },
                )
            }
        }
    }
}

private fun AccentChoice.label(): Int = when (this) {
    AccentChoice.PETROL -> R.string.color_petrol
    AccentChoice.YELLOW -> R.string.color_yellow
    AccentChoice.COPPER -> R.string.color_copper
    AccentChoice.GREEN -> R.string.color_green
    AccentChoice.RED -> R.string.color_red
    AccentChoice.WHITE -> R.string.color_white
}

private fun SetupError.message(): Int = when (this) {
    SetupError.INVALID_URL -> R.string.setup_err_url
    SetupError.TOKEN_MISSING -> R.string.setup_err_token
    SetupError.UNAUTHORIZED -> R.string.setup_err_unauthorized
    SetupError.UNREACHABLE -> R.string.setup_err_unreachable
    SetupError.CLEARTEXT -> R.string.setup_err_cleartext
    SetupError.NO_VEHICLE -> R.string.setup_err_vehicle
    SetupError.BAD_RESPONSE -> R.string.setup_err_response
}
