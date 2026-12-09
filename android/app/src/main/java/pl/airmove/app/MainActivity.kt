package pl.airmove.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pl.airmove.app.nawigacja.AppNavigation
import pl.airmove.app.ui.theme.AirMoveTheme

//start aplikacji - odpala motyw i dolna nawigacje z zakladkami
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AirMoveTheme {
                AppNavigation()
            }
        }
    }
}