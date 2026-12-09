package pl.airmove.app.pogoda

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pl.airmove.app.data.api.ApiClient

@Composable
fun PogodaScreen() {
    //napis na ekranie - zmienia sie jak przyjdzie odpowiedz z serwera
    var napis by remember { mutableStateOf("Lacze z serwerem...") }

    //tymczasowy test polaczenia z backendem - odpala sie raz po wejsciu na ekran
    LaunchedEffect(Unit) {
        try {
            //test - rzeszow, pierwsza godzina prognozy
            val dane = ApiClient.api.daneMiejsca(50.04, 22.0)
            val teraz = dane.godziny[0]
            napis = "godzina: " + teraz.godzinaKrotko() +
                    "\ntemp odczuwalna: " + teraz.tempOdczuwalna +
                    "\npm2.5: " + teraz.pm25 +
                    "\naktualne: " + dane.aktualne
        } catch (e: Exception) {
            napis = "blad: " + e.message //np. jak backend nie jest wlaczony
        }
    }

    Column(modifier = Modifier.padding(24.dp)) {
        Text("Pogoda")
        Text(napis)
    }
}