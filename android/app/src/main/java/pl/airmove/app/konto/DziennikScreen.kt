package pl.airmove.app.konto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.model.DzienKalendarza
import pl.airmove.app.data.model.NoweWyjscie
import pl.airmove.app.data.model.Wyjscie
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MIESIACE = listOf(
    "Styczeń", "Luty", "Marzec", "Kwiecień", "Maj", "Czerwiec",
    "Lipiec", "Sierpień", "Wrzesień", "Październik", "Listopad", "Grudzień"
)
private val MIESIACE_KROTKO = listOf("sty", "lut", "mar", "kwi", "maj", "cze", "lip", "sie", "wrz", "paź", "lis", "gru")

fun ladnaData(tekst: String?): String {
    if (tekst == null) {
        return "–"
    }
    return try {
        val data = LocalDateTime.parse(tekst.take(19))
        val godzina = data.format(DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("pl")))
        val dzis = LocalDate.now()
        when (data.toLocalDate()) {
            dzis -> "Dzisiaj, $godzina"
            dzis.minusDays(1) -> "Wczoraj, $godzina"
            else -> data.dayOfMonth.toString() + " " + MIESIACE_KROTKO[data.monthValue - 1] + ", " + godzina
        }
    } catch (e: Exception) {
        tekst.replace("T", " ").take(16)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DziennikScreen(onWstecz: () -> Unit) {
    val k = kk()
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()
    val context = LocalContext.current

    var miesiac by remember { mutableStateOf(YearMonth.now()) }
    var kalendarz by remember { mutableStateOf<List<DzienKalendarza>>(emptyList()) }
    var wyjscia by remember { mutableStateOf<List<Wyjscie>>(emptyList()) }
    var strona by remember { mutableIntStateOf(1) }
    var czyWiecej by remember { mutableStateOf(false) }
    var ladowanie by remember { mutableStateOf(true) }
    var blad by remember { mutableStateOf<String?>(null) }
    var odswiez by remember { mutableIntStateOf(0) }
    var dodawanie by remember { mutableStateOf(false) }

    LaunchedEffect(odswiez) {
        blad = null
        try {
            val lista = ApiClient.api.wyjscia(strona = 1)
            wyjscia = lista.wyjscia
            czyWiecej = lista.czyWiecej
            strona = 1
        } catch (e: Exception) {
            blad = bladApi(e)
        }
        ladowanie = false
    }

    LaunchedEffect(miesiac, odswiez) {
        kalendarz = try {
            ApiClient.api.kalendarz(miesiac.year, miesiac.monthValue)
        } catch (e: Exception) {
            emptyList()
        }
    }

    SzkieletPodstrony(nadtytul = "Twoja aktywność", tytul = "Dziennik aktywności", onWstecz = onWstecz) {
        PrzyciskObrys("Dodaj wyjście", ikona = Ikony.plus, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            dodawanie = true
        }

        if (blad != null) {
            KartaBledu(blad!!) { odswiez++ }
        }

        Kalendarz(miesiac, kalendarz, onZmienMiesiac = { miesiac = it })
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EtykietaGrupy("Ostatnie wyjścia", modifier = Modifier.weight(1f))
            if (wyjscia.isNotEmpty()) {
                Napis("Przesuń w lewo, aby usunąć", 6f, k.szary, 500, modifier = Modifier.padding(bottom = 7.dp))
            }
        }

        if (ladowanie) {
            Ladowanie()
        } else if (wyjscia.isEmpty() && blad == null) {
            Napis("Nie masz jeszcze żadnych wyjść. Dodaj pierwsze po powrocie z aktywności!", 8f, k.szary, 500, wysrodkuj = true, modifier = Modifier.fillMaxWidth().padding(16.dp))
        }

        for (w in wyjscia) {
            key(w.id) {
                PrzesunDoUsuniecia(klucz = w.id, onUsun = {
                    try {
                        ApiClient.api.usunWyjscie(w.id)
                        komunikat("Usunięto wyjście")
                        odswiez++
                        true
                    } catch (e: Exception) {
                        komunikat(bladApi(e))
                        false
                    }
                }) {
                    WierszWyjscia(w)
                }
            }
        }

        if (czyWiecej) {
            Spacer(Modifier.height(10.dp))
            PrzyciskObrys("Pokaż więcej") {
                zakres.launch {
                    try {
                        val lista = ApiClient.api.wyjscia(strona = strona + 1)
                        wyjscia = wyjscia + lista.wyjscia
                        czyWiecej = lista.czyWiecej
                        strona++
                    } catch (e: Exception) {
                        komunikat(bladApi(e))
                    }
                }
            }
        }
    }

    if (dodawanie) {
        val stanArkusza = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { dodawanie = false },
            sheetState = stanArkusza,
            containerColor = k.karta,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        ) {
            NoweWyjscieArkusz(
                onZamknij = { dodawanie = false },
                onZapisz = { aktywnosc, minuty, onKoniec ->
                    zakres.launch {
                        try {
                            val miejsce = aktualneMiejsce(context)
                            val wpis = ApiClient.api.dodajWyjscie(NoweWyjscie(aktywnosc, minuty, miejsce.lat, miejsce.lon))
                            komunikat("Zapisano wyjście" + (wpis.ocena?.let { " – ocena warunków $it" } ?: ""))
                            dodawanie = false
                            odswiez++
                        } catch (e: Exception) {
                            komunikat(bladApi(e))
                        }
                        onKoniec()
                    }
                }
            )
        }
    }
}

@Composable
private fun Kalendarz(miesiac: YearMonth, dni: List<DzienKalendarza>, onZmienMiesiac: (YearMonth) -> Unit) {
    val k = kk()
    //kilka wyjsc jednego dnia - najlepsza ocena
    val ocenyDni = mutableMapOf<Int, Int?>()
    for (d in dni) {
        val stara = ocenyDni[d.dzien]
        if (!ocenyDni.containsKey(d.dzien) || (d.ocena != null && (stara == null || d.ocena > stara))) {
            ocenyDni[d.dzien] = d.ocena
        }
    }

    Karta {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Napis("‹", 18f, k.szary, 700, modifier = Modifier.clickable { onZmienMiesiac(miesiac.minusMonths(1)) }.padding(horizontal = 10.dp))
            Napis(MIESIACE[miesiac.monthValue - 1] + " " + miesiac.year, 10f, k.tekst, 800, wysrodkuj = true, modifier = Modifier.weight(1f))
            val mozna = miesiac < YearMonth.now()
            Napis("›", 18f, if (mozna) k.szary else k.szary.copy(alpha = 0.3f), 700, modifier = Modifier.clickable(enabled = mozna) { onZmienMiesiac(miesiac.plusMonths(1)) }.padding(horizontal = 10.dp))
        }
        Row {
            for (d in listOf("Pn", "Wt", "Śr", "Cz", "Pt", "So", "Nd")) {
                Napis(d, 6f, k.szary, 800, wysrodkuj = true, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        //puste pola przed 1. dniem miesiaca (poniedzialek = 0)
        val przesuniecie = miesiac.atDay(1).dayOfWeek.value - 1
        val ileDni = miesiac.lengthOfMonth()
        val komorek = przesuniecie + ileDni
        val wierszy = (komorek + 6) / 7
        for (w in 0 until wierszy) {
            Row(modifier = Modifier.padding(vertical = 3.dp)) {
                for (kol in 0 until 7) {
                    val dzien = w * 7 + kol - przesuniecie + 1
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (dzien in 1..ileDni) {
                            val jest = ocenyDni.containsKey(dzien)
                            val ocena = ocenyDni[dzien]
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (jest) kolorOcenyKonto(ocena ?: 80) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Napis(dzien.toString(), 7f, if (jest) Color.White else k.szary, if (jest) 800 else 500)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WierszWyjscia(w: Wyjscie) {
    val k = kk()
    val nazwa = AKTYWNOSCI.firstOrNull { it.first == w.aktywnosc }?.second ?: w.aktywnosc
    Column(modifier = Modifier.background(k.tlo)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            IkonaMenu(Ikony.aktywnosci(w.aktywnosc))
            Column(modifier = Modifier.weight(1f)) {
                Napis(nazwa, 9f, k.tekst, 800)
                Napis(ladnaData(w.start) + " · " + w.czasMin + " min", 7f, k.szary, 500)
            }
            KolkoOceny(w.ocena, 36.dp)
        }
        HorizontalDivider(color = k.linia)
    }
}

@Composable
private fun NoweWyjscieArkusz(onZamknij: () -> Unit, onZapisz: (String, Int, () -> Unit) -> Unit) {
    val k = kk()
    var aktywnosc by remember { mutableStateOf("bieganie") }
    var minuty by remember { mutableStateOf("30") }
    var zapisywanie by remember { mutableStateOf(false) }
    val liczba = minuty.toIntOrNull()
    val poprawne = liczba != null && liczba in 1..600

    Column(modifier = Modifier.padding(start = 17.dp, end = 17.dp, bottom = 24.dp).imePadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 11.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Nadtytul("Nowy wpis")
                Napis("Dodaj wyjście", 16f, k.tekst, 800)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(k.segment)
                    .clickable(onClick = onZamknij),
                contentAlignment = Alignment.Center
            ) {
                Ikona(Ikony.krzyzyk, k.szary, 16.dp)
            }
        }
        WyborAktywnosci(aktywnosc) { aktywnosc = it }
        Spacer(Modifier.height(14.dp))
        Napis("ILE MINUT", 7f, k.szary, 800, odstepLiter = 0.05f, modifier = Modifier.padding(bottom = 5.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(k.pole)
                .border(1.dp, if (poprawne || minuty.isEmpty()) k.ramka else k.czerwony, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = minuty,
                onValueChange = { nowa -> minuty = nowa.filter { it.isDigit() }.take(3) },
                singleLine = true,
                textStyle = TextStyle(fontFamily = Manrope, fontSize = px(13f), fontWeight = FontWeight.ExtraBold, color = k.tekst),
                cursorBrush = SolidColor(k.akcent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            Napis("min", 8f, k.szary, 700)
        }
        if (!poprawne && minuty.isNotEmpty()) {
            Napis("Od 1 do 600 minut", 7f, k.czerwony, 700, modifier = Modifier.padding(top = 4.dp))
        }
        Napis("Ocena warunków zostanie policzona dla: " + aktualneMiejsce(LocalContext.current).nazwa, 7f, k.szary, 500, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        PrzyciskZapisz(ladowanie = zapisywanie, aktywny = poprawne) {
            zapisywanie = true
            onZapisz(aktywnosc, liczba!!) { zapisywanie = false }
        }
    }
}
