package de.unserauto.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.unserauto.app.ui.StartScreen
import de.unserauto.app.ui.VehicleState
import de.unserauto.app.ui.theme.UnserAutoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            UnserAutoTheme {
                // Sample values until the Home Assistant connection exists.
                StartScreen(state = VehicleState.Sample, isPreview = true)
            }
        }
    }
}
