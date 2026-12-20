package pl.airmove.app.konto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.model.EdycjaMiejsca
import pl.airmove.app.data.model.Miejsce
import pl.airmove.app.data.model.Miejscowosc
import pl.airmove.app.data.model.NoweMiejsce

//onUsun zwraca false -> wiersz wraca na miejsce
@Composable
fun PrzesunDoUsuniecia(
    klucz: Any,
    zaokraglenie: Dp = 0.dp,
    onUsun: suspend () -> Boolean,
    content: @Composable () -> Unit
) {
    val stan = rememberSwipeToDismissBoxState()
    LaunchedEffect(stan.currentValue, klucz) {
        if (stan.currentValue == SwipeToDismissBoxValue.EndToStart) {
            if (!onUsun()) {
                stan.reset()
            }
        }
    }
    SwipeToDismissBox(
        state = stan,
        enableDismissFromStartToEnd = false,
        modifier = Modifier.clip(RoundedCornerShape(zaokraglenie)),
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFD65D50))
                    .padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Ikona(Ikony.kosz, Color.White, 16.dp)
                    Napis("Usuń", 8f, Color.White, 800)
                }
            }
        }
    ) {
        content()
    }
}

@Composable
fun UlubioneScreen(onWstecz: () -> Unit) {
    val k = kk()
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()

    var miejsca by remember { mutableStateOf<List<Miejsce>>(emptyList()) }
    var oceny by remember { mutableStateOf<Map<Int, Int?>>(emptyMap()) }
    var ladowanie by remember { mutableStateOf(true) }
    var blad by remember { mutableStateOf<String?>(null) }
    var odswiez by remember { mutableIntStateOf(0) }
    var dodawanie by remember { mutableStateOf(false) }
    var edytowane by remember { mutableStateOf<Miejsce?>(null) }

    LaunchedEffect(odswiez) {
        blad = null
        try {
            miejsca = ApiClient.api.miejsca()
            ladowanie = false
            oceny = coroutineScope {
                miejsca.map { m ->
                    async { m.id to (try { ApiClient.api.ocenaTeraz(m.lat, m.lon).ocena } catch (e: Exception) { null }) }
                }.awaitAll().toMap()
            }
        } catch (e: Exception) {
            blad = bladApi(e)
            ladowanie = false
        }
    }

    BackHandlerDodawania(dodawanie) { dodawanie = false }

    SzkieletPodstrony(
        nadtytul = "Lokalizacje",
        tytul = if (dodawanie) "Dodaj miejsce" else "Ulubione miejsca",
        onWstecz = { if (dodawanie) dodawanie = false else onWstecz() }
    ) {
        if (blad != null) {
            KartaBledu(blad!!) { odswiez++ }
        }
        if (dodawanie) {
            DodawanieMiejsca(onDodano = {
                dodawanie = false
                ladowanie = true
                odswiez++
            })
            return@SzkieletPodstrony
        }
        if (ladowanie) {
            Ladowanie()
            return@SzkieletPodstrony
        }

        if (miejsca.isEmpty()) {
            Karta(modifier = Modifier.padding(bottom = 12.dp)) {
                Napis("Nie masz jeszcze ulubionych miejsc", 10f, k.tekst, 800)
                Napis("Dodaj np. dom, pracę albo park – dostaniesz powiadomienie, gdy będzie dobra pora na wyjście.", 8f, k.szary, 500, modifier = Modifier.padding(top = 3.dp))
            }
        } else {
            Napis("Przesuń kartę w lewo, aby usunąć", 7f, k.szary, 500, wysrodkuj = true, modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp))
        }

        for (m in miejsca) {
            key(m.id) {
                Box(modifier = Modifier.padding(bottom = 9.dp)) {
                    PrzesunDoUsuniecia(klucz = m.id, zaokraglenie = 16.dp, onUsun = {
                        try {
                            ApiClient.api.usunMiejsce(m.id)
                            miejsca = miejsca.filter { it.id != m.id }
                            komunikat("Usunięto „" + m.nazwa + "”")
                            true
                        } catch (e: Exception) {
                            komunikat(bladApi(e))
                            false
                        }
                    }) {
                        KartaMiejsca(m, oceny[m.id], oceny.containsKey(m.id)) { edytowane = m }
                    }
                }
            }
        }

        if (miejsca.size < 10) {
            PrzyciskObrys("Dodaj miejsce", ikona = Ikony.plus, przerywany = true) { dodawanie = true }
        } else {
            Napis("Masz już 10 miejsc – to maksimum.", 7f, k.szary, 500, wysrodkuj = true, modifier = Modifier.fillMaxWidth())
        }
    }

    val e = edytowane
    if (e != null) {
        EdycjaMiejscaDialog(
            miejsce = e,
            onZamknij = { edytowane = null },
            onZapisz = { nazwa, powiadomienia ->
                zakres.launch {
                    try {
                        val nowe = ApiClient.api.edytujMiejsce(e.id, EdycjaMiejsca(nazwa = nazwa, powiadomienia = powiadomienia))
                        miejsca = miejsca.map { if (it.id == nowe.id) nowe else it }
                        edytowane = null
                    } catch (ex: Exception) {
                        komunikat(bladApi(ex))
                    }
                }
            }
        )
    }
}

@Composable
private fun BackHandlerDodawania(wlaczony: Boolean, onWstecz: () -> Unit) {
    androidx.activity.compose.BackHandler(enabled = wlaczony, onBack = onWstecz)
}

@Composable
private fun KartaMiejsca(m: Miejsce, ocena: Int?, ocenaPobrana: Boolean, onEdytuj: () -> Unit) {
    val k = kk()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(k.karta)
            .border(1.dp, k.ramka, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (ocenaPobrana) {
            KolkoOceny(ocena)
        } else {
            Ladowanie(Modifier.size(34.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Napis(m.nazwa, 10f, k.tekst, 800)
            Napis(
                (if (m.powiadomienia) "Powiadomienia włączone" else "Bez powiadomień") +
                    " · " + String.format("%.2f, %.2f", m.lat, m.lon),
                7f, k.szary, 500
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(k.akcentTlo)
                .clickable(onClick = onEdytuj),
            contentAlignment = Alignment.Center
        ) {
            Ikona(Ikony.suwaki, k.akcentTekst, 17.dp)
        }
    }
}

@Composable
private fun DodawanieMiejsca(onDodano: () -> Unit) {
    val k = kk()
    val zakres = rememberCoroutineScope()
    val komunikat = rememberKomunikat()

    var szukane by remember { mutableStateOf("") }
    var wyniki by remember { mutableStateOf<List<Miejscowosc>>(emptyList()) }
    var szukanie by remember { mutableStateOf(false) }
    var wybrana by remember { mutableStateOf<Miejscowosc?>(null) }
    var nazwa by remember { mutableStateOf("") }
    var zapisywanie by remember { mutableStateOf(false) }

    //debounce 0.4 s
    LaunchedEffect(szukane) {
        if (szukane.trim().length < 2) {
            wyniki = emptyList()
            return@LaunchedEffect
        }
        delay(400)
        szukanie = true
        wyniki = try { ApiClient.api.szukajMiejscowosci(szukane.trim()) } catch (e: Exception) { emptyList() }
        szukanie = false
    }

    PoleTekstowe(szukane, {
        szukane = it
        wybrana = null
    }, "Szukaj miejscowości", Ikony.pinezka, modifier = Modifier.padding(bottom = 12.dp))

    val w = wybrana
    if (w == null) {
        if (szukanie) {
            Ladowanie()
        } else if (wyniki.isNotEmpty()) {
            Karta(odstep = PaddingValues(horizontal = 13.dp, vertical = 2.dp)) {
                wyniki.forEachIndexed { i, m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable {
                                wybrana = m
                                nazwa = m.nazwa.take(30)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        IkonaMenu(Ikony.pinezka)
                        Column(modifier = Modifier.weight(1f)) {
                            Napis(m.nazwa, 10f, k.tekst, 800)
                            if (m.wojewodztwo != null) {
                                Napis(m.wojewodztwo.replaceFirstChar { it.uppercase() }, 7f, k.szary, 500)
                            }
                        }
                        Ikona(Ikony.strzalka, k.szary, 16.dp)
                    }
                    if (i < wyniki.size - 1) {
                        HorizontalDivider(color = k.linia)
                    }
                }
            }
        } else if (szukane.trim().length >= 2) {
            Napis("Nic nie znaleziono", 8f, k.szary, 500, wysrodkuj = true, modifier = Modifier.fillMaxWidth().padding(16.dp))
        } else {
            Napis("Wpisz co najmniej 2 litery nazwy miejscowości", 8f, k.szary, 500, wysrodkuj = true, modifier = Modifier.fillMaxWidth().padding(16.dp))
        }
        return
    }

    Karta {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IkonaMenu(Ikony.pinezka)
            Column {
                Napis(w.nazwa, 10f, k.tekst, 800)
                Napis((w.wojewodztwo?.let { it.replaceFirstChar { c -> c.uppercase() } + " · " } ?: "") + String.format("%.3f, %.3f", w.lat, w.lon), 7f, k.szary, 500)
            }
        }
        Spacer(Modifier.height(12.dp))
        EtykietaGrupy("Nazwa miejsca")
        PoleTekstowe(nazwa, { nazwa = it.take(30) }, "np. Dom, Praca, Park")
        Napis(nazwa.length.toString() + "/30", 6f, k.szary, 500, modifier = Modifier.align(Alignment.End).padding(top = 4.dp))
    }
    Spacer(Modifier.height(12.dp))
    PrzyciskObrys("Wybierz to miejsce", ikona = Ikony.ptaszek) {
        if (nazwa.isBlank() || zapisywanie) {
            return@PrzyciskObrys
        }
        zapisywanie = true
        zakres.launch {
            try {
                ApiClient.api.dodajMiejsce(NoweMiejsce(nazwa.trim(), w.lat, w.lon))
                komunikat("Dodano „" + nazwa.trim() + "”")
                onDodano()
            } catch (e: Exception) {
                komunikat(bladApi(e))
            }
            zapisywanie = false
        }
    }
}

@Composable
private fun EdycjaMiejscaDialog(miejsce: Miejsce, onZamknij: () -> Unit, onZapisz: (String, Boolean) -> Unit) {
    val k = kk()
    var nazwa by remember { mutableStateOf(miejsce.nazwa) }
    var powiadomienia by remember { mutableStateOf(miejsce.powiadomienia) }
    AlertDialog(
        onDismissRequest = onZamknij,
        containerColor = k.karta,
        shape = RoundedCornerShape(22.dp),
        title = { Napis("Edytuj miejsce", 15f, k.tekst, 800) },
        text = {
            Column {
                EtykietaGrupy("Nazwa")
                PoleTekstowe(nazwa, { nazwa = it.take(30) }, "Nazwa miejsca")
                Spacer(Modifier.height(8.dp))
                WierszPrzelacznika(Ikony.dzwonek, "Powiadomienia", "Dobra pora i złe warunki tutaj", powiadomienia, { powiadomienia = it }, linia = false)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (nazwa.isNotBlank()) onZapisz(nazwa.trim(), powiadomienia) }) {
                Napis("Zapisz", 9f, k.akcentTekst, 800)
            }
        },
        dismissButton = {
            TextButton(onClick = onZamknij) { Napis("Anuluj", 9f, k.szary, 800) }
        }
    )
}
