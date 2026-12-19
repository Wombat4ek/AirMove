package pl.airmove.app.konto

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.model.EdycjaMiejsca
import pl.airmove.app.data.model.EdycjaUstawien
import pl.airmove.app.data.model.Miejsce

private fun krotkaGodzina(godzina: String?): String? {
    if (godzina == null || godzina.length < 5) {
        return null
    }
    return godzina.substring(0, 5)
}

@Composable
fun PowiadomieniaUstawieniaScreen(onWstecz: () -> Unit) {
    val k = kk()
    val context = LocalContext.current
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()

    var ladowanie by remember { mutableStateOf(true) }
    var blad by remember { mutableStateOf<String?>(null) }
    var odswiez by remember { mutableIntStateOf(0) }
    var zapisywanie by remember { mutableStateOf(false) }
    var wysylanieTestu by remember { mutableStateOf(false) }

    var dobraPora by remember { mutableStateOf(true) }
    var zleWarunki by remember { mutableStateOf(true) }
    var prog by remember { mutableIntStateOf(80) }
    var ciszaOd by remember { mutableStateOf<String?>(null) }
    var ciszaDo by remember { mutableStateOf<String?>(null) }
    var miejsca by remember { mutableStateOf<List<Miejsce>>(emptyList()) }
    val zMiejscami = remember { mutableStateListOf<Int>() }

    LaunchedEffect(odswiez) {
        ladowanie = true
        blad = null
        try {
            coroutineScope {
                val u = async { ApiClient.api.ustawienia() }
                val m = async { ApiClient.api.miejsca() }
                val ust = u.await()
                dobraPora = ust.dobraPora
                zleWarunki = ust.zleWarunki
                prog = ust.progOceny
                ciszaOd = krotkaGodzina(ust.ciszaOd)
                ciszaDo = krotkaGodzina(ust.ciszaDo)
                miejsca = m.await()
                zMiejscami.clear()
                zMiejscami.addAll(miejsca.filter { it.powiadomienia }.map { it.id })
            }
        } catch (e: Exception) {
            blad = bladApi(e)
        }
        ladowanie = false
    }

    fun wybierzGodzine(obecna: String?, onWybor: (String) -> Unit) {
        val czesci = (obecna ?: "22:00").split(":")
        TimePickerDialog(context, { _, h, m ->
            onWybor(String.format("%02d:%02d", h, m))
        }, czesci[0].toInt(), czesci[1].toInt(), true).show()
    }

    fun zapisz() {
        zapisywanie = true
        zakres.launch {
            try {
                ApiClient.api.edytujUstawienia(
                    EdycjaUstawien(
                        dobraPora = dobraPora,
                        zleWarunki = zleWarunki,
                        progOceny = prog,
                        ciszaOd = ciszaOd?.let { "$it:00" },
                        ciszaDo = ciszaDo?.let { "$it:00" },
                    )
                )
                for (m in miejsca) {
                    val teraz = m.id in zMiejscami
                    if (teraz != m.powiadomienia) {
                        ApiClient.api.edytujMiejsce(m.id, EdycjaMiejsca(powiadomienia = teraz))
                    }
                }
                komunikat("Zapisano ustawienia powiadomień")
                onWstecz()
            } catch (e: Exception) {
                komunikat(bladApi(e))
            }
            zapisywanie = false
        }
    }

    SzkieletPodstrony(
        nadtytul = "Ustawienia",
        tytul = "Powiadomienia",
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

        Karta(modifier = Modifier.padding(bottom = 12.dp), odstep = PaddingValues(horizontal = 13.dp, vertical = 4.dp)) {
            WierszPrzelacznika(Ikony.dzwonek, "Dobra pora na wyjście", "Gdy warunki będą sprzyjające", dobraPora, { dobraPora = it })
            WierszPrzelacznika(Ikony.tarcza, "Nagłe pogorszenie", "Smog, deszcz lub wysoki poziom pyłków", zleWarunki, { zleWarunki = it })
            //zamiast porannego podsumowania z figmy (brak w backendzie)
            WierszMenu(Ikony.telefon, "Testowe powiadomienie", "Sprawdź, czy powiadomienia docierają", onClick = null, linia = false) {
                Napis(
                    if (wysylanieTestu) "Wysyłanie…" else "Wyślij", 8f, k.akcentTekst, 800,
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(k.akcentTlo)
                        .clickable(enabled = !wysylanieTestu) {
                            wysylanieTestu = true
                            zakres.launch {
                                try {
                                    ApiClient.api.testowePowiadomienie()
                                    komunikat("Wysłano – powinno pojawić się na telefonie i w dzwonku")
                                } catch (e: Exception) {
                                    komunikat(bladApi(e))
                                }
                                wysylanieTestu = false
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Napis("Powiadom, gdy ocena przekroczy", 8f, k.tekst, 700, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(k.akcentTlo),
                    contentAlignment = Alignment.Center
                ) {
                    Napis(prog.toString(), 9f, k.akcentTekst, 800)
                }
            }
            Suwak(prog.toFloat(), { prog = Math.round(it) }, 50f..95f)
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Godziny ciszy")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrzyciskGodziny("Od", ciszaOd) { wybierzGodzine(ciszaOd) { ciszaOd = it } }
                Napis("—", 10f, k.szary, 700)
                PrzyciskGodziny("Do", ciszaDo) { wybierzGodzine(ciszaDo ?: "07:00") { ciszaDo = it } }
            }
        }

        Karta(modifier = Modifier.padding(bottom = 12.dp)) {
            EtykietaGrupy("Dla których miejsc")
            if (miejsca.isEmpty()) {
                Napis("Dodaj ulubione miejsca, żeby dostawać powiadomienia o dobrej porze i złych warunkach.", 8f, k.szary, 500)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (m in miejsca) {
                        val wlaczone = m.id in zMiejscami
                        ChipWyboru(m.nazwa, wlaczone) {
                            if (wlaczone) zMiejscami.remove(m.id) else zMiejscami.add(m.id)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrzyciskGodziny(etykieta: String, godzina: String?, onClick: () -> Unit) {
    val k = kk()
    Column(
        modifier = Modifier
            .width(108.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(k.pole)
            .border(1.dp, k.ramka, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Napis(etykieta, 6f, k.szary, 500)
        Napis(godzina ?: "--:--", 12f, k.tekst, 800)
    }
}
