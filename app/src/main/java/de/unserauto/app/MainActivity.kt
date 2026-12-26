package de.unserauto.app

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import de.unserauto.app.R
import de.unserauto.app.ui.Action
import de.unserauto.app.ui.AppViewModel
import de.unserauto.app.ui.FailureDialog
import de.unserauto.app.ui.ScheduleEditScreen
import de.unserauto.app.ui.ScheduleListScreen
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

/** Since Android 17, reaching the home network needs this runtime permission. */
private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_SDK = 37

@Composable
private fun App(vm: AppViewModel = viewModel()) {
    LocalNetworkPermission(onGranted = vm::refreshNow)
    AppContent(vm)
    vm.failure?.let { FailureDialog(it, onDismiss = vm::dismissFailure) }
}

@Composable
private fun LocalNetworkPermission(onGranted: () -> Unit) {
    if (Build.VERSION.SDK_INT < LOCAL_NETWORK_SDK) return
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(context.checkSelfPermission(LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED)
    }
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        denied = !ok
        if (ok) onGranted()
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(LOCAL_NETWORK) }
    if (denied) {
        AlertDialog(
            onDismissRequest = { denied = false },
            containerColor = AppColors.Surface,
            title = { Text(stringResource(R.string.lan_title), color = AppColors.Text) },
            text = { Text(stringResource(R.string.lan_body), color = AppColors.TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    denied = false
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                }) { Text(stringResource(R.string.action_open_settings), color = AppColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { denied = false }) { Text(stringResource(R.string.action_cancel), color = AppColors.Text) }
            },
        )
    }
}

@Composable
private fun AppContent(vm: AppViewModel) {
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

    val editing = vm.editing
    if (editing != null) {
        BackHandler { vm.closeSchedules() }
        ScheduleEditScreen(
            initial = editing,
            isNew = vm.schedules?.none { it.slot == editing.slot } != false,
            busy = vm.scheduleBusy,
            error = vm.scheduleError,
            onBack = vm::closeSchedules,
            onSave = vm::saveSchedule,
            onDelete = vm::deleteSchedule,
        )
        return
    }
    if (vm.showSchedules) {
        BackHandler { vm.closeSchedules() }
        ScheduleListScreen(
            schedules = vm.schedules,
            freeSlot = vm.freeSlot,
            busy = vm.scheduleBusy,
            error = vm.scheduleError,
            onBack = vm::closeSchedules,
            onNew = vm::newSchedule,
            onEdit = vm::editSchedule,
            onToggle = vm::setScheduleActive,
        )
        return
    }

    var now by remember { mutableStateOf(Instant.now()) }
    var confirmUnlock by remember { mutableStateOf(false) }
    // Measured here, outside the sheet: inside its own window the bar height can read as 0.
    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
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
        onSchedules = vm::openSchedules,
    )

    if (confirmUnlock) {
        UnlockSheet(
            bottomInset = navBarHeight,
            onConfirm = {
                confirmUnlock = false
                vm.send(Action.UNLOCK)
            },
            onDismiss = { confirmUnlock = false },
        )
    }
}
