package pl.airmove.app.pogoda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.konto.Manrope
import pl.airmove.app.konto.px
import pl.airmove.app.konto.kk
import pl.airmove.app.data.model.AlergiaWybor
import pl.airmove.app.data.model.EdycjaUstawien
import pl.airmove.app.data.model.DzienPrognozy
import pl.airmove.app.data.model.Konto
import pl.airmove.app.data.model.Miejsce
import pl.airmove.app.data.model.Miejscowosc
import pl.airmove.app.data.model.NoweMiejsce
import pl.airmove.app.data.model.Powiadomienie
import pl.airmove.app.ui.theme.Wyglad
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private data class CzynnikPogody(
    val nazwa: String,
    val szczegoly: String,
    val wartoscPaska: Float,
    val kolorPaska: Color,
    val wyrozniony: Boolean = false,
    val opis: String? = null
)

private data class PodsumowaniePogody(
    val ocena: Int?,
    val godzinaAktualizacji: String,
    val kategoria: String,
    val rekomendacja: String,
    val opis: String,
    val powietrze: String,
    val pylki: String,
    val deszcz: String,
    val czynniki: List<CzynnikPogody>
)

@Composable
fun PogodaScreen(onEdytuj: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lokalizacja by remember { mutableStateOf(PogodaLokalizacjaStore.wczytaj(context)) }
    var daneEkranu by remember { mutableStateOf(PogodaRepository.wczytajCache(context, lokalizacja)) }
    var imieUzytkownika by remember { mutableStateOf<String?>(null) }
    var alergie by remember { mutableStateOf<List<AlergiaWybor>>(emptyList()) }
    var aktywnosc by rememberSaveable { mutableStateOf("bieganie") }
    var zapisywanieAktywnosci by remember { mutableStateOf(false) }
    var ladowanie by remember { mutableStateOf(daneEkranu == null) }
    var bladAktywnosci by remember { mutableStateOf<String?>(null) }

    var pokazWyborMiasta by remember { mutableStateOf(false) }
    var pokazPowiadomienia by remember { mutableStateOf(false) }
    var wybranyDzien by remember { mutableStateOf<DzienPrognozy?>(null) }

    var zapytanieMiasta by remember { mutableStateOf("") }
    var wynikiMiast by remember { mutableStateOf<List<Miejscowosc>>(emptyList()) }
    var ulubioneMiejsca by remember { mutableStateOf<List<Miejsce>>(emptyList()) }
    var szukanieMiasta by remember { mutableStateOf(false) }
    var bladMiasta by remember { mutableStateOf<String?>(null) }

    var powiadomienia by remember { mutableStateOf<List<Powiadomienie>>(emptyList()) }
    var liczbaNieprzeczytanych by remember { mutableIntStateOf(0) }
    var stronaPowiadomien by remember { mutableIntStateOf(1) }
    var czyWiecejPowiadomien by remember { mutableStateOf(false) }
    var ladowaniePowiadomien by remember { mutableStateOf(false) }
    var bladPowiadomien by remember { mutableStateOf<String?>(null) }

    val odswiezPogode: suspend () -> Unit = {
        ladowanie = true
        try {
            daneEkranu = PogodaRepository.odswiez(context, lokalizacja)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            daneEkranu = PogodaRepository.wczytajCache(context, lokalizacja)
        } finally {
            ladowanie = false
        }
    }

    LaunchedEffect(lokalizacja.lat, lokalizacja.lon) {
        daneEkranu = PogodaRepository.wczytajCache(context, lokalizacja)
        odswiezPogode()
    }

    LaunchedEffect(pokazWyborMiasta) {
        if (pokazWyborMiasta) {
            bladMiasta = null
            apiResult { ApiClient.api.miejsca() }
                .onSuccess { ulubioneMiejsca = it }
                .onFailure { bladMiasta = komunikatBledu(it) }
        }
    }

    LaunchedEffect(Unit) {
        launch {
            apiResult { ApiClient.api.mojeKonto() }
                .onSuccess { konto: Konto -> imieUzytkownika = konto.imie }
        }
        launch {
            apiResult { ApiClient.api.ustawienia() }
                .onSuccess { ustawienia -> aktywnosc = ustawienia.aktywnosc.lowercase() }
        }
        launch {
            apiResult { ApiClient.api.alergie() }
                .onSuccess { alergie = it }
        }
        launch {
            apiResult { ApiClient.api.powiadomienia(strona = 1, naStrone = 1) }
                .onSuccess { liczbaNieprzeczytanych = it.nieprzeczytane }
        }
    }

    val jednostkaTemperatury = Wyglad.temperatura
    val jednostkaWiatru = Wyglad.wiatr
    val podsumowanie = remember(daneEkranu, alergie, jednostkaTemperatury, jednostkaWiatru) {
        utworzPodsumowanie(daneEkranu, alergie, jednostkaTemperatury, jednostkaWiatru)
    }

    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Manrope)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PogodaTlo)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        if (daneEkranu?.nieaktualne != false) {
            BrakPolaczeniaBanner(
                tekst = tekstStatusu(daneEkranu, ladowanie),
                ladowanie = ladowanie,
                onPonow = { scope.launch { odswiezPogode() } }
            )
            Spacer(Modifier.height(6.dp))
        }

        NaglowekPogody(
            imie = imieUzytkownika ?: "Użytkowniku",
            lokalizacja = lokalizacja.nazwa,
            liczbaNieprzeczytanych = liczbaNieprzeczytanych,
            onLokalizacjaClick = { pokazWyborMiasta = true },
            onPowiadomieniaClick = {
                pokazPowiadomienia = true
                scope.launch {
                    ladowaniePowiadomien = true
                    bladPowiadomien = null
                    apiResult { ApiClient.api.powiadomienia(strona = 1, naStrone = 10) }
                        .onSuccess { lista ->
                            powiadomienia = lista.powiadomienia
                            liczbaNieprzeczytanych = lista.nieprzeczytane
                            czyWiecejPowiadomien = lista.czyWiecej
                            stronaPowiadomien = 1
                            if (lista.nieprzeczytane > 0) {
                                val marked = apiResult { ApiClient.api.oznaczPrzeczytane() }
                                if (marked.isSuccess) {
                                    powiadomienia = powiadomienia.map { it.copy(przeczytane = true) }
                                    liczbaNieprzeczytanych = 0
                                }
                            }
                        }
                        .onFailure { bladPowiadomien = komunikatBledu(it) }
                    ladowaniePowiadomien = false
                }
            }
        )

        Spacer(Modifier.height(10.dp))

        KartaAktualnychWarunkow(
            podsumowanie = podsumowanie
        )

        Spacer(Modifier.height(14.dp))

        KartaCzynnikow(podsumowanie.czynniki, podsumowanie.ocena)

        Spacer(Modifier.height(22.dp))

        SekcjaPrognozyDlugoterminowej(
            dni = daneEkranu?.prognozaDni?.dni ?: if (daneEkranu == null) null else emptyList(),
            jednostkaTemperatury = jednostkaTemperatury,
            onSzczegoly = { dni -> wybranyDzien = dni.firstOrNull() },
            onDzienClick = { wybranyDzien = it }
        )

        Spacer(Modifier.height(20.dp))

        SekcjaAktywnosci(
            wybranaAktywnosc = aktywnosc,
            zapisywanie = zapisywanieAktywnosci,
            blad = bladAktywnosci,
            onEdytuj = onEdytuj,
            onWybor = { nowaAktywnosc ->
                if (!zapisywanieAktywnosci && nowaAktywnosc != aktywnosc) {
                    val poprzednia = aktywnosc
                    aktywnosc = nowaAktywnosc
                    bladAktywnosci = null
                    scope.launch {
                        zapisywanieAktywnosci = true
                        apiResult {
                            ApiClient.api.edytujUstawienia(EdycjaUstawien(aktywnosc = nowaAktywnosc))
                        }.onSuccess {
                            aktywnosc = it.aktywnosc.lowercase()
                            odswiezPogode()
                        }.onFailure {
                            aktywnosc = poprzednia
                            bladAktywnosci = komunikatBledu(it)
                        }
                        zapisywanieAktywnosci = false
                    }
                }
            }
        )

        Spacer(Modifier.height(20.dp))

        val punktyPrognozy = daneEkranu?.prognoza?.godziny?.map {
            PunktPrognozy(godzina = krotkaGodzina(it.godzina), ocena = it.ocena)
        }.orEmpty()
        val najlepszySurowy = daneEkranu?.prognoza?.najlepsza
        val najlepszyIndeks = najlepszySurowy?.let { najlepsza ->
            daneEkranu?.prognoza?.godziny?.indexOfFirst { it.godzina == najlepsza.godzina }
                ?.takeIf { it >= 0 }
        }
        val najlepszaGodzina = najlepszySurowy?.godzina?.let(::krotkaGodzina)
        val okno = najlepszaGodzina?.let(::oknoNajlepszejPory) ?: ""

        SekcjaPrognozy24h(
            najlepszaGodzina = najlepszaGodzina,
            okno = okno,
            punkty = punktyPrognozy,
            najlepszyIndeks = najlepszyIndeks
        )

        Spacer(Modifier.height(22.dp))
    }

    if (pokazWyborMiasta) {
        AlertDialog(
            onDismissRequest = { pokazWyborMiasta = false },
            title = { Text("Wybierz miejscowość", color = PogodaTekst) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = zapytanieMiasta,
                        onValueChange = {
                        zapytanieMiasta = it
                        wynikiMiast = emptyList()
                        bladMiasta = null
                    },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Szukaj miejscowości") },
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            if (zapytanieMiasta.trim().length >= 2 && !szukanieMiasta) {
                                scope.launch {
                                    szukanieMiasta = true
                                    bladMiasta = null
                                    apiResult { ApiClient.api.szukajMiejscowosci(zapytanieMiasta.trim()) }
                                        .onSuccess { wynikiMiast = it }
                                        .onFailure { bladMiasta = komunikatBledu(it) }
                                    szukanieMiasta = false
                                }
                            }
                        },
                        enabled = zapytanieMiasta.trim().length >= 2 && !szukanieMiasta,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (szukanieMiasta) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Text("Szukaj")
                    }
                    bladMiasta?.let { Text(it, color = kk().czerwony, fontSize = px(12f)) }
                    if (wynikiMiast.isNotEmpty()) {
                        Text("Wyniki wyszukiwania", color = PogodaSzary, fontSize = px(11f), fontWeight = FontWeight.SemiBold)
                        wynikiMiast.forEach { miasto ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).clickable {
                                        val wybrane = WybranaLokalizacja(
                                            nazwa = listOfNotNull(miasto.nazwa, miasto.wojewodztwo).joinToString(", "),
                                            lat = miasto.lat,
                                            lon = miasto.lon
                                        )
                                        PogodaLokalizacjaStore.zapisz(context, wybrane)
                                        lokalizacja = wybrane
                                        pokazWyborMiasta = false
                                    }.padding(vertical = 6.dp)
                                ) {
                                    Text(miasto.nazwa, color = PogodaTekst, fontWeight = FontWeight.Medium)
                                    miasto.wojewodztwo?.let { Text(it, color = PogodaSzary, fontSize = px(11f)) }
                                }
                                TextButton(onClick = {
                                    scope.launch {
                                        apiResult {
                                            ApiClient.api.dodajMiejsce(
                                                NoweMiejsce(miasto.nazwa, miasto.lat, miasto.lon)
                                            )
                                        }.onSuccess {
                                            ulubioneMiejsca = ulubioneMiejsca + it
                                        }.onFailure { bladMiasta = komunikatBledu(it) }
                                    }
                                }) { Text("Zapisz") }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ulubione miejsca", color = PogodaSzary, fontSize = px(11f), fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = {
                            scope.launch {
                                apiResult { ApiClient.api.miejsca() }
                                    .onSuccess { ulubioneMiejsca = it }
                                    .onFailure { bladMiasta = komunikatBledu(it) }
                            }
                        }) { Text("Odśwież") }
                    }
                    if (ulubioneMiejsca.isEmpty()) {
                        Text("Brak zapisanych miejsc lub brak dostępu do konta.", color = PogodaSzary, fontSize = px(11f))
                    } else {
                        ulubioneMiejsca.forEach { miejsce ->
                            Text(
                                miejsce.nazwa,
                                color = PogodaTekst,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val wybrane = WybranaLokalizacja(miejsce.nazwa, miejsce.lat, miejsce.lon)
                                        PogodaLokalizacjaStore.zapisz(context, wybrane)
                                        lokalizacja = wybrane
                                        pokazWyborMiasta = false
                                    }
                                    .padding(vertical = 9.dp, horizontal = 5.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pokazWyborMiasta = false }) { Text("Zamknij") } }
        )
    }

    if (pokazPowiadomienia) {
        AlertDialog(
            onDismissRequest = { pokazPowiadomienia = false },
            title = { Text("Powiadomienia", color = PogodaTekst) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (ladowaniePowiadomien) {
                        CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    }
                    bladPowiadomien?.let { Text(it, color = kk().czerwony, fontSize = px(12f)) }
                    if (!ladowaniePowiadomien && powiadomienia.isEmpty() && bladPowiadomien == null) {
                        Text("Brak powiadomień.", color = PogodaSzary)
                    }
                    powiadomienia.forEach { powiadomienie ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (powiadomienie.przeczytane) PogodaKarta else PogodaPasek)
                                .border(1.dp, PogodaRamka, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(powiadomienie.tytul ?: "AirMove", color = PogodaTekst, fontWeight = FontWeight.SemiBold)
                            Text(powiadomienie.tresc.orEmpty(), color = PogodaSzary, fontSize = px(12f))
                            Text(powiadomienie.wyslano.replace('T', ' ').take(16), color = PogodaSzary, fontSize = px(10f))
                        }
                    }
                    if (czyWiecejPowiadomien) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    ladowaniePowiadomien = true
                                    val nextPage = stronaPowiadomien + 1
                                    apiResult { ApiClient.api.powiadomienia(strona = nextPage, naStrone = 10) }
                                        .onSuccess {
                                            powiadomienia = powiadomienia + it.powiadomienia
                                            stronaPowiadomien = nextPage
                                            czyWiecejPowiadomien = it.czyWiecej
                                        }
                                        .onFailure { bladPowiadomien = komunikatBledu(it) }
                                    ladowaniePowiadomien = false
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) { Text("Pokaż więcej") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pokazPowiadomienia = false }) { Text("Zamknij") } }
        )
    }

    wybranyDzien?.let { dzien ->
        AlertDialog(
            onDismissRequest = { wybranyDzien = null },
            title = { Text("${dzien.dzien} · ${dzien.opis}", color = PogodaTekst) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Ocena dnia: ${dzien.ocena}/100", color = PogodaZielonyCiemny, fontWeight = FontWeight.Bold)
                    Text(
                        dzien.najlepszaGodzina?.let { "Najlepsza pora na aktywność: $it" }
                            ?: "Brak zalecanej pory na aktywność (ocena dnia poniżej 50 punktów).",
                        color = PogodaTekst
                    )
                    Text(
                        "Temperatura: ${formatTemperatura(dzien.tempMin.toDouble(), jednostkaTemperatury)} – ${formatTemperatura(dzien.tempMax.toDouble(), jednostkaTemperatury)}",
                        color = PogodaSzary
                    )
                    Text("Szansa opadów: ${dzien.szansaDeszczu}%", color = PogodaSzary)
                    Text("Maksymalny wiatr: ${formatWiatr(dzien.wiatrMax.toDouble(), jednostkaWiatru)}", color = PogodaSzary)
                    Text("PM2.5: ${dzien.pm25?.let { "$it µg/m³" } ?: "brak danych"}", color = PogodaSzary)
                    Text("Alergen: ${dzien.najgorszyPylek ?: "brak istotnego alergenu"}", color = PogodaSzary)
                    if (dzien.powody.isNotEmpty()) {
                        Text("Co obniża ocenę", color = PogodaTekst, fontWeight = FontWeight.SemiBold)
                        dzien.powody.forEach { powod ->
                            Text("${nazwaCzynnika(powod.czynnik)}: −${powod.obnizenie} pkt", color = PogodaSzary)
                        }
                    }
                    if (dzien.godziny.isNotEmpty()) {
                        Text("Ocena w ciągu dnia", color = PogodaTekst, fontWeight = FontWeight.SemiBold)
                        dzien.godziny.forEach { godzina ->
                            Text("${godzina.godzina}  ·  ${godzina.ocena}/100", color = PogodaSzary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { wybranyDzien = null }) { Text("Zamknij") } }
        )
    }

    }
}

@Composable
private fun BrakPolaczeniaBanner(
    tekst: String,
    ladowanie: Boolean,
    onPonow: () -> Unit
) {
    val k = kk()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(k.pomaranczowyTlo)
            .border(1.dp, k.pomaranczowy, RoundedCornerShape(11.dp))
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ladowanie) {
            CircularProgressIndicator(Modifier.size(15.dp), color = k.pomaranczowy, strokeWidth = 2.dp)
        } else {
            Box(
                modifier = Modifier.size(15.dp).clip(CircleShape).background(k.pomaranczowy),
                contentAlignment = Alignment.Center
            ) {
                Text("!", color = Color.White, fontSize = px(10f), fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = tekst,
            color = k.pomaranczowy,
            fontSize = px(8f),
            modifier = Modifier.weight(1f).padding(start = 7.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Ponów",
            color = k.pomaranczowy,
            fontSize = px(8f),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(enabled = !ladowanie, onClick = onPonow).padding(start = 8.dp, top = 7.dp, bottom = 7.dp)
        )
    }
}

@Composable
private fun NaglowekPogody(
    imie: String,
    lokalizacja: String,
    liczbaNieprzeczytanych: Int,
    onLokalizacjaClick: () -> Unit,
    onPowiadomieniaClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "DZIEŃ DOBRY, ${imie.uppercase()}",
                color = PogodaSzary,
                fontSize = px(9f),
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.35.sp
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onLokalizacjaClick)
                    .padding(vertical = 3.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PogodaIkona("pin", PogodaZielony, 14.dp)
                Text(
                    text = lokalizacja,
                    color = PogodaTekst,
                    fontSize = px(13f),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 5.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("  ⌄", color = PogodaSzary, fontSize = px(14f))
            }
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .shadow(3.dp, CircleShape, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                .clip(CircleShape)
                .background(PogodaKarta)
                .border(1.dp, PogodaRamka, CircleShape)
                .clickable(onClick = onPowiadomieniaClick),
            contentAlignment = Alignment.Center
        ) {
            PogodaIkona("bell", PogodaTekst, 19.dp)
            if (liczbaNieprzeczytanych > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 7.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE3A64D))
                        .border(1.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun KartaAktualnychWarunkow(podsumowanie: PodsumowaniePogody) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .shadow(12.dp, RoundedCornerShape(23.dp), ambientColor = Color(0x252A916D), spotColor = Color(0x252A916D))
            .clip(RoundedCornerShape(23.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF23946B), Color(0xFF147550)),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 700f)
                )
            )
            .drawBehind {
                drawCircle(Color(0x16FFFFFF), radius = size.width * 0.46f, center = Offset(size.width * 0.91f, size.height * 0.12f))
                drawCircle(Color(0x0DFFFFFF), radius = size.width * 0.33f, center = Offset(size.width * 0.70f, size.height * 0.90f))
            }
            .padding(horizontal = 17.dp, vertical = 15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.clip(CircleShape).background(Color(0x33FFFFFF)).padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF9FE1C0)))
                Text("  Warunki teraz", color = Color.White, fontSize = px(8f), fontWeight = FontWeight.Medium)
            }
            Text("Aktualizacja ${podsumowanie.godzinaAktualizacji}", color = Color(0xFFD4EEE2), fontSize = px(7f))
        }

        Spacer(Modifier.height(15.dp))

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OcenaWKole(podsumowanie.ocena, Modifier.size(88.dp))
            Column(
                modifier = Modifier.weight(1f).padding(start = 15.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(podsumowanie.kategoria, color = Color(0xFFB5E5CE), fontSize = px(8f), fontWeight = FontWeight.Bold, letterSpacing = 0.35.sp)
                Spacer(Modifier.height(5.dp))
                Text(
                    podsumowanie.rekomendacja,
                    color = Color.White,
                    fontSize = px(15f),
                    lineHeight = px(17f),
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    podsumowanie.opis,
                    color = Color(0xFFD4EEE2),
                    fontSize = px(8f),
                    lineHeight = px(11f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x35FFFFFF)))

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniWarunek("cloud", "Powietrze", podsumowanie.powietrze, Modifier.weight(1f))
            SeparatorWarunku()
            MiniWarunek("leaf", "Pyłki", podsumowanie.pylki, Modifier.weight(1f))
            SeparatorWarunku()
            MiniWarunek("drop", "Deszcz", podsumowanie.deszcz, Modifier.weight(1f))
        }
    }
}

@Composable
private fun OcenaWKole(ocena: Int?, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawCircle(color = Color(0x45FFFFFF), style = Stroke(width = 5.dp.toPx()))
            drawArc(
                color = Color(0xFFE0F5E9),
                startAngle = -90f,
                sweepAngle = 360f * (ocena ?: 0).coerceIn(0, 100) / 100f,
                useCenter = false,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            Text(ocena?.toString() ?: "—", color = Color.White, fontSize = px(25f), lineHeight = px(27f), fontWeight = FontWeight.Bold)
            Text("/ 100", color = Color(0xFFB8E8D0), fontSize = px(7f))
        }
    }
}

@Composable
private fun MiniWarunek(
    ikona: String,
    etykieta: String,
    wartosc: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Top
    ) {
        PogodaIkona(ikona, Color(0xFFD5F0E2), 14.dp, modifier = Modifier.padding(top = 1.dp))
        Spacer(Modifier.width(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Text(
                etykieta,
                color = Color(0xFFB5E2CE),
                fontSize = px(8f),
                lineHeight = px(9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                wartosc,
                color = Color.White,
                fontSize = px(9f),
                lineHeight = px(10f),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SeparatorWarunku() {
    Box(Modifier.width(1.dp).height(33.dp).background(Color(0x35FFFFFF)))
}

@Composable
private fun KartaCzynnikow(czynniki: List<CzynnikPogody>, ocena: Int?) {
    val k = kk()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PogodaKarta)
            .border(1.dp, PogodaRamka, RoundedCornerShape(18.dp))
            .padding(horizontal = 13.dp, vertical = 13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("SZCZEGÓŁY WYNIKU", color = PogodaSzary, fontSize = px(8f), fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
                Text("Co wpływa na ocenę", color = PogodaTekst, fontSize = px(14f), fontWeight = FontWeight.Medium)
            }
            Text(
                ocena?.let { "$it / 100" } ?: "— / 100",
                color = k.akcentTekst,
                fontSize = px(8f),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(k.akcentTlo).padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
        czynniki.forEachIndexed { index, czynnik ->
            if (czynnik.wyrozniony) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(k.pomaranczowyTlo)
                        .border(1.dp, k.pomaranczowy, RoundedCornerShape(11.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    WierszCzynnika(czynnik)
                    czynnik.opis?.let {
                        Spacer(Modifier.height(3.dp))
                        Text(it, color = k.pomaranczowy, fontSize = px(8f), fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                WierszCzynnika(czynnik, Modifier.padding(horizontal = 3.dp, vertical = 4.dp))
            }
            if (index != czynniki.lastIndex) Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun WierszCzynnika(czynnik: CzynnikPogody, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(czynnik.nazwa, color = PogodaTekst, fontSize = px(9f), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(czynnik.szczegoly, color = PogodaSzary, fontSize = px(8f))
        }
        PogodaPasekPostepu(
            wartosc = czynnik.wartoscPaska,
            kolor = czynnik.kolorPaska,
            modifier = Modifier.weight(1f).padding(start = 9.dp)
        )
    }
}

@Composable
private fun SekcjaPrognozyDlugoterminowej(
    dni: List<DzienPrognozy>?,
    jednostkaTemperatury: String,
    onSzczegoly: (List<DzienPrognozy>) -> Unit,
    onDzienClick: (DzienPrognozy) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("PROGNOZA DŁUGOTERMINOWA", color = PogodaSzary, fontSize = px(9f), fontWeight = FontWeight.Medium, letterSpacing = 0.45.sp)
                Text("Najbliższe dni", color = PogodaTekst, fontSize = px(16f), lineHeight = px(19f), fontWeight = FontWeight.Medium)
            }
            dni?.takeIf { it.isNotEmpty() }?.let { dostepneDni ->
                Text(
                    "Szczegóły  ›",
                    color = PogodaZielonyCiemny,
                    fontSize = px(10f),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onSzczegoly(dostepneDni) }.padding(5.dp)
                )
            }
        }
        KartaBiala {
            when {
                dni == null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = PogodaZielony, strokeWidth = 2.dp)
                        Text("  Ładowanie prognozy...", color = PogodaSzary, fontSize = px(9f))
                    }
                }
                dni.isEmpty() -> {
                    Text(
                        "Prognoza na najbliższe dni jest teraz niedostępna.",
                        color = PogodaSzary,
                        fontSize = px(9f),
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 16.dp)
                    )
                }
                else -> {
                    dni.forEachIndexed { index, dzien ->
                        WierszPrognozyDnia(dzien, jednostkaTemperatury) { onDzienClick(dzien) }
                        if (index != dni.lastIndex) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(PogodaRamka))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WierszPrognozyDnia(dzien: DzienPrognozy, jednostkaTemperatury: String, onClick: () -> Unit) {
    val k = kk()
    Row(
        modifier = Modifier.fillMaxWidth().height(50.dp).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(dzien.dzien, color = PogodaTekst, fontSize = px(9f), fontWeight = FontWeight.Medium)
            val pora = dzien.najlepszaGodzina?.let { " · Najlepiej: $it" } ?: " · Brak dobrej pory"
            Text(dzien.opis + pora, color = PogodaSzary, fontSize = px(8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) {
            val ikona = when (dzien.ikona.lowercase(Locale.ROOT)) {
                "slonce" -> "sun"
                "deszcz" -> "cloudRain"
                "burza" -> "storm"
                "mgla" -> "fog"
                "snieg" -> "snow"
                "chmury" -> "cloud"
                else -> "cloud"
            }
            val kolorIkony = if (ikona == "sun") Color(0xFFE4B84F) else PogodaSzary
            PogodaIkona(ikona, kolorIkony, 18.dp)
        }
        Text(
            formatTemperatura(dzien.tempMax.toDouble(), jednostkaTemperatury),
            color = PogodaTekst,
            fontSize = px(9f),
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(38.dp)
        )
        Text(
            formatTemperatura(dzien.tempMin.toDouble(), jednostkaTemperatury),
            color = PogodaSzary,
            fontSize = px(8f),
            modifier = Modifier.width(34.dp)
        )
        Text(
            dzien.ocena.toString(),
            color = when {
                dzien.ocena >= 80 -> k.akcentTekst
                dzien.ocena >= 50 -> k.pomaranczowy
                else -> k.czerwony
            },
            fontSize = px(8f),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                .background(when {
                    dzien.ocena >= 80 -> k.akcentTlo
                    dzien.ocena >= 50 -> k.pomaranczowyTlo
                    else -> k.czerwonyTlo
                })
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SekcjaAktywnosci(
    wybranaAktywnosc: String,
    zapisywanie: Boolean,
    blad: String?,
    onEdytuj: () -> Unit,
    onWybor: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("DOPASUJ OCENĘ", color = PogodaSzary, fontSize = px(8f), fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
                Text("Co planujesz?", color = PogodaTekst, fontSize = px(15f), fontWeight = FontWeight.Medium)
            }
            Text("Edytuj", color = PogodaZielonyCiemny, fontSize = px(9f), fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onEdytuj).padding(5.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PrzyciskAktywnosci("Bieganie", "runner", wybranaAktywnosc == "bieganie", Modifier.weight(1.15f), zapisywanie) { onWybor("bieganie") }
            PrzyciskAktywnosci("Rower", "bike", wybranaAktywnosc == "rower", Modifier.weight(1f), zapisywanie) { onWybor("rower") }
            PrzyciskAktywnosci("Spacer", "walk", wybranaAktywnosc == "spacer", Modifier.weight(1f), zapisywanie) { onWybor("spacer") }
        }
        if (zapisywanie) {
            Text("Zapisywanie ustawień...", color = PogodaSzary, fontSize = px(9f))
        } else if (blad != null) {
            Text(blad, color = kk().czerwony, fontSize = px(9f))
        }
    }
}

@Composable
private fun PrzyciskAktywnosci(
    nazwa: String,
    ikona: String,
    wybrany: Boolean,
    modifier: Modifier = Modifier,
    zablokowany: Boolean = false,
    onClick: () -> Unit
) {
    val k = kk()
    Row(
        modifier = modifier
            .height(35.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (wybrany) k.akcentTlo else PogodaKarta)
            .border(if (wybrany) 1.5.dp else 1.dp, if (wybrany) k.akcent else PogodaRamka, RoundedCornerShape(12.dp))
            .clickable(enabled = !zablokowany, onClick = onClick)
            .padding(horizontal = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PogodaIkona(ikona, if (wybrany) k.akcentTekst else PogodaSzary, 17.dp)
        Text(
            nazwa,
            color = if (wybrany) k.akcentTekst else PogodaSzary,
            fontSize = px(8f),
            fontWeight = if (wybrany) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
private fun SekcjaPrognozy24h(
    najlepszaGodzina: String?,
    okno: String,
    punkty: List<PunktPrognozy>,
    najlepszyIndeks: Int?
) {
    val k = kk()
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("PROGNOZA 24 GODZ.", color = PogodaSzary, fontSize = px(8f), fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
                Text(
                    najlepszaGodzina?.let { "Najlepiej wyjść o $it" } ?: "Brak najlepszej godziny",
                    color = PogodaTekst,
                    fontSize = px(15f),
                    fontWeight = FontWeight.Medium
                )
            }
            if (okno.isNotBlank()) {
                Text(
                    "Najlepsze okno · $okno",
                    color = k.akcentTekst,
                    fontSize = px(8f),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(k.akcentTlo).padding(horizontal = 7.dp, vertical = 5.dp)
                )
            }
        }
        Prognoza24hWykres(punkty = punkty, najlepszyIndeks = najlepszyIndeks)
    }
}

private fun utworzPodsumowanie(
    daneEkranu: PogodaDaneEkranu?,
    alergie: List<AlergiaWybor>,
    jednostkaTemperatury: String,
    jednostkaWiatru: String
): PodsumowaniePogody {
    val ocena: Int? = daneEkranu?.ocena?.ocena
    val pomiar = daneEkranu?.dane?.godziny?.firstOrNull()
    val powody = daneEkranu?.ocena?.powody.orEmpty()
    val strata = powody.associate { it.czynnik.lowercase() to it.obnizenie }
    val maxStrata = strata.values.maxOrNull() ?: 0
    val najgorszy = strata.maxByOrNull { it.value }?.key

    val pylkiWybrane = alergie.filter { it.wybrana }
        .mapNotNull { alergia ->
            wartoscPylku(pomiar, alergia.nazwa)?.let { alergia.nazwa to it }
        }
        .maxByOrNull { it.second }

    val pm25 = pomiar?.pm25
    val pm10 = pomiar?.pm10
    val temp = pomiar?.tempOdczuwalna
    val wiatr = pomiar?.wiatr
    val deszcz = pomiar?.szansaDeszczu
    val pylkiValue = pylkiWybrane?.second

    val czynniki = when {
        pomiar == null -> listOf(
            CzynnikPogody("Smog PM2.5 / PM10", "Brak danych", 0f, Color(0xFF53A982)),
            CzynnikPogody("Pyłki", "Brak danych", 0f, Color(0xFFE2AD45)),
            CzynnikPogody("Temperatura odczuwalna", "Brak danych", 0f, Color(0xFF53A982)),
            CzynnikPogody("Wiatr", "Brak danych", 0f, Color(0xFF53A982)),
            CzynnikPogody("Deszcz", "Brak danych", 0f, Color(0xFF65AFC2))
        )
        else -> listOf(
            CzynnikPogody(
                nazwa = "Smog PM2.5 / PM10",
                szczegoly = "${pm25?.let(::liczba) ?: "—"} / ${pm10?.let(::liczba) ?: "—"} µg/m³",
                wartoscPaska = pasekStraty(strata["smog"] ?: 0, maxStrata),
                kolorPaska = Color(0xFF53A982),
                wyrozniony = najgorszy == "smog",
                opis = if (najgorszy == "smog") "Najbardziej obniża: smog" else null
            ),
            CzynnikPogody(
                nazwa = "Pyłki",
                szczegoly = pylkiWybrane?.let { "${it.first}: ${liczba(it.second)} ziarna/m³" }
                    ?: if (alergie.none { it.wybrana }) "Brak wybranych alergenów" else "Brak danych",
                wartoscPaska = pasekStraty(strata["pylki"] ?: 0, maxStrata),
                kolorPaska = Color(0xFFE2AD45),
                wyrozniony = najgorszy == "pylki",
                opis = if (najgorszy == "pylki") "Najbardziej obniża: ${pylkiWybrane?.first ?: "pyłki".lowercase()}" else null
            ),
            CzynnikPogody(
                nazwa = "Temperatura odczuwalna",
                szczegoly = temp?.let { formatTemperatura(it, jednostkaTemperatury) } ?: "Brak danych",
                wartoscPaska = pasekStraty(strata["temperatura"] ?: 0, maxStrata),
                kolorPaska = Color(0xFF53A982),
                wyrozniony = najgorszy == "temperatura",
                opis = if (najgorszy == "temperatura") "Najbardziej obniża: temperatura" else null
            ),
            CzynnikPogody(
                nazwa = "Wiatr",
                szczegoly = wiatr?.let { formatWiatr(it, jednostkaWiatru) } ?: "Brak danych",
                wartoscPaska = pasekStraty(strata["wiatr"] ?: 0, maxStrata),
                kolorPaska = Color(0xFF53A982),
                wyrozniony = najgorszy == "wiatr",
                opis = if (najgorszy == "wiatr") "Najbardziej obniża: wiatr" else null
            ),
            CzynnikPogody(
                nazwa = "Deszcz",
                szczegoly = deszcz?.let { "${it}%" } ?: "Brak danych",
                wartoscPaska = pasekStraty(strata["deszcz"] ?: 0, maxStrata),
                kolorPaska = Color(0xFF65AFC2),
                wyrozniony = najgorszy == "deszcz",
                opis = if (najgorszy == "deszcz") "Najbardziej obniża: opady" else null
            )
        )
    }

    // Progi prezentacji są zgodne z progami używanymi przez fuzzy/grade.py.
    val powietrzeText = when {
        pm25 == null && pm10 == null -> "Brak danych"
        (pm25 ?: 0.0) >= 110.0 || (pm10 ?: 0.0) >= 150.0 -> "Bardzo wysokie"
        (pm25 ?: 0.0) >= 75.0 || (pm10 ?: 0.0) >= 110.0 -> "Wysokie"
        (pm25 ?: 0.0) >= 13.0 || (pm10 ?: 0.0) >= 20.0 -> "Umiarkowane"
        else -> "Dobre"
    }
    val pylkiText = when {
        alergie.none { it.wybrana } -> "Nie dotyczy"
        pylkiValue == null -> "Brak danych"
        pylkiValue < 10.0 -> "Niskie"
        pylkiValue < 30.0 -> "Umiarkowane"
        pylkiValue < 60.0 -> "Wysokie"
        else -> "Bardzo wysokie"
    }

    // Kategorie i treści są warstwą prezentacji. Progi należy zatwierdzić
    // wspólnie z osobą odpowiedzialną za logikę rozmytą.
    val wymaganeLogowanie = daneEkranu?.komunikatBledu?.contains("401") == true
    val category = when {
        ocena == null && wymaganeLogowanie -> "WYMAGANE LOGOWANIE"
        ocena == null -> "BRAK OCENY"
        ocena >= 85 -> "BARDZO DOBRE"
        ocena >= 70 -> "DOBRE"
        ocena >= 50 -> "UMIARKOWANE"
        ocena >= 30 -> "SŁABE"
        else -> "BARDZO SŁABE"
    }
    val recommendation = when {
        ocena == null && wymaganeLogowanie -> "Zaloguj się, aby zobaczyć ocenę"
        ocena == null -> "Ocena jest chwilowo niedostępna"
        ocena >= 85 -> "Idealna pora, żeby wyjść"
        ocena >= 70 -> "Dobra pora na aktywność"
        ocena >= 50 -> "Możesz wyjść, zachowaj ostrożność"
        ocena >= 30 -> "Rozważ krótszą aktywność"
        else -> "Lepiej ograniczyć aktywność na zewnątrz"
    }
    val description = when {
        ocena == null && wymaganeLogowanie -> "Zaloguj się, aby otrzymać ocenę dopasowaną do Twojego profilu."
        ocena == null -> "Nie udało się pobrać oceny. Spróbuj ponownie później."
        ocena >= 85 -> "Powietrze i warunki sprzyjają aktywności."
        ocena >= 70 -> "Warunki są dość dobre dla wybranej aktywności."
        ocena >= 50 -> "Niektóre czynniki mogą obniżać komfort na zewnątrz."
        ocena >= 30 -> "Warunki mogą utrudniać aktywność na zewnątrz."
        else -> "Aktualne warunki są niekorzystne dla aktywności."
    }

    return PodsumowaniePogody(
        ocena = ocena,
        godzinaAktualizacji = daneEkranu?.dane?.godziny?.firstOrNull()?.godzina?.let(::krotkaGodzina)
            ?: daneEkranu?.ocena?.godzina?.let(::krotkaGodzina)
            ?: "—",
        kategoria = category,
        rekomendacja = recommendation,
        opis = description,
        powietrze = powietrzeText,
        pylki = pylkiText,
        deszcz = deszcz?.let { "$it%" } ?: "—",
        czynniki = czynniki
    )
}

private fun wartoscPylku(pomiar: pl.airmove.app.data.model.Godzina?, nazwa: String): Double? {
    val normalized = nazwa.trim().lowercase(Locale.ROOT)
    return when {
        normalized.contains("brzoz") -> pomiar?.pylkiBrzoza
        normalized.contains("olch") -> pomiar?.pylkiOlcha
        normalized.contains("traw") -> pomiar?.pylkiTrawy
        normalized.contains("bylic") -> pomiar?.pylkiBylica
        normalized.contains("ambroz") -> pomiar?.pylkiAmbrozja
        normalized.contains("oliw") -> pomiar?.pylkiOliwka
        else -> null
    }
}

private fun formatTemperatura(celsius: Double, jednostka: String): String {
    val wartosc = if (jednostka == "F") (celsius * 9.0 / 5.0 + 32.0) else celsius
    return "${wartosc.roundToInt()}°${if (jednostka == "F") "F" else "C"}"
}

private fun formatWiatr(kmh: Double, jednostka: String): String {
    return if (jednostka == "ms") "${liczba(kmh / 3.6)} m/s" else "${liczba(kmh)} km/h"
}

private fun nazwaCzynnika(czynnik: String): String = when (czynnik.lowercase(Locale.ROOT)) {
    "smog" -> "Smog"
    "pylki" -> "Pyłki"
    "temperatura" -> "Temperatura"
    "wiatr" -> "Wiatr"
    "deszcz" -> "Deszcz"
    else -> czynnik
}

private fun pasekStraty(strata: Int, maxStrata: Int): Float =
    if (strata <= 0 || maxStrata <= 0) 0f else (strata.toFloat() / maxStrata).coerceIn(0f, 1f)

private fun liczba(value: Double): String =
    String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')

private fun krotkaGodzina(raw: String): String = when {
    raw.length >= 16 && raw[10] == 'T' -> raw.substring(11, 16)
    raw.length >= 5 -> raw.substring(0, 5)
    else -> raw
}

private fun oknoNajlepszejPory(hour: String): String {
    return runCatching {
        val time = LocalTime.parse(hour)
        val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
        "${time.minusHours(1).format(formatter)}–${time.plusHours(1).format(formatter)}"
    }.getOrDefault("")
}

private fun tekstStatusu(dane: PogodaDaneEkranu?, ladowanie: Boolean): String {
    if (ladowanie) return "Pobieranie aktualnych danych..."
    val error = dane?.komunikatBledu.orEmpty().lowercase(Locale.ROOT)
    return when {
        error.contains("401") || error.contains("403") -> "Zaloguj się, aby zobaczyć ocenę dopasowaną do profilu"
        dane?.uzytoCache == true -> "Część danych niedostępna — ${PogodaRepository.wiekDanychTekst(dane.ostatniaAktualizacja)}"
        dane?.maDane == true -> "Dane nieaktualne — ${PogodaRepository.wiekDanychTekst(dane.ostatniaAktualizacja)}"
        dane != null -> "Nie udało się pobrać danych z serwera — spróbuj ponownie"
        else -> "Brak danych — sprawdź połączenie z serwerem i spróbuj ponownie"
    }
}


private suspend fun <T> apiResult(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}

private fun komunikatBledu(error: Throwable): String {
    val message = error.message.orEmpty()
    return when {
        message.contains("401") || message.contains("403") -> "Zaloguj się, aby skorzystać z tej funkcji."
        message.contains("Unable to resolve host", ignoreCase = true) || message.contains("failed to connect", ignoreCase = true) -> "Brak połączenia z serwerem."
        message.isBlank() -> "Nie udało się wykonać operacji."
        else -> "Nie udało się wykonać operacji."
    }
}
