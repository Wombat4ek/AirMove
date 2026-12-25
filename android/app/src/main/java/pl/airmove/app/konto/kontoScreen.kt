package pl.airmove.app.konto

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.airmove.app.data.api.ApiClient
import pl.airmove.app.data.auth.Logowanie
import pl.airmove.app.data.model.Konto
import pl.airmove.app.data.model.StatystykiDziennika
import pl.airmove.app.data.model.Ustawienia
import pl.airmove.app.ui.theme.Wyglad
import retrofit2.HttpException
import java.io.File

enum class PodstronaKonta { DOSTOSUJ, POWIADOMIENIA, WYGLAD, ULUBIONE, DZIENNIK, BEZPIECZENSTWO, ADMIN }

//onPodstrona(true) chowa dolny pasek
@Composable
fun KontoScreen(onPodstrona: (Boolean) -> Unit = {}) {
    var zalogowany by remember { mutableStateOf(Logowanie.czyZalogowany()) }
    var podstrona by rememberSaveable { mutableStateOf<PodstronaKonta?>(null) }

    LaunchedEffect(podstrona, zalogowany) {
        onPodstrona(zalogowany && podstrona != null)
    }
    DisposableEffect(Unit) {
        onDispose { onPodstrona(false) }
    }

    fun wyloguj() {
        Logowanie.wyloguj()
        podstrona = null
        zalogowany = false
    }

    if (!zalogowany) {
        LogowanieScreen(onZalogowano = { zalogowany = true })
        return
    }

    BackHandler(enabled = podstrona != null) { podstrona = null }

    AnimatedContent(
        targetState = podstrona,
        transitionSpec = {
            if (!Wyglad.animacje) {
                EnterTransition.None togetherWith ExitTransition.None
            } else if (targetState != null) {
                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut()
            } else {
                fadeIn() togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
            }
        },
        label = "podstrony konta"
    ) { strona ->
        val wroc = { podstrona = null }
        when (strona) {
            null -> EkranKonta(onOtworz = { podstrona = it }, onWyloguj = { wyloguj() })
            PodstronaKonta.DOSTOSUJ -> DostosujScreen(onWstecz = wroc)
            PodstronaKonta.POWIADOMIENIA -> PowiadomieniaUstawieniaScreen(onWstecz = wroc)
            PodstronaKonta.WYGLAD -> WygladScreen(onWstecz = wroc)
            PodstronaKonta.ULUBIONE -> UlubioneScreen(onWstecz = wroc)
            PodstronaKonta.DZIENNIK -> DziennikScreen(onWstecz = wroc)
            PodstronaKonta.BEZPIECZENSTWO -> BezpieczenstwoScreen(onWstecz = wroc, onKontoUsuniete = { wyloguj() })
            PodstronaKonta.ADMIN -> AdminScreen(onWstecz = wroc)
        }
    }
}

private class DaneKonta(
    val konto: Konto,
    val ustawienia: Ustawienia,
    val statystyki: StatystykiDziennika?,
    val ileMiejsc: Int?,
)

private suspend fun pobierzDaneKonta(): DaneKonta = coroutineScope {
    val konto = async { ApiClient.api.mojeKonto() }
    val ustawienia = async { ApiClient.api.ustawienia() }
    val statystyki = async { try { ApiClient.api.statystykiDziennika() } catch (e: Exception) { null } }
    val miejsca = async { try { ApiClient.api.miejsca().size } catch (e: Exception) { null } }
    DaneKonta(konto.await(), ustawienia.await(), statystyki.await(), miejsca.await())
}

@Composable
private fun EkranKonta(onOtworz: (PodstronaKonta) -> Unit, onWyloguj: () -> Unit) {
    val k = kk()
    var dane by remember { mutableStateOf<DaneKonta?>(null) }
    var blad by remember { mutableStateOf<String?>(null) }
    var odswiez by remember { mutableIntStateOf(0) }

    LaunchedEffect(odswiez) {
        blad = null
        try {
            dane = pobierzDaneKonta()
        } catch (e: Exception) {
            //401 = konto usuniete albo token niewazny
            if (e is HttpException && e.code() == 401) {
                onWyloguj()
                return@LaunchedEffect
            }
            blad = bladApi(e)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(k.tlo)
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .padding(bottom = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Napis("Konto", 23f, k.tekst, 800, odstepLiter = -0.03f)
            Awatar(dane?.konto)
        }

        if (blad != null) {
            KartaBledu(blad!!) { odswiez++ }
        }

        val d = dane
        if (d == null) {
            if (blad == null) {
                Ladowanie()
            }
        } else {
            KartaProfilu(d.konto, onEdytuj = { onOtworz(PodstronaKonta.BEZPIECZENSTWO) })
            Spacer(Modifier.height(10.dp))
            KartaStatystyk(d.statystyki)
            Spacer(Modifier.height(14.dp))
            KartaPersonalizacji(d.ustawienia, d.konto.alergie, onDostosuj = { onOtworz(PodstronaKonta.DOSTOSUJ) })
        }

        Spacer(Modifier.height(17.dp))
        Karta(odstep = PaddingValues(start = 13.dp, end = 13.dp, top = 12.dp, bottom = 3.dp)) {
            EtykietaGrupy("Aplikacja")
            WierszMenu(Ikony.suwaki, "Dostosuj ocenę", "Aktywność, alergie i wagi", { onOtworz(PodstronaKonta.DOSTOSUJ) })
            val wlaczone = d != null && (d.ustawienia.dobraPora || d.ustawienia.zleWarunki)
            WierszMenu(Ikony.dzwonek, "Powiadomienia", "Dobre pory i ostrzeżenia", { onOtworz(PodstronaKonta.POWIADOMIENIA) }) {
                if (d != null) {
                    Napis(if (wlaczone) "Włączone" else "Wyłączone", 8f, if (wlaczone) k.akcentTekst else k.szary, 800)
                }
            }
            WierszMenu(Ikony.chmura, "Wygląd aplikacji", "Motyw, kolory i jednostki", { onOtworz(PodstronaKonta.WYGLAD) })
            WierszMenu(Ikony.serce, "Ulubione miejsca", opisMiejsc(d?.ileMiejsc), { onOtworz(PodstronaKonta.ULUBIONE) }, linia = false)
        }

        Spacer(Modifier.height(17.dp))
        Karta(odstep = PaddingValues(start = 13.dp, end = 13.dp, top = 12.dp, bottom = 3.dp)) {
            EtykietaGrupy("Konto")
            val wyjscia = d?.statystyki?.wyjsciaWMiesiacu
            val opisDziennika = if (wyjscia == null) "Twoje wyjścia i oceny" else
                wyjscia.toString() + " " + odmiana(wyjscia, "wyjście", "wyjścia", "wyjść") + " w tym miesiącu"
            WierszMenu(Ikony.zegar, "Dziennik aktywności", opisDziennika, { onOtworz(PodstronaKonta.DZIENNIK) })
            WierszMenu(Ikony.klodka, "Dane i bezpieczeństwo", "E-mail, telefon i hasło", { onOtworz(PodstronaKonta.BEZPIECZENSTWO) })
            if (d?.konto?.rola == "admin") {
                WierszMenu(Ikony.tarcza, "Panel administratora", "Użytkownicy, logi i statystyki", { onOtworz(PodstronaKonta.ADMIN) })
            }
            WierszMenu(Ikony.ludzik, "Wyloguj", "Zakończ bieżącą sesję", onWyloguj, czerwony = true, linia = false) { }
        }
    }
}

private fun opisMiejsc(ile: Int?): String {
    if (ile == null) {
        return "Twoje zapisane lokalizacje"
    }
    if (ile == 0) {
        return "Brak zapisanych miejsc"
    }
    return ile.toString() + " " + odmiana(ile, "zapisana lokalizacja", "zapisane lokalizacje", "zapisanych lokalizacji")
}

fun inicjaly(imie: String): String {
    val czesci = imie.trim().split(" ").filter { it.isNotEmpty() }
    var wynik = ""
    for (c in czesci.take(2)) {
        wynik += c.first().uppercaseChar()
    }
    if (wynik.isEmpty()) {
        return "?"
    }
    return wynik
}

//zdjecie tylko na telefonie - backend go nie przechowuje
private fun plikAwatara(context: Context, idKonta: Int): File {
    return File(context.filesDir, "awatar_" + idKonta + ".jpg")
}

private fun wczytajAwatar(context: Context, idKonta: Int): Bitmap? {
    val plik = plikAwatara(context, idKonta)
    if (!plik.exists()) {
        return null
    }
    return BitmapFactory.decodeFile(plik.absolutePath)
}

private fun zapiszAwatar(context: Context, idKonta: Int, uri: Uri): Bitmap? {
    val wejscie = context.contentResolver.openInputStream(uri) ?: return null
    val oryginal = wejscie.use { BitmapFactory.decodeStream(it) } ?: return null
    val bok = minOf(oryginal.width, oryginal.height)
    val kwadrat = Bitmap.createBitmap(oryginal, (oryginal.width - bok) / 2, (oryginal.height - bok) / 2, bok, bok)
    val male = Bitmap.createScaledBitmap(kwadrat, 256, 256, true)
    plikAwatara(context, idKonta).outputStream().use { male.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    return male
}

@Composable
private fun Awatar(konto: Konto?) {
    val k = kk()
    val context = LocalContext.current
    val zakres = rememberCoroutineScope()
    var zdjecie by remember(konto?.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(konto?.id) {
        if (konto != null) {
            zdjecie = withContext(Dispatchers.IO) { wczytajAwatar(context, konto.id) }
        }
    }

    val wybierz = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && konto != null) {
            zakres.launch {
                zdjecie = withContext(Dispatchers.IO) {
                    try { zapiszAwatar(context, konto.id, uri) } catch (e: Exception) { null }
                }
            }
        }
    }

    Box(
        modifier = Modifier.clickable(enabled = konto != null) {
            wybierz.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(6.dp, RoundedCornerShape(15.dp), ambientColor = k.akcent, spotColor = k.akcent)
                .clip(RoundedCornerShape(15.dp))
                .background(k.akcent)
                .border(3.dp, if (k.ciemny) k.karta else Color.White, RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center
        ) {
            val z = zdjecie
            if (z != null) {
                Image(
                    bitmap = z.asImageBitmap(),
                    contentDescription = "Zdjęcie profilowe",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Napis(if (konto != null) inicjaly(konto.imie) else "", 12f, Color.White, 800)
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 5.dp, y = 5.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(k.tlo)
                .padding(2.dp)
                .clip(CircleShape)
                .background(k.karta),
            contentAlignment = Alignment.Center
        ) {
            Ikona(Ikony.plus, k.akcentTekst, 11.dp)
        }
    }
}

@Composable
private fun KartaProfilu(konto: Konto, onEdytuj: () -> Unit) {
    val k = kk()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(k.profilOd, k.profilDo)))
            .border(1.dp, if (k.ciemny) k.ramka else Color(0xFFD7E9DE), RoundedCornerShape(20.dp))
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Nadtytul("Twój profil")
            Napis(konto.imie, 16f, k.tekst, 800, modifier = Modifier.padding(vertical = 2.dp))
            Napis(konto.email, 8f, k.szary, 500)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onEdytuj)
                .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Napis("Edytuj profil", 7f, k.akcentTekst, 800)
            Ikona(Ikony.strzalka, k.akcentTekst, 16.dp)
        }
    }
}

@Composable
private fun KartaStatystyk(statystyki: StatystykiDziennika?) {
    val k = kk()
    val wyjscia = statystyki?.wyjsciaWMiesiacu
    val liczby = listOf(
        (wyjscia?.toString() ?: "–") to (odmiana(wyjscia ?: 0, "wyjście", "wyjścia", "wyjść") + " w tym miesiącu"),
        (statystyki?.sredniaOcena?.toString() ?: "–") to "Śr. ocena",
        (statystyki?.ulubionaPora ?: "–") to "Ulubiona pora",
    )
    Karta(odstep = PaddingValues(horizontal = 8.dp, vertical = 12.dp), zaokraglenie = 17.dp) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            liczby.forEachIndexed { i, (liczba, opis) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Napis(liczba, 13f, k.akcentTekst, 800)
                    Napis(opis, 6f, k.szary, 500, wysrodkuj = true, modifier = Modifier.padding(top = 2.dp))
                }
                if (i < liczby.size - 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(if (k.ciemny) Color(0xFF355043) else Color(0xFFD8E7DE))
                    )
                }
            }
        }
    }
}

@Composable
private fun KartaPersonalizacji(ustawienia: Ustawienia, alergie: List<String>, onDostosuj: () -> Unit) {
    val k = kk()
    //wagi w backendzie sa 0-2
    val wagi = listOf(
        "Smog" to ustawienia.smog,
        "Pyłki" to ustawienia.pylki,
        "Temperatura" to ustawienia.temperatura,
        "Wiatr" to ustawienia.wiatr,
        "Deszcz" to ustawienia.deszcz,
    )
    Karta(odstep = PaddingValues(14.dp), zaokraglenie = 19.dp) {
        Nadtytul("Personalizacja")
        Napis("Twoja ocena jest dopasowana do Ciebie", 13f, k.tekst, 800, modifier = Modifier.widthIn(max = 260.dp))
        Column(
            modifier = Modifier.padding(vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            for ((nazwa, waga) in wagi) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Napis(nazwa, 7f, k.szary, 700, modifier = Modifier.width(84.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(k.pasek)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((waga / 2.0).toFloat().coerceIn(0.03f, 1f))
                                .clip(RoundedCornerShape(6.dp))
                                .background(k.akcent.copy(alpha = 0.85f))
                        )
                    }
                }
            }
        }
        PrzyciskObrys("Dostosuj ocenę", ikonaPoPrawej = Ikony.strzalka, wysokosc = 38.dp, modifier = Modifier, onClick = onDostosuj)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val nazwaAktywnosci = AKTYWNOSCI.firstOrNull { it.first == ustawienia.aktywnosc }?.second ?: ustawienia.aktywnosc
            Plakietka(Ikony.aktywnosci(ustawienia.aktywnosc), nazwaAktywnosci)
            for (a in alergie) {
                Plakietka(Ikony.lisc, a)
            }
        }
    }
}

@Composable
private fun Plakietka(ikona: androidx.compose.ui.graphics.vector.ImageVector, tekst: String) {
    val k = kk()
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(k.akcentTlo)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Ikona(ikona, k.akcentTekst, 15.dp)
        Napis(tekst, 8f, k.akcentTekst, 700)
    }
}
