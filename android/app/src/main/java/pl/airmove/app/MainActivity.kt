package pl.airmove.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import pl.airmove.app.nawigacja.AppNavigation
import pl.airmove.app.ui.theme.AirMoveTheme
import pl.airmove.app.ui.theme.Wyglad

//start aplikacji - odpala motyw i dolna nawigacje z zakladkami
class MainActivity : ComponentActivity() {

    //okienko z pytaniem o zgode na powiadomienia (android 13+)
    private val zgodaNaPowiadomienia = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Wyglad.wczytaj(applicationContext)

        //pyta o zgode tylko raz - jak user juz zgodzil sie albo odmowil, okienko sie nie pokaze
        if (Build.VERSION.SDK_INT >= 33) {
            zgodaNaPowiadomienia.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            AirMoveTheme {
                AppNavigation()
            }
        }
    }
}