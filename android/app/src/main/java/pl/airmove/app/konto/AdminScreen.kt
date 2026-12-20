package pl.airmove.app.konto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.model.StatystykiAdmina
import pl.airmove.app.data.model.UzytkownikAdmin
import pl.airmove.app.data.model.WpisLogu

private fun liczbaZOdstepami(liczba: Int): String {
    return String.format("%,d", liczba).replace(',', ' ').replace('\u00A0', ' ')
}

private fun nazwaAkcji(akcja: String?): String {
    if (akcja == null) {
        return "Inne"
    }
    val ladne = mapOf(
        "usuniecie_konta" to "Usunięcie konta",
        "usuniecie_przez_admina" to "Usunięcie przez admina",
        "zmiana_danych" to "Zmiana danych",
        "zmiana_ustawien" to "Zmiana ustawień",
        "zmiana_alergii" to "Zmiana alergii",
        "zmiana_hasla" to "Zmiana hasła",
    )
    return ladne[akcja] ?: akcja.replace("_", " ").replaceFirstChar { it.uppercase() }
}

private fun koloryAkcji(akcja: String?): Pair<Color, Color> {
    val a = akcja ?: ""
    if (a.contains("usun")) {
        return Color(0xFFFCE8E6) to Color(0xFFBF5047)
    }
    if (a.contains("logow")) {
        return Color(0xFFE4F5EB) to Color(0xFF27865A)
    }
    if (a.contains("rejestr")) {
        return Color(0xFFEFEAFA) to Color(0xFF7258A6)
    }
    return Color(0xFFE6F1F8) to Color(0xFF3D7DA5)
}

@Composable
fun AdminScreen(onWstecz: () -> Unit) {
    var zakladka by remember { mutableIntStateOf(0) }

    SzkieletPodstrony(nadtytul = "Tylko dla administratora", tytul = "Panel administratora", onWstecz = onWstecz) {
        Segmenty(listOf("Statystyki", "Użytkownicy", "Logi"), zakladka, { zakladka = it }, modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp))
        when (zakladka) {
            0 -> ZakladkaStatystyk()
            1 -> ZakladkaUzytkownikow()
            else -> ZakladkaLogow()
        }
    }
}

@Composable
private fun ZakladkaStatystyk() {
    val k = kk()
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()
    var statystyki by remember { mutableStateOf<StatystykiAdmina?>(null) }
    var blad by remember { mutableStateOf<String?>(null) }
    var odswiez by remember { mutableIntStateOf(0) }
    var odswiezanie by remember { mutableStateOf(false) }
    var odswiezone by remember { mutableStateOf(false) }

    LaunchedEffect(odswiez) {
        blad = null
        try {
            statystyki = ApiClient.api.statystykiAdmina()
        } catch (e: Exception) {
            blad = bladApi(e)
        }
    }

    if (blad != null) {
        KartaBledu(blad!!) { odswiez++ }
    }
    val s = statystyki
    if (s == null) {
        if (blad == null) Ladowanie()
        return
    }
    val kafle = listOf(
        s.uzytkownikow to "Użytkownicy",
        s.aktywniDzis to "Aktywni dziś",
        s.aktywniTydzien to "Aktywni w tym tygodniu",
        s.nowiTydzien to "Nowi w tym tygodniu",
        s.zPowiadomieniami to "Z powiadomieniami",
        s.powiadomienDzis to "Powiadomień dziś",
        s.wyjscTydzien to "Wyjść w tym tygodniu",
        s.miejscWHarmonogramie to "Miejsc w harmonogramie",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (para in kafle.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((liczba, opis) in para) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 82.dp)
                            .shadow(1.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(k.karta)
                            .border(1.dp, k.ramka, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Napis(liczbaZOdstepami(liczba), 19f, k.akcentTekst, 800, odstepLiter = -0.04f)
                        Napis(opis, 7f, k.szary, 500, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    PrzyciskObrys(
        if (odswiezanie) "Odświeżanie…" else if (odswiezone) "Dane są aktualne" else "Odśwież dane teraz",
        ikona = if (odswiezone) Ikony.ptaszek else Ikony.zegar
    ) {
        if (odswiezanie) return@PrzyciskObrys
        odswiezanie = true
        zakres.launch {
            try {
                val wynik = ApiClient.api.odswiezDane()
                komunikat(wynik.komunikat)
                statystyki = ApiClient.api.statystykiAdmina()
                odswiezone = true
                odswiezanie = false
                delay(1600)
                odswiezone = false
            } catch (e: Exception) {
                komunikat(bladApi(e))
                odswiezanie = false
            }
        }
    }
}

@Composable
private fun ZakladkaUzytkownikow() {
    val k = kk()
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()
    var szukaj by remember { mutableStateOf("") }
    var uzytkownicy by remember { mutableStateOf<List<UzytkownikAdmin>?>(null) }
    var blad by remember { mutableStateOf<String?>(null) }
    var odswiez by remember { mutableIntStateOf(0) }
    var doUsuniecia by remember { mutableStateOf<UzytkownikAdmin?>(null) }

    //debounce 0.4 s
    LaunchedEffect(szukaj, odswiez) {
        if (uzytkownicy != null) delay(400)
        blad = null
        try {
            uzytkownicy = ApiClient.api.uzytkownicy(szukaj.trim().ifEmpty { null })
        } catch (e: Exception) {
            blad = bladApi(e)
        }
    }

    PoleTekstowe(szukaj, { szukaj = it }, "Szukaj po e-mailu", Ikony.ludzik, modifier = Modifier.padding(bottom = 11.dp))
    if (blad != null) {
        KartaBledu(blad!!) { odswiez++ }
    }
    val lista = uzytkownicy
    if (lista == null) {
        if (blad == null) Ladowanie()
        return
    }
    if (lista.isEmpty()) {
        Napis("Brak kont pasujących do wyszukiwania", 8f, k.szary, 500, wysrodkuj = true, modifier = Modifier.fillMaxWidth().padding(16.dp))
        return
    }
    Karta(odstep = PaddingValues(0.dp)) {
        lista.forEachIndexed { i, u ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(k.akcentTlo),
                    contentAlignment = Alignment.Center
                ) {
                    Napis(inicjaly(u.imie), 9f, k.akcentTekst, 800)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Napis(u.imie, 9f, k.tekst, 800, jednaLinia = true, modifier = Modifier.weight(1f, fill = false))
                        if (u.rola == "admin") {
                            Napis(
                                "ADMIN", 5f, k.akcentTekst, 800,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(k.akcentTlo)
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Napis(u.email, 6.5f, k.szary, 500, jednaLinia = true)
                    Napis("Ostatnia aktywność: " + ladnaData(u.ostatnioAktywny), 6.5f, k.szary.copy(alpha = 0.75f), 500, jednaLinia = true)
                }
                val mozna = u.rola != "admin"
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (mozna) k.czerwonyTlo else k.segment)
                        .clickable(enabled = mozna) { doUsuniecia = u },
                    contentAlignment = Alignment.Center
                ) {
                    Ikona(Ikony.kosz, if (mozna) k.czerwony else k.szary.copy(alpha = 0.5f), 17.dp)
                }
            }
            if (i < lista.size - 1) {
                HorizontalDivider(color = k.linia)
            }
        }
    }

    val u = doUsuniecia
    if (u != null) {
        OknoUsuniecia(
            uzytkownik = u,
            onAnuluj = { doUsuniecia = null },
            onUsun = { powod, koniec ->
                zakres.launch {
                    try {
                        val wynik = ApiClient.api.usunUzytkownika(u.id, powod)
                        komunikat(wynik.komunikat)
                        uzytkownicy = uzytkownicy?.filter { it.id != u.id }
                        doUsuniecia = null
                    } catch (e: Exception) {
                        komunikat(bladApi(e))
                    }
                    koniec()
                }
            }
        )
    }
}

@Composable
private fun OknoUsuniecia(uzytkownik: UzytkownikAdmin, onAnuluj: () -> Unit, onUsun: (String, () -> Unit) -> Unit) {
    val k = kk()
    var powod by remember { mutableStateOf("") }
    var usuwanie by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onAnuluj) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(k.karta)
                .padding(19.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(k.czerwonyTlo),
                contentAlignment = Alignment.Center
            ) {
                Ikona(Ikony.kosz, k.czerwony, 22.dp)
            }
            Spacer(Modifier.height(9.dp))
            Napis("Usuń konto", 15f, k.tekst, 800)
            Napis(
                "Czy na pewno chcesz usunąć konto " + uzytkownik.email + "? Tej operacji nie można cofnąć.",
                7f, k.szary, 500, wysrodkuj = true, modifier = Modifier.padding(top = 7.dp, bottom = 14.dp)
            )
            Napis("Powód usunięcia (wymagany)", 7f, k.szary, 800, modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(k.pole)
                    .border(1.dp, k.ramka, RoundedCornerShape(11.dp))
                    .padding(9.dp)
            ) {
                if (powod.isEmpty()) {
                    Napis("Wpisz powód usunięcia konta…", 8f, k.szary, 500)
                }
                BasicTextField(
                    value = powod,
                    onValueChange = { powod = it.take(300) },
                    textStyle = TextStyle(fontFamily = Manrope, fontSize = px(8f), fontWeight = FontWeight.Medium, color = k.tekst),
                    cursorBrush = SolidColor(k.akcent),
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .border(1.dp, k.ramka, RoundedCornerShape(11.dp))
                        .clickable(onClick = onAnuluj),
                    contentAlignment = Alignment.Center
                ) {
                    Napis("Anuluj", 8f, k.szary, 800)
                }
                val aktywny = powod.isNotBlank() && !usuwanie
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (aktywny) Color(0xFFCF554C) else Color(0xFFE6B9B5))
                        .clickable(enabled = aktywny) {
                            usuwanie = true
                            onUsun(powod.trim()) { usuwanie = false }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Napis(if (usuwanie) "Usuwanie…" else "Usuń", 8f, Color.White, 800)
                }
            }
        }
    }
}

@Composable
private fun ZakladkaLogow() {
    val k = kk()
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()
    var akcje by remember { mutableStateOf<List<String>>(emptyList()) }
    var filtr by remember { mutableStateOf<String?>(null) }
    var menuOtwarte by remember { mutableStateOf(false) }
    var logi by remember { mutableStateOf<List<WpisLogu>?>(null) }
    var strona by remember { mutableIntStateOf(1) }
    var stron by remember { mutableIntStateOf(1) }
    var blad by remember { mutableStateOf<String?>(null) }
    var odswiez by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        akcje = try { ApiClient.api.akcjeLogow() } catch (e: Exception) { emptyList() }
    }
    LaunchedEffect(filtr, odswiez) {
        blad = null
        logi = null
        try {
            val wynik = ApiClient.api.logi(strona = 1, akcja = filtr)
            logi = wynik.logi
            strona = 1
            stron = wynik.liczbaStron
        } catch (e: Exception) {
            blad = bladApi(e)
        }
    }

    Napis("FILTRUJ ZDARZENIA", 7f, k.szary, 800, odstepLiter = 0.05f, modifier = Modifier.padding(start = 2.dp, bottom = 5.dp))
    Box(modifier = Modifier.padding(bottom = 11.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(k.karta)
                .border(1.dp, k.ramka, RoundedCornerShape(12.dp))
                .clickable { menuOtwarte = true }
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Napis(if (filtr == null) "Wszystkie akcje" else nazwaAkcji(filtr), 8f, k.tekst, 700, modifier = Modifier.weight(1f))
            Ikona(Ikony.strzalka, k.szary, 16.dp, modifier = Modifier.padding(start = 4.dp).rotate(if (menuOtwarte) -90f else 90f))
        }
        DropdownMenu(expanded = menuOtwarte, onDismissRequest = { menuOtwarte = false }, containerColor = k.karta) {
            DropdownMenuItem(text = { Napis("Wszystkie akcje", 8f, k.tekst, 700) }, onClick = {
                filtr = null
                menuOtwarte = false
            })
            for (a in akcje) {
                DropdownMenuItem(text = { Napis(nazwaAkcji(a), 8f, k.tekst, 700) }, onClick = {
                    filtr = a
                    menuOtwarte = false
                })
            }
        }
    }

    if (blad != null) {
        KartaBledu(blad!!) { odswiez++ }
    }
    val lista = logi
    if (lista == null) {
        if (blad == null) Ladowanie()
        return
    }
    if (lista.isEmpty()) {
        Napis("Brak zdarzeń", 8f, k.szary, 500, wysrodkuj = true, modifier = Modifier.fillMaxWidth().padding(16.dp))
        return
    }
    Karta(odstep = PaddingValues(0.dp)) {
        lista.forEachIndexed { i, log ->
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                    val (tlo, kolor) = koloryAkcji(log.akcja)
                    Napis(
                        nazwaAkcji(log.akcja), 6f, kolor, 800,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (k.ciemny) kolor.copy(alpha = 0.18f) else tlo)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    Napis(ladnaData(log.czas), 6f, k.szary, 500)
                }
                Napis(log.email ?: "–", 8f, k.tekst, 800)
                if (!log.szczegoly.isNullOrBlank()) {
                    Napis(log.szczegoly, 7f, k.szary, 500, modifier = Modifier.padding(top = 3.dp))
                }
            }
            if (i < lista.size - 1) {
                HorizontalDivider(color = k.linia)
            }
        }
    }
    if (strona < stron) {
        Spacer(Modifier.height(12.dp))
        PrzyciskObrys("Pokaż więcej") {
            zakres.launch {
                try {
                    val wynik = ApiClient.api.logi(strona = strona + 1, akcja = filtr)
                    logi = lista + wynik.logi
                    strona++
                    stron = wynik.liczbaStron
                } catch (e: Exception) {
                    komunikat(bladApi(e))
                }
            }
        }
    }
}
