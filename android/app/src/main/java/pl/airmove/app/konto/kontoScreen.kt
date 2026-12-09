package pl.airmove.app.konto

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.auth.Logowanie

//TYMCZASOWY ekran do testu logowania - osoba od konta podmieni go na ekran z figmy
@Composable
fun KontoScreen() {
    var zalogowany by remember { mutableStateOf(Logowanie.czyZalogowany()) }
    var email by remember { mutableStateOf("") }
    var haslo by remember { mutableStateOf("") }
    var napis by remember { mutableStateOf("") }
    val zakres = rememberCoroutineScope()

    //po zalogowaniu pobiera dane konta z backendu - sprawdza, czy token dziala
    LaunchedEffect(zalogowany) {
        if (zalogowany) {
            try {
                val konto = ApiClient.api.mojeKonto()
                napis = "Zalogowany: " + konto.imie + " (" + konto.email + "), rola: " + konto.rola
            } catch (e: Exception) {
                napis = "blad backendu: " + e.message
            }
        }
    }

    Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (zalogowany) {
            Text(napis)
            Button(onClick = {
                Logowanie.wyloguj()
                zalogowany = false
                napis = ""
            }) { Text("Wyloguj") }
        } else {
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
            OutlinedTextField(
                value = haslo,
                onValueChange = { haslo = it },
                label = { Text("Haslo") },
                visualTransformation = PasswordVisualTransformation()  //kropki zamiast liter
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    zakres.launch {
                        try {
                            Logowanie.zaloguj(email, haslo)
                            zalogowany = true
                        } catch (e: Exception) {
                            napis = Logowanie.komunikatBledu(e)
                        }
                    }
                }) { Text("Zaloguj") }
                OutlinedButton(onClick = {
                    zakres.launch {
                        try {
                            Logowanie.zarejestruj(email, haslo)
                            zalogowany = true
                        } catch (e: Exception) {
                            napis = Logowanie.komunikatBledu(e)
                        }
                    }
                }) { Text("Zarejestruj") }
            }
            Text(napis, color = MaterialTheme.colorScheme.error)
        }
    }
}