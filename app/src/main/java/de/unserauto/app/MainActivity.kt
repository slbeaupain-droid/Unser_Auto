package de.unserauto.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.unserauto.app.ui.Action
import de.unserauto.app.ui.AppViewModel
import de.unserauto.app.ui.SetupScreen
import de.unserauto.app.ui.StartScreen
import de.unserauto.app.ui.StartUi
import de.unserauto.app.ui.UnlockSheet
import de.unserauto.app.ui.theme.AppColors
import de.unserauto.app.ui.theme.UnserAutoTheme
import java.time.Instant
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            UnserAutoTheme { App() }
        }
    }
}

@Composable
private fun App(vm: AppViewModel = viewModel()) {
    val form = vm.setup
    if (form != null) {
        val isSettings = form.hasStoredToken
        BackHandler(enabled = isSettings) { vm.closeSettings() }
        SetupScreen(
            form = form,
            isSettings = isSettings,
            onConnect = vm::connect,
            onCancel = vm::closeSettings,
            onDisconnect = vm::disconnect,
            accent = AppColors.accentChoice,
            onAccentChange = vm::setAccent,
        )
        return
    }

    var now by remember { mutableStateOf(Instant.now()) }
    var confirmUnlock by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh only while the app is visible; the car data changes about once a minute.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                vm.refresh()
                delay(AppViewModel.REFRESH_INTERVAL_MS)
            }
        }
    }
    // Clock for the climate timer and for hiding finished command results.
    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            vm.expireFinishedCommand(now)
            delay(5_000)
        }
    }

    StartScreen(
        ui = StartUi(
            name = vm.vehicleName,
            vehicle = vm.vehicle,
            error = vm.connectionError,
            command = vm.command,
            now = now,
            waking = vm.waking,
            wakeLockMinutes = vm.wakeLockMinutesLeft(now.toEpochMilli()),
        ),
        onRefresh = vm::refreshNow,
        onWake = vm::wake,
        onSettings = vm::openSettings,
        onAction = vm::send,
        onUnlockRequest = { confirmUnlock = true },
    )

    if (confirmUnlock) {
        UnlockSheet(
            onConfirm = {
                confirmUnlock = false
                vm.send(Action.UNLOCK)
            },
            onDismiss = { confirmUnlock = false },
        )
    }
}
