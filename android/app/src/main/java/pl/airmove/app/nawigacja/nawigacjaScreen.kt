package pl.airmove.app.nawigacja

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import pl.airmove.app.konto.KontoScreen
import pl.airmove.app.mapa.MapaScreen
import pl.airmove.app.pogoda.PogodaScreen

//3 zakladki na dole ekranu
enum class Zakladka(val nazwa: String, val ikona: ImageVector) {
    POGODA("Pogoda", Icons.Filled.Home),
    MAPA("Mapa", Icons.Filled.Place),
    KONTO("Konto", Icons.Filled.Person)
}

@Composable
fun AppNavigation() {
    //ktora zakladka jest wybrana - rememberSaveable pamieta ja np. po obrocie telefonu
    var wybrana by rememberSaveable { mutableStateOf(Zakladka.POGODA) }
    var ukryjPasek by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            if (!ukryjPasek) NavigationBar {
                for (zakladka in Zakladka.values()) {
                    NavigationBarItem(
                        selected = wybrana == zakladka,
                        onClick = { wybrana = zakladka },
                        icon = { Icon(zakladka.ikona, contentDescription = zakladka.nazwa) },
                        label = { Text(zakladka.nazwa) }
                    )
                }
            }
        }
    ) { odstep ->
        //odstep - zeby ekran nie wchodzil pod pasek na dole i na gorze
        Box(modifier = Modifier.padding(odstep)) {
            when (wybrana) {
                Zakladka.POGODA -> PogodaScreen()
                Zakladka.MAPA -> MapaScreen()
                Zakladka.KONTO -> KontoScreen(onPodstrona = { ukryjPasek = it })
            }
        }
    }
}