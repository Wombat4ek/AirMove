package pl.airmove.app.konto

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.launch
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.auth.Logowanie
import pl.airmove.app.data.model.EdycjaKonta
import pl.airmove.app.data.model.Konto

private enum class Edycja { IMIE, TELEFON, HASLO, USUN }

@Composable
fun BezpieczenstwoScreen(onWstecz: () -> Unit, onKontoUsuniete: () -> Unit) {
    val k = kk()
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()

    var konto by remember { mutableStateOf<Konto?>(null) }
    var blad by remember { mutableStateOf<String?>(null) }
    var odswiez by remember { mutableIntStateOf(0) }
    var edycja by remember { mutableStateOf<Edycja?>(null) }

    LaunchedEffect(odswiez) {
        blad = null
        try {
            konto = ApiClient.api.mojeKonto()
        } catch (e: Exception) {
            blad = bladApi(e)
        }
    }

    SzkieletPodstrony(nadtytul = "Konto", tytul = "Dane i bezpieczeństwo", onWstecz = onWstecz) {
        if (blad != null) {
            KartaBledu(blad!!) { odswiez++ }
            return@SzkieletPodstrony
        }
        val kt = konto
        if (kt == null) {
            Ladowanie()
            return@SzkieletPodstrony
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp), odstep = PaddingValues(horizontal = 13.dp, vertical = 4.dp)) {
            WierszMenu(Ikony.ludzik, "Imię", kt.imie, { edycja = Edycja.IMIE })
            //email to login w firebase - bez edycji
            WierszMenu(Ikony.mail, "Adres e-mail", kt.email, onClick = null)
            WierszMenu(Ikony.telefon, "Numer telefonu", kt.telefon ?: "Nie podano", { edycja = Edycja.TELEFON })
            WierszMenu(Ikony.klodka, "Zmień hasło", "Wymaga podania obecnego hasła", { edycja = Edycja.HASLO }, linia = false)
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Ikona(Ikony.tarcza, k.akcent, 22.dp)
                Column {
                    Napis("Twoje dane są bezpieczne", 9f, k.tekst, 800)
                    Napis("Lokalizacja jest zapisywana wyłącznie za Twoją zgodą.", 7f, k.szary, 500, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp), odstep = PaddingValues(horizontal = 13.dp, vertical = 4.dp)) {
            WierszMenu(Ikony.kosz, "Usuń konto", "Usuwa konto i wszystkie Twoje dane", { edycja = Edycja.USUN }, czerwony = true, linia = false)
        }
    }

    val kt = konto
    when (edycja) {
        Edycja.IMIE -> OknoTekstu(
            tytul = "Zmień imię",
            poczatek = kt?.imie ?: "",
            podpowiedz = "Imię",
            maks = 50,
            onZamknij = { edycja = null },
            onZapisz = { nowe, koniec ->
                zakres.launch {
                    try {
                        konto = ApiClient.api.edytujKonto(EdycjaKonta(imie = nowe))
                        komunikat("Zapisano imię")
                        edycja = null
                    } catch (e: Exception) {
                        koniec(bladApi(e))
                    }
                }
            }
        )
        Edycja.TELEFON -> OknoTekstu(
            tytul = "Numer telefonu",
            poczatek = kt?.telefon ?: "",
            podpowiedz = "np. +48 500 200 100",
            klawiatura = KeyboardType.Phone,
            opis = "Zostaw puste, żeby usunąć numer.",
            onZamknij = { edycja = null },
            onZapisz = { nowe, koniec ->
                zakres.launch {
                    try {
                        konto = ApiClient.api.edytujKonto(EdycjaKonta(telefon = nowe))
                        komunikat("Zapisano numer telefonu")
                        edycja = null
                    } catch (e: Exception) {
                        koniec(bladApi(e))
                    }
                }
            }
        )
        Edycja.HASLO -> OknoHasla(
            onZamknij = { edycja = null },
            onGotowe = {
                komunikat("Hasło zostało zmienione")
                edycja = null
            }
        )
        Edycja.USUN -> AlertDialog(
            onDismissRequest = { edycja = null },
            containerColor = k.karta,
            shape = RoundedCornerShape(22.dp),
            icon = { IkonaMenu(Ikony.kosz, czerwona = true) },
            title = { Napis("Usunąć konto?", 15f, k.tekst, 800) },
            text = { Napis("Konto, ulubione miejsca, dziennik i ustawienia zostaną usunięte na zawsze. Tej operacji nie można cofnąć.", 8f, k.szary, 500) },
            confirmButton = {
                TextButton(onClick = {
                    zakres.launch {
                        try {
                            ApiClient.api.usunKonto()
                            komunikat("Konto zostało usunięte")
                            edycja = null
                            onKontoUsuniete()
                        } catch (e: Exception) {
                            komunikat(bladApi(e))
                        }
                    }
                }) { Napis("Usuń", 9f, k.czerwony, 800) }
            },
            dismissButton = { TextButton(onClick = { edycja = null }) { Napis("Anuluj", 9f, k.szary, 800) } }
        )
        null -> {}
    }
}

@Composable
private fun OknoTekstu(
    tytul: String,
    poczatek: String,
    podpowiedz: String,
    onZamknij: () -> Unit,
    onZapisz: (String, (String) -> Unit) -> Unit,
    maks: Int = 20,
    klawiatura: KeyboardType = KeyboardType.Text,
    opis: String? = null,
) {
    val k = kk()
    var tekst by remember { mutableStateOf(poczatek) }
    var blad by remember { mutableStateOf<String?>(null) }
    var zapisywanie by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onZamknij,
        containerColor = k.karta,
        shape = RoundedCornerShape(22.dp),
        title = { Napis(tytul, 15f, k.tekst, 800) },
        text = {
            Column {
                PoleTekstowe(tekst, { tekst = it.take(maks) }, podpowiedz, klawiatura = klawiatura)
                if (opis != null) {
                    Napis(opis, 7f, k.szary, 500, modifier = Modifier.padding(top = 6.dp))
                }
                if (blad != null) {
                    Napis(blad!!, 8f, k.czerwony, 700, modifier = Modifier.padding(top = 6.dp))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !zapisywanie, onClick = {
                zapisywanie = true
                blad = null
                onZapisz(tekst.trim()) {
                    blad = it
                    zapisywanie = false
                }
            }) { Napis("Zapisz", 9f, k.akcentTekst, 800) }
        },
        dismissButton = { TextButton(onClick = onZamknij) { Napis("Anuluj", 9f, k.szary, 800) } }
    )
}

@Composable
private fun OknoHasla(onZamknij: () -> Unit, onGotowe: () -> Unit) {
    val k = kk()
    val zakres = rememberCoroutineScope()
    var obecne by remember { mutableStateOf("") }
    var nowe by remember { mutableStateOf("") }
    var powtorz by remember { mutableStateOf("") }
    var blad by remember { mutableStateOf<String?>(null) }
    var zapisywanie by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onZamknij,
        containerColor = k.karta,
        shape = RoundedCornerShape(22.dp),
        title = { Napis("Zmień hasło", 15f, k.tekst, 800) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PoleTekstowe(obecne, { obecne = it }, "Obecne hasło", Ikony.klodka, haslo = true)
                PoleTekstowe(nowe, { nowe = it }, "Nowe hasło (min. 6 znaków)", Ikony.klodka, haslo = true)
                PoleTekstowe(powtorz, { powtorz = it }, "Powtórz nowe hasło", Ikony.klodka, haslo = true)
                if (blad != null) {
                    Napis(blad!!, 8f, k.czerwony, 700)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !zapisywanie, onClick = {
                blad = null
                if (nowe.length < 6) {
                    blad = "Nowe hasło musi mieć minimum 6 znaków"
                    return@TextButton
                }
                if (nowe != powtorz) {
                    blad = "Nowe hasła nie są takie same"
                    return@TextButton
                }
                zapisywanie = true
                zakres.launch {
                    try {
                        Logowanie.zmienHaslo(obecne, nowe)
                        try { ApiClient.api.hasloZmienione() } catch (e: Exception) { }
                        onGotowe()
                    } catch (e: Exception) {
                        blad = if (e is FirebaseAuthInvalidCredentialsException && e !is FirebaseAuthWeakPasswordException) "Obecne hasło jest nieprawidłowe" else Logowanie.komunikatBledu(e)
                    }
                    zapisywanie = false
                }
            }) { Napis(if (zapisywanie) "Zapisywanie…" else "Zmień", 9f, k.akcentTekst, 800) }
        },
        dismissButton = { TextButton(onClick = onZamknij) { Napis("Anuluj", 9f, k.szary, 800) } }
    )
}
