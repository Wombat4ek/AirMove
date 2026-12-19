package pl.airmove.app.konto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import pl.airmove.app.ui.theme.Wyglad

@Composable
fun WygladScreen(onWstecz: () -> Unit) {
    val k = kk()
    val context = LocalContext.current
    val komunikat = rememberKomunikat()

    var motyw by remember { mutableStateOf(Wyglad.motyw) }
    var akcent by remember { mutableStateOf(Wyglad.akcent) }
    var rozmiar by remember { mutableStateOf(Wyglad.rozmiarTekstu) }
    var temperatura by remember { mutableStateOf(Wyglad.temperatura) }
    var wiatr by remember { mutableStateOf(Wyglad.wiatr) }
    var kontrast by remember { mutableStateOf(Wyglad.kontrast) }
    var animacje by remember { mutableStateOf(Wyglad.animacje) }

    SzkieletPodstrony(
        nadtytul = "Personalizacja",
        tytul = "Wygląd aplikacji",
        onWstecz = onWstecz,
        przyciskZapisz = {
            PrzyciskZapisz {
                Wyglad.motyw = motyw
                Wyglad.akcent = akcent
                Wyglad.rozmiarTekstu = rozmiar
                Wyglad.temperatura = temperatura
                Wyglad.wiatr = wiatr
                Wyglad.kontrast = kontrast
                Wyglad.animacje = animacje
                Wyglad.zapisz(context)
                komunikat("Zapisano wygląd aplikacji")
                onWstecz()
            }
        }
    ) {
        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Motyw")
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                for ((klucz, nazwa) in listOf("jasny" to "Jasny", "ciemny" to "Ciemny", "system" to "Systemowy")) {
                    KafelekMotywu(klucz, nazwa, motyw == klucz, Modifier.weight(1f)) { motyw = klucz }
                }
            }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Kolor akcentu")
            Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                for (kolor in Wyglad.kolory) {
                    val wybrany = kolor == akcent
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .border(if (wybrany) 2.dp else 1.dp, if (wybrany) k.tekst else k.ramka, CircleShape)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(Color(kolor))
                            .clickable { akcent = kolor }
                    )
                }
            }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Rozmiar tekstu")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(k.akcentTlo)
                    .padding(vertical = 15.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val skala = (0.85f + rozmiar / 100f * 0.3f) / Wyglad.skalaTekstu()
                Text(
                    "Idealna pora, żeby wyjść",
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (px(13f).value * skala).sp,
                        color = k.akcentTekst,
                        textAlign = TextAlign.Center
                    )
                )
            }
            Suwak(rozmiar, { rozmiar = it }, 0f..100f)
            Row {
                Napis("Mniejszy", 6f, k.szary, 500)
                Spacer(Modifier.weight(1f))
                Napis("Większy", 6f, k.szary, 500)
            }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Jednostki")
            WierszJednostki("Temperatura", listOf("C" to "°C", "F" to "°F"), temperatura) { temperatura = it }
            HorizontalDivider(color = k.linia)
            WierszJednostki("Prędkość wiatru", listOf("kmh" to "km/h", "ms" to "m/s"), wiatr) { wiatr = it }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp), odstep = PaddingValues(horizontal = 13.dp, vertical = 4.dp)) {
            WierszPrzelacznika(Ikony.tarcza, "Wysoki kontrast", "Wyraźniejsze kolory i obramowania", kontrast, { kontrast = it })
            WierszPrzelacznika(Ikony.suwaki, "Animacje", "Płynne przejścia w aplikacji", animacje, { animacje = it }, linia = false)
        }
    }
}

@Composable
private fun KafelekMotywu(klucz: String, nazwa: String, wybrany: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val k = kk()
    val jasneTlo = Color(0xFFF2F5F3)
    val ciemneTlo = Color(0xFF17251F)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (wybrany) k.akcentTlo else k.karta)
            .border(1.5.dp, if (wybrany) k.akcent else k.ramka, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Column {
            val tlo = when (klucz) {
                "ciemny" -> Brush.linearGradient(listOf(ciemneTlo, ciemneTlo))
                "system" -> Brush.linearGradient(0.5f to jasneTlo, 0.5f to ciemneTlo)
                else -> Brush.linearGradient(listOf(jasneTlo, jasneTlo))
            }
            val pasek = if (klucz == "ciemny") Color(0xFF36473F) else Color(0xFFDBE7E0)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tlo)
                    .padding(horizontal = 7.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(Modifier.fillMaxWidth(0.65f).height(18.dp).clip(RoundedCornerShape(4.dp)).background(if (klucz == "ciemny") Color(0xFF2E8B61) else Color(0xFF43A373)))
                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(pasek))
                Box(Modifier.fillMaxWidth(0.78f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(pasek))
            }
            Napis(nazwa, 7f, if (wybrany) k.akcentTekst else k.szary, 800, modifier = Modifier.padding(top = 5.dp))
        }
        if (wybrany) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(k.akcent),
                contentAlignment = Alignment.Center
            ) {
                Ikona(Ikony.ptaszek, Color.White, 11.dp)
            }
        }
    }
}

@Composable
private fun WierszJednostki(nazwa: String, opcje: List<Pair<String, String>>, wybrana: String, onWybor: (String) -> Unit) {
    val k = kk()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Napis(nazwa, 8f, k.tekst, 700, modifier = Modifier.weight(1f))
        Segmenty(
            opcje = opcje.map { it.second },
            wybrana = opcje.indexOfFirst { it.first == wybrana }.coerceAtLeast(0),
            onWybor = { onWybor(opcje[it].first) },
            modifier = Modifier.width(110.dp),
            wysokosc = 32.dp
        )
    }
}
