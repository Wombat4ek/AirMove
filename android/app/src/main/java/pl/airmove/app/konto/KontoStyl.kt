package pl.airmove.app.konto

import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import pl.airmove.app.R
import retrofit2.HttpException
import java.io.IOException


@OptIn(ExperimentalTextApi::class)
private fun manrope(grubosc: Int): Font {
    return Font(
        R.font.manrope,
        weight = FontWeight(grubosc),
        variationSettings = FontVariation.Settings(FontVariation.weight(grubosc))
    )
}

val Manrope = FontFamily(manrope(400), manrope(500), manrope(600), manrope(700), manrope(800))

//rozmiary px z figmy powiekszone, zeby male napisy byly czytelne na telefonie
fun px(rozmiar: Float): TextUnit {
    if (rozmiar <= 10f) {
        return (rozmiar + 4f).sp
    }
    return (rozmiar * 0.75f + 6.5f).sp
}

class KontoKolory(
    val ciemny: Boolean,
    val akcent: Color,
    val tlo: Color,
    val karta: Color,
    val ramka: Color,
    val linia: Color,
    val tekst: Color,
    val szary: Color,
    val akcentTekst: Color,
    val akcentTlo: Color,
    val pasek: Color,
    val segment: Color,
    val pole: Color,
    val czerwony: Color,
    val czerwonyTlo: Color,
    val pomaranczowy: Color,
    val pomaranczowyTlo: Color,
    val profilOd: Color,
    val profilDo: Color,
)

@Composable
fun kk(): KontoKolory {
    val schemat = MaterialTheme.colorScheme
    val ciemny = schemat.background.luminance() < 0.5f
    val akcent = schemat.primary
    if (ciemny) {
        return KontoKolory(
            ciemny = true,
            akcent = akcent,
            tlo = schemat.background,
            karta = schemat.surface,
            ramka = schemat.outline,
            linia = Color(0xFF2D4037),
            tekst = schemat.onSurface,
            szary = schemat.onSurfaceVariant,
            akcentTekst = lerp(akcent, Color.White, 0.4f),
            akcentTlo = akcent.copy(alpha = 0.22f).compositeOver(schemat.surface),
            pasek = Color(0xFF34473F),
            segment = Color(0xFF20342B),
            pole = Color(0xFF15261F),
            czerwony = Color(0xFFE07A70),
            czerwonyTlo = Color(0xFF3B2724),
            pomaranczowy = Color(0xFFDCA13F),
            pomaranczowyTlo = Color(0xFF3A3220),
            profilOd = Color(0xFF1C3A2D),
            profilDo = Color(0xFF1B2E27),
        )
    }
    return KontoKolory(
        ciemny = false,
        akcent = akcent,
        tlo = schemat.background,
        karta = schemat.surface,
        ramka = schemat.outline,
        linia = Color(0xFFEDF1EE),
        tekst = schemat.onSurface,
        szary = schemat.onSurfaceVariant,
        akcentTekst = lerp(akcent, Color.Black, 0.1f),
        akcentTlo = akcent.copy(alpha = 0.09f).compositeOver(Color.White),
        pasek = Color(0xFFE8EFEB),
        segment = Color(0xFFE9EFEB),
        pole = Color(0xFFF8FAF8),
        czerwony = Color(0xFFC75950),
        czerwonyTlo = Color(0xFFFCECEA),
        pomaranczowy = Color(0xFFDCA13F),
        pomaranczowyTlo = Color(0xFFFFF4D8),
        profilOd = Color(0xFFE3F4E9),
        profilDo = Color(0xFFF7FBF8),
    )
}

@Composable
fun kolorOcenyKonto(ocena: Int?): Color {
    val k = kk()
    if (ocena == null) {
        return k.szary
    }
    if (ocena >= 80) {
        return k.akcent
    }
    if (ocena >= 60) {
        return k.pomaranczowy
    }
    return Color(0xFFD65D50)
}

@Composable
fun Napis(
    tekst: String,
    rozmiar: Float,
    kolor: Color = kk().tekst,
    grubosc: Int = 500,
    modifier: Modifier = Modifier,
    odstepLiter: Float = 0f,
    jednaLinia: Boolean = false,
    wysrodkuj: Boolean = false,
) {
    Text(
        text = tekst,
        modifier = modifier,
        style = TextStyle(
            fontFamily = Manrope,
            fontSize = px(rozmiar),
            fontWeight = FontWeight(grubosc),
            color = kolor,
            letterSpacing = odstepLiter.em,
            lineHeight = px(rozmiar) * 1.3f,
            textAlign = if (wysrodkuj) TextAlign.Center else TextAlign.Unspecified,
        ),
        maxLines = if (jednaLinia) 1 else Int.MAX_VALUE,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun Nadtytul(tekst: String) {
    Napis(tekst.uppercase(), 10f, kk().szary, 700, odstepLiter = 0.04f)
}

@Composable
fun EtykietaGrupy(tekst: String, modifier: Modifier = Modifier) {
    Napis(tekst.uppercase(), 8f, kk().szary, 800, odstepLiter = 0.08f, modifier = modifier.padding(bottom = 7.dp))
}

@Composable
fun Karta(
    modifier: Modifier = Modifier,
    odstep: PaddingValues = PaddingValues(13.dp),
    zaokraglenie: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val k = kk()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(zaokraglenie))
            .background(k.karta)
            .border(1.dp, k.ramka, RoundedCornerShape(zaokraglenie))
            .padding(odstep),
        content = content
    )
}

@Composable
fun IkonaMenu(ikona: ImageVector, czerwona: Boolean = false) {
    val k = kk()
    Box(
        modifier = Modifier
            .size(35.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (czerwona) k.czerwonyTlo else k.akcentTlo),
        contentAlignment = Alignment.Center
    ) {
        Ikona(ikona, if (czerwona) k.czerwony else k.akcentTekst, 20.dp)
    }
}

@Composable
fun WierszMenu(
    ikona: ImageVector,
    tytul: String,
    podpis: String?,
    onClick: (() -> Unit)?,
    czerwony: Boolean = false,
    linia: Boolean = true,
    prawo: (@Composable () -> Unit)? = null,
) {
    val k = kk()
    var modyfikator = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
    if (onClick != null) {
        modyfikator = modyfikator.clickable(onClick = onClick)
    }
    Column {
        Row(
            modifier = modyfikator.padding(horizontal = 3.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IkonaMenu(ikona, czerwony)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Napis(tytul, 10f, if (czerwony) k.czerwony else k.tekst, 700)
                if (podpis != null) {
                    Napis(podpis, 8f, k.szary, 500)
                }
            }
            if (prawo != null) {
                prawo()
            } else if (onClick != null) {
                Ikona(Ikony.strzalka, k.szary.copy(alpha = 0.8f), 17.dp)
            }
        }
        if (linia) {
            HorizontalDivider(color = k.linia, thickness = 1.dp)
        }
    }
}

@Composable
fun Przelacznik(wlaczony: Boolean, onZmiana: (Boolean) -> Unit) {
    val k = kk()
    val przesuniecie by animateDpAsState(if (wlaczony) 17.dp else 0.dp, label = "przelacznik")
    Box(
        modifier = Modifier
            .size(width = 39.dp, height = 22.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (wlaczony) k.akcent else if (k.ciemny) Color(0xFF3B5047) else Color(0xFFD6DFDA))
            .clickable { onZmiana(!wlaczony) }
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = przesuniecie)
                .size(18.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun WierszPrzelacznika(
    ikona: ImageVector,
    tytul: String,
    podpis: String,
    wlaczony: Boolean,
    onZmiana: (Boolean) -> Unit,
    linia: Boolean = true
) {
    WierszMenu(ikona, tytul, podpis, onClick = null, linia = linia) {
        Przelacznik(wlaczony, onZmiana)
    }
}

@Composable
fun PrzyciskZapisz(
    tekst: String = "Zapisz",
    ladowanie: Boolean = false,
    aktywny: Boolean = true,
    ikona: ImageVector? = Ikony.ptaszek,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val k = kk()
    val kolor = if (aktywny) k.akcent else k.akcent.copy(alpha = 0.45f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(49.dp)
            .shadow(if (aktywny) 8.dp else 0.dp, RoundedCornerShape(14.dp), ambientColor = k.akcent, spotColor = k.akcent)
            .clip(RoundedCornerShape(14.dp))
            .background(kolor)
            .clickable(enabled = aktywny && !ladowanie, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ladowanie) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            if (ikona != null) {
                Ikona(ikona, Color.White, 18.dp)
                Spacer(Modifier.width(7.dp))
            }
            Napis(tekst, 11f, Color.White, 800)
        }
    }
}

@Composable
fun PrzyciskObrys(
    tekst: String,
    ikona: ImageVector? = null,
    ikonaPoPrawej: ImageVector? = null,
    przerywany: Boolean = false,
    wysokosc: Dp = 44.dp,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit
) {
    val k = kk()
    Row(
        modifier = modifier
            .height(wysokosc)
            .clip(RoundedCornerShape(13.dp))
            .background(k.akcentTlo)
            .border(
                BorderStroke(1.dp, if (przerywany) k.akcent.copy(alpha = 0.6f) else k.akcent.copy(alpha = 0.8f)),
                RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ikona != null) {
            Ikona(ikona, k.akcentTekst, 18.dp)
            Spacer(Modifier.width(6.dp))
        }
        Napis(tekst, 9f, k.akcentTekst, 800)
        if (ikonaPoPrawej != null) {
            Spacer(Modifier.width(4.dp))
            Ikona(ikonaPoPrawej, k.akcentTekst, 15.dp)
        }
    }
}

@Composable
fun ChipWyboru(tekst: String, zaznaczony: Boolean, onClick: () -> Unit) {
    val k = kk()
    Row(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (zaznaczony) k.akcentTlo else k.karta)
            .border(1.dp, if (zaznaczony) k.akcent.copy(alpha = 0.7f) else k.ramka, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Napis(tekst, 8f, if (zaznaczony) k.akcentTekst else k.szary, 700)
        if (zaznaczony) {
            Ikona(Ikony.ptaszek, k.akcentTekst, 12.dp)
        }
    }
}

val AKTYWNOSCI = listOf("bieganie" to "Bieganie", "rower" to "Rower", "spacer" to "Spacer")

@Composable
fun WyborAktywnosci(wybrana: String, onWybor: (String) -> Unit) {
    val k = kk()
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        for ((klucz, nazwa) in AKTYWNOSCI) {
            val aktywna = wybrana == klucz
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(78.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (aktywna) k.akcentTlo else k.karta)
                    .border(if (aktywna) 2.dp else 1.dp, if (aktywna) k.akcent else k.ramka, RoundedCornerShape(14.dp))
                    .clickable { onWybor(klucz) }
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Ikona(Ikony.aktywnosci(klucz), if (aktywna) k.akcentTekst else k.szary, 25.dp)
                    Napis(nazwa, 8f, if (aktywna) k.akcentTekst else k.szary, 700)
                }
                if (aktywna) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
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
    }
}

@Composable
fun Segmenty(
    opcje: List<String>,
    wybrana: Int,
    onWybor: (Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    wysokosc: Dp = 42.dp,
    rozmiarTekstu: Float = 8f,
) {
    val k = kk()
    Row(
        modifier = modifier
            .height(wysokosc)
            .clip(RoundedCornerShape(12.dp))
            .background(k.segment)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        opcje.forEachIndexed { i, opcja ->
            val aktywna = i == wybrana
            var m = Modifier
                .weight(1f)
                .fillMaxHeight()
            if (aktywna) {
                m = m.shadow(2.dp, RoundedCornerShape(9.dp))
            }
            Box(
                modifier = m
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (aktywna) k.karta else Color.Transparent)
                    .clickable { onWybor(i) },
                contentAlignment = Alignment.Center
            ) {
                Napis(opcja, rozmiarTekstu, if (aktywna) k.akcentTekst else k.szary, 800)
            }
        }
    }
}

@Composable
fun PoleTekstowe(
    wartosc: String,
    onZmiana: (String) -> Unit,
    podpowiedz: String,
    ikona: ImageVector? = null,
    haslo: Boolean = false,
    klawiatura: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
    prawo: (@Composable () -> Unit)? = null,
) {
    val k = kk()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(k.karta)
            .border(1.dp, k.ramka, RoundedCornerShape(13.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (ikona != null) {
            Ikona(ikona, k.akcent, 18.dp)
        }
        Box(modifier = Modifier.weight(1f)) {
            if (wartosc.isEmpty()) {
                Napis(podpowiedz, 9f, k.szary.copy(alpha = 0.85f), 500, jednaLinia = true)
            }
            BasicTextField(
                value = wartosc,
                onValueChange = onZmiana,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Manrope, fontSize = px(9f), fontWeight = FontWeight.SemiBold, color = k.tekst),
                cursorBrush = SolidColor(k.akcent),
                visualTransformation = if (haslo) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (haslo) KeyboardType.Password else klawiatura),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (prawo != null) {
            prawo()
        }
    }
}

@Composable
fun KolkoOceny(ocena: Int?, rozmiar: Dp = 34.dp) {
    Box(
        modifier = Modifier
            .size(rozmiar)
            .clip(CircleShape)
            .background(kolorOcenyKonto(ocena)),
        contentAlignment = Alignment.Center
    ) {
        Napis(ocena?.toString() ?: "–", 9f, Color.White, 800)
    }
}

@Composable
fun NaglowekPodstrony(nadtytul: String, tytul: String, onWstecz: () -> Unit) {
    val k = kk()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(k.karta)
                .border(1.dp, k.ramka, RoundedCornerShape(13.dp))
                .clickable(onClick = onWstecz),
            contentAlignment = Alignment.Center
        ) {
            Ikona(Ikony.wstecz, k.tekst, 20.dp)
        }
        Column {
            Nadtytul(nadtytul)
            Napis(tytul, 23f, k.tekst, 800, odstepLiter = -0.03f)
        }
    }
}

@Composable
fun SzkieletPodstrony(
    nadtytul: String,
    tytul: String,
    onWstecz: () -> Unit,
    przyciskZapisz: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val k = kk()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(k.tlo)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 16.dp)
        ) {
            NaglowekPodstrony(nadtytul, tytul, onWstecz)
            content()
        }
        if (przyciskZapisz != null) {
            Box(modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 14.dp, top = 4.dp)) {
                przyciskZapisz()
            }
        }
    }
}

@Composable
fun Ladowanie(modifier: Modifier = Modifier.fillMaxWidth().padding(40.dp)) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = kk().akcent, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
    }
}

@Composable
fun KartaBledu(tekst: String, onPonow: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFFFFF6D8))
            .border(1.dp, Color(0xFFEBCD72), RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0xFFE3AD2C)),
            contentAlignment = Alignment.Center
        ) {
            Napis("!", 8f, Color.White, 800)
        }
        Napis(tekst, 8f, Color(0xFF765C16), 600, modifier = Modifier.weight(1f))
        if (onPonow != null) {
            Napis("Ponów", 8f, Color(0xFF8A6713), 800, modifier = Modifier.clickable(onClick = onPonow).padding(4.dp))
        }
    }
}

//backend zwraca komunikat w polu "detail"
fun bladApi(blad: Exception): String {
    if (blad is HttpException) {
        if (blad.code() == 401) {
            return "Sesja wygasła – zaloguj się ponownie"
        }
        if (blad.code() == 403) {
            return "Brak uprawnień"
        }
        try {
            val tresc = blad.response()?.errorBody()?.string()
            if (tresc != null) {
                val json = org.json.JSONObject(tresc)
                val detail = json.opt("detail")
                if (detail is String) {
                    return detail
                }
                if (detail is org.json.JSONArray && detail.length() > 0) {
                    return "Nieprawidłowe dane: " + detail.getJSONObject(0).optString("msg")
                }
            }
        } catch (e: Exception) {
        }
        return "Błąd serwera (" + blad.code() + ")"
    }
    if (blad is IOException) {
        return "Brak połączenia z serwerem"
    }
    return "Coś poszło nie tak, spróbuj ponownie"
}

@Composable
fun rememberKomunikat(): (String) -> Unit {
    val context = LocalContext.current
    return { tekst -> Toast.makeText(context, tekst, Toast.LENGTH_SHORT).show() }
}

fun odmiana(liczba: Int, jeden: String, kilka: String, wiele: String): String {
    if (liczba == 1) {
        return jeden
    }
    val reszta10 = liczba % 10
    val reszta100 = liczba % 100
    if (reszta10 in 2..4 && reszta100 !in 12..14) {
        return kilka
    }
    return wiele
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun Suwak(
    wartosc: Float,
    onZmiana: (Float) -> Unit,
    zakres: ClosedFloatingPointRange<Float>,
    kroki: Int = 0,
    modifier: Modifier = Modifier,
) {
    val k = kk()
    androidx.compose.material3.Slider(
        value = wartosc,
        onValueChange = onZmiana,
        valueRange = zakres,
        steps = kroki,
        modifier = modifier.height(36.dp),
        thumb = {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(k.akcent)
                    .border(3.dp, Color.White, CircleShape)
            )
        },
        track = { stan ->
            val ulamek = ((stan.value - stan.valueRange.start) / (stan.valueRange.endInclusive - stan.valueRange.start)).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(k.pasek)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(ulamek)
                        .background(k.akcent)
                )
            }
        }
    )
}
