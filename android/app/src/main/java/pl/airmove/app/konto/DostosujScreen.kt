package pl.airmove.app.konto

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.model.AlergiaWybor
import pl.airmove.app.data.model.EdycjaAlergii
import pl.airmove.app.data.model.EdycjaUstawien

//lokalizacja z ekranu Pogoda (prefs "airmove_pogoda"), domyslnie Rzeszow
data class MiejsceOceny(val nazwa: String, val lat: Double, val lon: Double)

fun aktualneMiejsce(context: Context): MiejsceOceny {
    val p = context.getSharedPreferences("airmove_pogoda", Context.MODE_PRIVATE)
    val lat = p.getString("location_lat", null)?.toDoubleOrNull()
    val lon = p.getString("location_lon", null)?.toDoubleOrNull()
    if (lat == null || lon == null) {
        return MiejsceOceny("Rzeszów", 50.04, 22.0)
    }
    return MiejsceOceny(p.getString("location_name", null) ?: "Twoja lokalizacja", lat, lon)
}

//smog, pylki, wiatr, deszcz: wagi 0-2; zimno i upal: wrazliwosc 1-3
private val OPISY_SUWAKA = listOf("Mało", "Średnio", "Bardzo")

@Composable
fun DostosujScreen(onWstecz: () -> Unit) {
    val k = kk()
    val context = LocalContext.current
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()
    val miejsce = remember { aktualneMiejsce(context) }

    var ladowanie by remember { mutableStateOf(true) }
    var blad by remember { mutableStateOf<String?>(null) }
    var zapisywanie by remember { mutableStateOf(false) }
    var odswiez by remember { mutableIntStateOf(0) }

    var aktywnosc by remember { mutableStateOf("bieganie") }
    val suwaki = remember { mutableStateListOf(1, 1, 1, 1, 1, 1) }
    var alergie by remember { mutableStateOf<List<AlergiaWybor>>(emptyList()) }
    val wybraneAlergie = remember { mutableStateListOf<Int>() }
    var ocenaPrzed by remember { mutableStateOf<Int?>(null) }
    var ocenaPo by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(odswiez) {
        ladowanie = true
        blad = null
        try {
            coroutineScope {
                val u = async { ApiClient.api.ustawienia() }
                val a = async { ApiClient.api.alergie() }
                val o = async { try { ApiClient.api.ocenaTeraz(miejsce.lat, miejsce.lon).ocena } catch (e: Exception) { null } }
                val ust = u.await()
                aktywnosc = ust.aktywnosc
                suwaki[0] = ust.smog.toInt().coerceIn(0, 2)
                suwaki[1] = ust.pylki.toInt().coerceIn(0, 2)
                suwaki[2] = (ust.wrazliwoscZimno - 1).coerceIn(0, 2)
                suwaki[3] = (ust.wrazliwoscUpal - 1).coerceIn(0, 2)
                suwaki[4] = ust.wiatr.toInt().coerceIn(0, 2)
                suwaki[5] = ust.deszcz.toInt().coerceIn(0, 2)
                alergie = a.await()
                wybraneAlergie.clear()
                wybraneAlergie.addAll(alergie.filter { it.wybrana }.map { it.id })
                ocenaPrzed = o.await()
            }
        } catch (e: Exception) {
            blad = bladApi(e)
        }
        ladowanie = false
    }

    fun zapisz() {
        zapisywanie = true
        zakres.launch {
            try {
                ApiClient.api.edytujUstawienia(
                    EdycjaUstawien(
                        aktywnosc = aktywnosc,
                        smog = suwaki[0].toDouble(),
                        pylki = suwaki[1].toDouble(),
                        wrazliwoscZimno = suwaki[2] + 1,
                        wrazliwoscUpal = suwaki[3] + 1,
                        wiatr = suwaki[4].toDouble(),
                        deszcz = suwaki[5].toDouble(),
                    )
                )
                ApiClient.api.edytujAlergie(EdycjaAlergii(wybraneAlergie.toList()))
                if (ocenaPo != null) {
                    ocenaPrzed = ocenaPo
                }
                ocenaPo =try { ApiClient.api.ocenaTeraz(miejsce.lat, miejsce.lon).ocena } catch (e: Exception) { null }
                komunikat("Zapisano ustawienia oceny")
            } catch (e: Exception) {
                komunikat(bladApi(e))
            }
            zapisywanie = false
        }
    }

    SzkieletPodstrony(
        nadtytul = "Personalizacja",
        tytul = "Dostosuj ocenę",
        onWstecz = onWstecz,
        przyciskZapisz = if (ladowanie || blad != null) null else {
            { PrzyciskZapisz(ladowanie = zapisywanie) { zapisz() } }
        }
    ) {
        if (blad != null) {
            KartaBledu(blad!!) { odswiez++ }
            return@SzkieletPodstrony
        }
        if (ladowanie) {
            Ladowanie()
            return@SzkieletPodstrony
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Aktywność")
            WyborAktywnosci(aktywnosc) { aktywnosc = it }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Jak bardzo przeszkadza Ci…")
            val nazwy = listOf("Smog", "Pyłki", "Zimno", "Upał", "Wiatr", "Deszcz")
            nazwy.forEachIndexed { i, nazwa ->
                Row(
                    modifier = Modifier.heightIn(min = 44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.width(78.dp)) {
                        Napis(nazwa, 8f, k.tekst, 700)
                        Napis(OPISY_SUWAKA[suwaki[i]], 6f, k.akcentTekst, 700)
                    }
                    Suwak(suwaki[i].toFloat(), { suwaki[i] = Math.round(it) }, 0f..2f, kroki = 1, modifier = Modifier.weight(1f))
                }
                if (i < nazwy.size - 1) {
                    HorizontalDivider(color = k.linia)
                }
            }
            Row(modifier = Modifier.padding(start = 86.dp, top = 4.dp)) {
                Napis("Mało", 6f, k.szary, 500)
                Spacer(Modifier.weight(1f))
                Napis("Średnio", 6f, k.szary, 500)
                Spacer(Modifier.weight(1f))
                Napis("Bardzo", 6f, k.szary, 500)
            }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Alergie")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                for (a in alergie) {
                    val zaznaczona = a.id in wybraneAlergie
                    ChipWyboru(a.nazwa, zaznaczona) {
                        if (zaznaczona) {
                            wybraneAlergie.remove(a.id)
                        } else {
                            wybraneAlergie.add(a.id)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = k.akcent, spotColor = k.akcent)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF248B5D), Color(0xFF14724D))))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Napis("Twoja ocena teraz", 9f, Color.White, 800)
                Napis(
                    if (ocenaPo != null) "Po zapisaniu nowych preferencji · " + miejsce.nazwa
                    else "Dopasowana do Twoich preferencji · " + miejsce.nazwa,
                    7f, Color.White.copy(alpha = 0.67f), 500
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ocenaPo != null && ocenaPrzed != null) {
                    Napis(ocenaPrzed.toString(), 13f, Color.White.copy(alpha = 0.55f), 800)
                    Napis("→", 12f, Color.White, 800)
                    Napis(ocenaPo.toString(), 23f, Color.White, 800)
                } else {
                    Napis((ocenaPo ?: ocenaPrzed)?.toString() ?: "–", 23f, Color.White, 800)
                }
            }
        }
    }
}
