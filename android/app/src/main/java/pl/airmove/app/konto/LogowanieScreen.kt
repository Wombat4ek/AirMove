package pl.airmove.app.konto

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.airmove.app.data.auth.Logowanie

@Composable
fun LogowanieScreen(onZalogowano: () -> Unit) {
    val k = kk()
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()

    var rejestracja by rememberSaveable { mutableStateOf(false) }
    var imie by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var haslo by remember { mutableStateOf("") }
    var powtorzHaslo by remember { mutableStateOf("") }
    var pokazHaslo by remember { mutableStateOf(false) }
    var blad by remember { mutableStateOf<String?>(null) }
    var ladowanie by remember { mutableStateOf(false) }

    fun wyslij() {
        blad = null
        if (email.isBlank() || haslo.isEmpty()) {
            blad = "Wpisz e-mail i hasło"
            return
        }
        if (rejestracja) {
            if (imie.trim().length > 50) {
                blad = "Imię może mieć maksymalnie 50 znaków"
                return
            }
            if (haslo.length < 6) {
                blad = "Hasło musi mieć minimum 6 znaków"
                return
            }
            if (haslo != powtorzHaslo) {
                blad = "Hasła nie są takie same"
                return
            }
        }
        ladowanie = true
        zakres.launch {
            try {
                if (rejestracja) {
                    Logowanie.zarejestruj(email, haslo, imie)
                } else {
                    Logowanie.zaloguj(email, haslo)
                }
                onZalogowano()
            } catch (e: Exception) {
                blad = Logowanie.komunikatBledu(e)
            }
            ladowanie = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(k.tlo)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 13.dp)
    ) {
        Napis("Konto", 23f, k.tekst, 800, odstepLiter = -0.03f, modifier = Modifier.padding(bottom = 15.dp, top = 4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(26.dp), ambientColor = k.akcent, spotColor = k.akcent)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF278E62), Color(0xFF147550))))
        ) {
            //matchParentSize - kolo nie zwieksza wysokosci karty
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 80.dp, y = (-100).dp)
                        .requiredSize(220.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                )
            }
            Column(modifier = Modifier.padding(18.dp)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Ikona(Ikony.lisc, Color(0xFFB5F1CE), 24.dp)
                }
                Spacer(Modifier.height(14.dp))
                Napis(
                    if (rejestracja) "Załóż konto" else "Witaj w AirMove",
                    19f, Color.White, 800, odstepLiter = -0.03f
                )
                Spacer(Modifier.height(6.dp))
                Napis(
                    if (rejestracja) "Ocena warunków dopasuje się do Twojej aktywności i alergii."
                    else "Zaloguj się, żeby zobaczyć ocenę warunków dopasowaną do Ciebie.",
                    10f, Color.White.copy(alpha = 0.75f), 500
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Segmenty(
            opcje = listOf("Logowanie", "Rejestracja"),
            wybrana = if (rejestracja) 1 else 0,
            onWybor = {
                rejestracja = it == 1
                blad = null
            }
        )
        Spacer(Modifier.height(14.dp))

        Karta {
            if (rejestracja) {
                EtykietaGrupy("Imię")
                PoleTekstowe(imie, { imie = it }, "Jak masz na imię?", Ikony.ludzik)
                Spacer(Modifier.height(12.dp))
            }
            EtykietaGrupy("Adres e-mail")
            PoleTekstowe(email, { email = it.trim() }, "np. ania.nowak@gmail.com", Ikony.mail, klawiatura = KeyboardType.Email)
            Spacer(Modifier.height(12.dp))
            EtykietaGrupy("Hasło")
            PoleTekstowe(
                haslo, { haslo = it },
                if (rejestracja) "Minimum 6 znaków" else "Twoje hasło",
                Ikony.klodka,
                haslo = !pokazHaslo,
                prawo = {
                    Ikona(
                        if (pokazHaslo) Ikony.okoZamkniete else Ikony.oko, k.szary, 20.dp,
                        modifier = Modifier.clickable { pokazHaslo = !pokazHaslo }
                    )
                }
            )
            if (rejestracja) {
                Spacer(Modifier.height(12.dp))
                EtykietaGrupy("Powtórz hasło")
                PoleTekstowe(powtorzHaslo, { powtorzHaslo = it }, "Wpisz hasło jeszcze raz", Ikony.klodka, haslo = !pokazHaslo)
            }

            if (!rejestracja) {
                Napis(
                    "Nie pamiętasz hasła?", 8f, k.akcentTekst, 800,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 10.dp)
                        .clickable {
                            if (email.isBlank()) {
                                blad = "Wpisz e-mail, a wyślemy link do zmiany hasła"
                            } else {
                                zakres.launch {
                                    try {
                                        Logowanie.resetujHaslo(email)
                                        blad = null
                                        komunikat("Wysłaliśmy link do zmiany hasła na " + email)
                                    } catch (e: Exception) {
                                        blad = Logowanie.komunikatBledu(e)
                                    }
                                }
                            }
                        }
                        .padding(4.dp)
                )
            }
        }

        if (blad != null) {
            Spacer(Modifier.height(10.dp))
            Napis(blad!!, 9f, k.czerwony, 700, modifier = Modifier.padding(horizontal = 4.dp))
        }

        Spacer(Modifier.height(14.dp))
        PrzyciskZapisz(
            tekst = if (rejestracja) "Załóż konto" else "Zaloguj się",
            ikona = if (rejestracja) Ikony.plus else Ikony.ludzik,
            ladowanie = ladowanie
        ) { wyslij() }

        Spacer(Modifier.height(14.dp))
        Karta {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Ikona(Ikony.tarcza, k.akcent, 22.dp)
                Column {
                    Napis("Twoje dane są bezpieczne", 9f, k.tekst, 800)
                    Napis("Logowanie odbywa się przez Firebase. Lokalizacja jest zapisywana wyłącznie za Twoją zgodą.", 7f, k.szary, 500)
                }
            }
        }
    }
}
