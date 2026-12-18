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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.launch
import pl.airmove.app.data.model.AlergiaWybor
import pl.airmove.app.data.model.Miejsce
import pl.airmove.app.data.model.Miejscowosc
import pl.airmove.app.data.model.Powiadomienie
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private data class PodsumowaniePogody(
    val ocena: Int,
    val godzinaAktualizacji: String,
    val kategoria: String,
    val rekomendacja: String,
    val opis: String,
    val powietrze: String,
    val pylki: String,
    val deszcz: String,
    val czynniki: List<DemoCzynnikPogody>
)

@Composable
fun PogodaScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lokalizacja by remember { mutableStateOf(PogodaLokalizacjaStore.wczytaj(context)) }
    var daneEkranu by remember { mutableStateOf(PogodaRepository.wczytajCache(context, lokalizacja)) }
    var imieUzytkownika by remember { mutableStateOf("Ania") }
    var alergie by remember { mutableStateOf(PogodaRepository.alergieDemo()) }
    var aktywnosc by rememberSaveable { mutableStateOf(PogodaRepository.wczytajAktywnosc(context)) }
    var zapisywanieAktywnosci by remember { mutableStateOf(false) }
    var ladowanie by remember { mutableStateOf(false) }
    var bladAktywnosci by remember { mutableStateOf<String?>(null) }

    var pokazWyborMiasta by remember { mutableStateOf(false) }
    var pokazPowiadomienia by remember { mutableStateOf(false) }
    var pokazSzczegoly by remember { mutableStateOf(false) }
    var pokazEdycje by remember { mutableStateOf(false) }

    var zapytanieMiasta by remember { mutableStateOf("") }
    var wynikiMiast by remember { mutableStateOf<List<Miejscowosc>>(emptyList()) }
    var ulubioneMiejsca by remember { mutableStateOf(PogodaRepository.wczytajUlubione(context)) }
    var szukanieMiasta by remember { mutableStateOf(false) }
    var bladMiasta by remember { mutableStateOf<String?>(null) }

    var powiadomienia by remember { mutableStateOf(PogodaRepository.powiadomieniaDemo()) }
    var liczbaNieprzeczytanych by remember { mutableIntStateOf(1) }
    var czyWiecejPowiadomien by remember { mutableStateOf(false) }
    var ladowaniePowiadomien by remember { mutableStateOf(false) }
    var bladPowiadomien by remember { mutableStateOf<String?>(null) }

    val odswiezPogode: suspend () -> Unit = {
        ladowanie = true
        daneEkranu = PogodaRepository.odswiez(context, lokalizacja)
        ladowanie = false
    }

    LaunchedEffect(lokalizacja.lat, lokalizacja.lon) {
        daneEkranu = PogodaRepository.wczytajCache(context, lokalizacja)
    }

    val podsumowanie = remember(daneEkranu, alergie) {
        utworzPodsumowanie(daneEkranu, alergie)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PogodaTlo)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        NaglowekPogody(
            imie = imieUzytkownika,
            lokalizacja = lokalizacja.nazwa,
            liczbaNieprzeczytanych = liczbaNieprzeczytanych,
            onLokalizacjaClick = { pokazWyborMiasta = true },
            onPowiadomieniaClick = {
                pokazPowiadomienia = true
                powiadomienia = powiadomienia.map { it.copy(przeczytane = true) }
                liczbaNieprzeczytanych = 0
                bladPowiadomien = null
            }
        )

        Spacer(Modifier.height(10.dp))

        KartaAktualnychWarunkow(podsumowanie = podsumowanie)

        Spacer(Modifier.height(14.dp))

        KartaCzynnikow(podsumowanie.czynniki, podsumowanie.ocena)

        Spacer(Modifier.height(22.dp))

        SekcjaPrognozyDlugoterminowej(onSzczegoly = { pokazSzczegoly = true })

        Spacer(Modifier.height(20.dp))

        SekcjaAktywnosci(
            wybranaAktywnosc = aktywnosc,
            zapisywanie = zapisywanieAktywnosci,
            blad = bladAktywnosci,
            onEdytuj = { pokazEdycje = true },
            onWybor = { nowaAktywnosc ->
                if (nowaAktywnosc != aktywnosc) {
                    aktywnosc = nowaAktywnosc
                    PogodaRepository.zapiszAktywnosc(context, nowaAktywnosc)
                    bladAktywnosci = null
                    scope.launch { odswiezPogode() }
                }
            }
        )

        Spacer(Modifier.height(20.dp))

        val punktyPrognozy = daneEkranu?.prognoza?.godziny?.map {
            PunktPrognozy(godzina = krotkaGodzina(it.godzina), ocena = it.ocena)
        }.orEmpty().ifEmpty { punktyPodgladu() }
        val najlepszySurowy = daneEkranu?.prognoza?.najlepsza
        val najlepszyIndeks = najlepszySurowy?.let { najlepsza ->
            daneEkranu?.prognoza?.godziny?.indexOfFirst { it.godzina == najlepsza.godzina }
                ?.takeIf { it >= 0 }
        } ?: if (daneEkranu?.prognoza == null) 12 else null
        val najlepszaGodzina = najlepszySurowy?.godzina?.let(::krotkaGodzina)
            ?: if (daneEkranu?.prognoza == null) "17:00" else null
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
                                szukanieMiasta = true
                                bladMiasta = null
                                wynikiMiast = PogodaRepository.szukajMiejscowosci(zapytanieMiasta.trim())
                                if (wynikiMiast.isEmpty()) bladMiasta = "Nie znaleziono miejscowości w danych demonstracyjnych."
                                szukanieMiasta = false
                            }
                        },
                        enabled = zapytanieMiasta.trim().length >= 2 && !szukanieMiasta,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (szukanieMiasta) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Text("Szukaj")
                    }
                    bladMiasta?.let { Text(it, color = Color(0xFFB54747), fontSize = 12.sp) }
                    if (wynikiMiast.isNotEmpty()) {
                        Text("Wyniki wyszukiwania", color = PogodaSzary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
                                    miasto.wojewodztwo?.let { Text(it, color = PogodaSzary, fontSize = 11.sp) }
                                }
                                TextButton(onClick = {
                                    ulubioneMiejsca = PogodaRepository.dodajUlubione(context, miasto)
                                    bladMiasta = "Dodano do ulubionych."
                                }) { Text("Zapisz") }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ulubione miejsca", color = PogodaSzary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = {
                            ulubioneMiejsca = PogodaRepository.wczytajUlubione(context)
                        }) { Text("Odśwież") }
                    }
                    if (ulubioneMiejsca.isEmpty()) {
                        Text("Brak zapisanych miejsc.", color = PogodaSzary, fontSize = 11.sp)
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
                    if (!ladowaniePowiadomien && powiadomienia.isEmpty() && bladPowiadomien == null) {
                        Text("Brak powiadomień.", color = PogodaSzary)
                    }
                    powiadomienia.forEach { powiadomienie ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (powiadomienie.przeczytane) Color.White else Color(0xFFEFF8F2))
                                .border(1.dp, PogodaRamka, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(powiadomienie.tytul ?: "AirMove", color = PogodaTekst, fontWeight = FontWeight.SemiBold)
                            Text(powiadomienie.tresc.orEmpty(), color = PogodaSzary, fontSize = 12.sp)
                            Text(powiadomienie.wyslano.replace('T', ' ').take(16), color = PogodaSzary, fontSize = 10.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pokazPowiadomienia = false }) { Text("Zamknij") } }
        )
    }

    if (pokazSzczegoly) {
        AlertDialog(
            onDismissRequest = { pokazSzczegoly = false },
            title = { Text("Prognoza długoterminowa", color = PogodaTekst) },
            text = {
                Text(
                    "Demo.",
                    color = PogodaSzary
                )
            },
            confirmButton = { TextButton(onClick = { pokazSzczegoly = false }) { Text("Rozumiem") } }
        )
    }

    if (pokazEdycje) {
        AlertDialog(
            onDismissRequest = { pokazEdycje = false },
            title = { Text("Dostosuj ocenę", color = PogodaTekst) },
            text = {
                Text(
                    "Demo",
                    color = PogodaSzary
                )
            },
            confirmButton = { TextButton(onClick = { pokazEdycje = false }) { Text("Zamknij") } }
        )
    }
}

@Composable
private fun BrakPolaczeniaBanner(
    tekst: String,
    ladowanie: Boolean,
    onPonow: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFFFFF8E3))
            .border(1.dp, Color(0xFFEAD99A), RoundedCornerShape(11.dp))
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ladowanie) {
            CircularProgressIndicator(Modifier.size(15.dp), color = Color(0xFFE0B53C), strokeWidth = 2.dp)
        } else {
            Box(
                modifier = Modifier.size(15.dp).clip(CircleShape).background(Color(0xFFE0B53C)),
                contentAlignment = Alignment.Center
            ) {
                Text("!", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = tekst,
            color = Color(0xFF78682F),
            fontSize = 8.sp,
            modifier = Modifier.weight(1f).padding(start = 7.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Ponów",
            color = Color(0xFF806A28),
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(
                enabled = !ladowanie,
                onClick = onPonow
            ).padding(
                start = 8.dp,
                top = 7.dp,
                bottom = 7.dp
            )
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
                fontSize = 9.sp,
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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 5.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("  ⌄", color = PogodaSzary, fontSize = 14.sp)
            }
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .shadow(3.dp, CircleShape, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                .clip(CircleShape)
                .background(Color.White)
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
                Text("  Warunki teraz", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Medium)
            }
            Text("Aktualizacja ${podsumowanie.godzinaAktualizacji}", color = Color(0xFFD4EEE2), fontSize = 7.sp)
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
                Text(podsumowanie.kategoria, color = Color(0xFFB5E5CE), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.35.sp)
                Spacer(Modifier.height(5.dp))
                Text(
                    podsumowanie.rekomendacja,
                    color = Color.White,
                    fontSize = 15.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    podsumowanie.opis,
                    color = Color(0xFFD4EEE2),
                    fontSize = 8.sp,
                    lineHeight = 11.sp,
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
private fun OcenaWKole(ocena: Int, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawCircle(color = Color(0x45FFFFFF), style = Stroke(width = 5.dp.toPx()))
            drawArc(
                color = Color(0xFFE0F5E9),
                startAngle = -90f,
                sweepAngle = 360f * ocena.coerceIn(0, 100) / 100f,
                useCenter = false,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            Text(ocena.toString(), color = Color.White, fontSize = 25.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
            Text("/ 100", color = Color(0xFFB8E8D0), fontSize = 7.sp)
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
        modifier = modifier.padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(width = 18.dp, height = 22.dp), contentAlignment = Alignment.Center) {
            PogodaIkona(ikona, Color(0xFFD5F0E2), 14.dp)
        }
        Column(
            modifier = Modifier.padding(start = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(etykieta, color = Color(0xFFB5E2CE), fontSize = 7.sp, maxLines = 1)
            Text(wartosc, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun SeparatorWarunku() {
    Box(Modifier.width(1.dp).height(29.dp).background(Color(0x35FFFFFF)))
}

@Composable
private fun KartaCzynnikow(czynniki: List<DemoCzynnikPogody>, ocena: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(PogodaKarta)
            .border(1.dp, PogodaRamka, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("SZCZEGÓŁY WYNIKU", color = PogodaSzary, fontSize = 8.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
                Text("Co wpływa na ocenę", color = PogodaTekst, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Text(
                "$ocena / 100",
                color = PogodaZielonyCiemny,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFE9F7EF)).padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
        czynniki.forEachIndexed { index, czynnik ->
            if (czynnik.wyrozniony) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFFFFFBEF))
                        .border(1.dp, Color(0xFFE8D99F), RoundedCornerShape(11.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    WierszCzynnika(czynnik)
                    czynnik.opis?.let {
                        Spacer(Modifier.height(3.dp))
                        Text(it, color = Color(0xFF9B7726), fontSize = 7.sp, fontWeight = FontWeight.Medium)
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
private fun WierszCzynnika(czynnik: DemoCzynnikPogody, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(czynnik.nazwa, color = PogodaTekst, fontSize = 8.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(czynnik.szczegoly, color = PogodaSzary, fontSize = 7.sp)
        }
        PogodaPasekPostepu(
            wartosc = czynnik.wartoscPaska,
            kolor = czynnik.kolorPaska,
            modifier = Modifier.weight(1f).padding(start = 9.dp)
        )
    }
}

@Composable
private fun SekcjaPrognozyDlugoterminowej(onSzczegoly: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("PROGNOZA DŁUGOTERMINOWA", color = PogodaSzary, fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.45.sp)
                Text("Najbliższe dni", color = PogodaTekst, fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
            }
            Text(
                "Szczegóły  ›",
                color = PogodaZielonyCiemny,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onSzczegoly).padding(5.dp)
            )
        }
        KartaBiala {
            // Backend nie udostępnia jeszcze prognozy dziennej na 5 dni.
            // Te wiersze pozostają makietą do czasu dodania endpointu.
            PogodaDemoData.dni.forEachIndexed { index, dzien ->
                WierszPrognozyDnia(dzien)
                if (index != PogodaDemoData.dni.lastIndex) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEDF1EE)))
                }
            }
        }
    }
}

@Composable
private fun WierszPrognozyDnia(dzien: DemoPrognozaDnia) {
    Row(
        modifier = Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(dzien.dzien, color = PogodaTekst, fontSize = 9.sp, fontWeight = FontWeight.Medium)
            Text(dzien.opis, color = PogodaSzary, fontSize = 7.sp)
        }
        Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) {
            when (dzien.pogoda) {
                DemoTypPogody.SLONCE -> PogodaIkona("sun", Color(0xFFE4B84F), 16.dp)
                DemoTypPogody.CHMURY -> PogodaIkona("cloud", Color(0xFF9DB9AE), 18.dp)
                DemoTypPogody.DESZCZ -> PogodaIkona("cloudRain", Color(0xFF9DB9AE), 18.dp)
            }
        }
        Text(dzien.temperatura, color = PogodaTekst, fontSize = 10.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(31.dp))
        Text(dzien.minimum, color = PogodaSzary, fontSize = 7.sp, modifier = Modifier.width(22.dp))
        Text(
            dzien.ocena.toString(),
            color = if (dzien.ocena >= 80) PogodaZielonyCiemny else Color(0xFF9A762D),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                .background(if (dzien.ocena >= 80) Color(0xFFE7F5ED) else Color(0xFFFFF2D5))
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
                Text("DOPASUJ OCENĘ", color = PogodaSzary, fontSize = 8.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
                Text("Co planujesz?", color = PogodaTekst, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Text("Edytuj", color = PogodaZielonyCiemny, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onEdytuj).padding(5.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PrzyciskAktywnosci("Bieganie", "runner", wybranaAktywnosc == "bieganie", Modifier.weight(1.15f), zapisywanie) { onWybor("bieganie") }
            PrzyciskAktywnosci("Rower", "bike", wybranaAktywnosc == "rower", Modifier.weight(1f), zapisywanie) { onWybor("rower") }
            PrzyciskAktywnosci("Spacer", "walk", wybranaAktywnosc == "spacer", Modifier.weight(1f), zapisywanie) { onWybor("spacer") }
        }
        if (zapisywanie) {
            Text("Zapisywanie ustawień...", color = PogodaSzary, fontSize = 9.sp)
        } else if (blad != null) {
            Text(blad, color = Color(0xFFB54747), fontSize = 9.sp)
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
    Row(
        modifier = modifier
            .height(35.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (wybrany) Color(0xFFE9F7EF) else Color.White)
            .border(if (wybrany) 1.5.dp else 1.dp, if (wybrany) PogodaZielony else PogodaRamka, RoundedCornerShape(12.dp))
            .clickable(enabled = !zablokowany, onClick = onClick)
            .padding(horizontal = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PogodaIkona(ikona, if (wybrany) PogodaZielonyCiemny else PogodaSzary, 17.dp)
        Text(
            nazwa,
            color = if (wybrany) PogodaZielonyCiemny else PogodaSzary,
            fontSize = 8.sp,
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
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("PROGNOZA 24 GODZ.", color = PogodaSzary, fontSize = 8.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
                Text(
                    najlepszaGodzina?.let { "Najlepiej wyjść o $it" } ?: "Brak najlepszej godziny",
                    color = PogodaTekst,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (okno.isNotBlank()) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFE9F7EF)).padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text("Najlepsze okno", color = PogodaZielonyCiemny, fontSize = 7.sp, fontWeight = FontWeight.SemiBold)
                    Text(okno, color = PogodaZielonyCiemny, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Prognoza24hWykres(punkty = punkty, najlepszyIndeks = najlepszyIndeks)
    }
}

private fun utworzPodsumowanie(
    daneEkranu: PogodaDaneEkranu?,
    alergie: List<AlergiaWybor>
): PodsumowaniePogody {
    val ocena = daneEkranu?.ocena?.ocena ?: PogodaDemoData.OCENA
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

    val czynniki = if (pomiar == null) {
        PogodaDemoData.czynniki
    } else {
        listOf(
            DemoCzynnikPogody(
                nazwa = "Smog PM2.5 / PM10",
                szczegoly = "${pm25?.let(::liczba) ?: "—"} / ${pm10?.let(::liczba) ?: "—"} µg/m³",
                wartoscPaska = pasekStraty(strata["smog"] ?: 0, maxStrata),
                kolorPaska = Color(0xFF53A982),
                wyrozniony = najgorszy == "smog",
                opis = if (najgorszy == "smog") "Najbardziej obniża: smog" else null
            ),
            DemoCzynnikPogody(
                nazwa = "Pyłki",
                szczegoly = pylkiWybrane?.let { "${it.first}: ${liczba(it.second)} ziarna/m³" }
                    ?: if (alergie.none { it.wybrana }) "Brak wybranych alergenów" else "Brak danych",
                wartoscPaska = pasekStraty(strata["pylki"] ?: 0, maxStrata),
                kolorPaska = Color(0xFFE2AD45),
                wyrozniony = najgorszy == "pylki",
                opis = if (najgorszy == "pylki") "Najbardziej obniża: ${pylkiWybrane?.first ?: "pyłki".lowercase()}" else null
            ),
            DemoCzynnikPogody(
                nazwa = "Temperatura odczuwalna",
                szczegoly = temp?.let { "${liczba(it)}°C" } ?: "Brak danych",
                wartoscPaska = pasekStraty(strata["temperatura"] ?: 0, maxStrata),
                kolorPaska = Color(0xFF53A982),
                wyrozniony = najgorszy == "temperatura",
                opis = if (najgorszy == "temperatura") "Najbardziej obniża: temperatura" else null
            ),
            DemoCzynnikPogody(
                nazwa = "Wiatr",
                szczegoly = wiatr?.let { "${liczba(it)} km/h" } ?: "Brak danych",
                wartoscPaska = pasekStraty(strata["wiatr"] ?: 0, maxStrata),
                kolorPaska = Color(0xFF53A982),
                wyrozniony = najgorszy == "wiatr",
                opis = if (najgorszy == "wiatr") "Najbardziej obniża: wiatr" else null
            ),
            DemoCzynnikPogody(
                nazwa = "Deszcz",
                szczegoly = deszcz?.let { "${it}%" } ?: "Brak danych",
                wartoscPaska = pasekStraty(strata["deszcz"] ?: 0, maxStrata),
                kolorPaska = Color(0xFF65AFC2),
                wyrozniony = najgorszy == "deszcz",
                opis = if (najgorszy == "deszcz") "Najbardziej obniża: opady" else null
            )
        )
    }

    val powietrzeText = when {
        pm25 == null && pm10 == null -> if (pomiar == null) "Dobre" else "Brak danych"
        max(pm25 ?: 0.0, pm10 ?: 0.0) <= 25.0 -> "Dobre"
        max(pm25 ?: 0.0, pm10 ?: 0.0) <= 50.0 -> "Umiarkowane"
        else -> "Wysokie"
    }
    val pylkiText = when {
        pylkiValue == null -> if (alergie.none { it.wybrana }) "Niskie" else "Brak danych"
        pylkiValue < 60.0 -> "Niskie"
        pylkiValue < 100.0 -> "Umiarkowane"
        else -> "Wysokie"
    }

    // Kategorie i treści są warstwą prezentacji. Progi należy zatwierdzić
    // wspólnie z osobą odpowiedzialną za logikę rozmytą.
    val category = when {
        ocena >= 85 -> "BARDZO DOBRE"
        ocena >= 70 -> "DOBRE"
        ocena >= 50 -> "UMIARKOWANE"
        ocena >= 30 -> "SŁABE"
        else -> "BARDZO SŁABE"
    }
    val recommendation = when {
        ocena >= 85 -> "Idealna pora, żeby wyjść"
        ocena >= 70 -> "Dobra pora na aktywność"
        ocena >= 50 -> "Możesz wyjść, zachowaj ostrożność"
        ocena >= 30 -> "Rozważ krótszą aktywność"
        else -> "Lepiej ograniczyć aktywność na zewnątrz"
    }
    val description = when {
        ocena >= 85 -> "Powietrze i warunki sprzyjają aktywności."
        ocena >= 70 -> "Warunki są dość dobre dla wybranej aktywności."
        ocena >= 50 -> "Niektóre czynniki mogą obniżać komfort na zewnątrz."
        ocena >= 30 -> "Warunki mogą utrudniać aktywność na zewnątrz."
        else -> "Aktualne warunki są niekorzystne dla aktywności."
    }

    return PodsumowaniePogody(
        ocena = ocena,
        godzinaAktualizacji = daneEkranu?.ocena?.godzina?.let(::krotkaGodzina)
            ?: daneEkranu?.dane?.pobrano?.let(::krotkaGodzina)
            ?: PogodaDemoData.GODZINA_AKTUALIZACJI,
        kategoria = category,
        rekomendacja = recommendation,
        opis = description,
        powietrze = powietrzeText,
        pylki = pylkiText,
        deszcz = if (pomiar == null) "10%" else deszcz?.let { "$it%" } ?: "—",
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

private fun punktyPodgladu(): List<PunktPrognozy> {
    val start = LocalTime.of(16, 0)
    return PogodaDemoData.godzinyOceny.mapIndexed { index, ocena ->
        PunktPrognozy(start.plusHours(index.toLong()).format(DateTimeFormatter.ofPattern("HH:mm")), ocena.roundToInt())
    }
}


private fun tekstStatusu(dane: PogodaDaneEkranu?, ladowanie: Boolean): String {
    if (ladowanie) return "Pobieranie aktualnych danych..."
    val error = dane?.komunikatBledu.orEmpty().lowercase(Locale.ROOT)
    return when {
        error.contains("401") || error.contains("403") -> "Zaloguj się, aby zobaczyć ocenę dopasowaną do profilu"
        dane?.uzytoCache == true -> "Brak połączenia — ${PogodaRepository.wiekDanychTekst(dane.ostatniaAktualizacja)}"
        dane?.maDane == true -> "Dane nieaktualne — ${PogodaRepository.wiekDanychTekst(dane.ostatniaAktualizacja)}"
        else -> "Brak aktualnych danych pogodowych"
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
