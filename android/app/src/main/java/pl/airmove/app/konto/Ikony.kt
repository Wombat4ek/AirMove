package pl.airmove.app.konto

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

//sciezki svg z figmy
object Ikony {

    private fun kolo(cx: Float, cy: Float, r: Float): String {
        return "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"
    }

    private fun prostokat(x: Float, y: Float, w: Float, h: Float, r: Float): String {
        return "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}a$r $r 0 0 1 ${-r} ${r}" +
            "h${-(w - 2 * r)}a$r $r 0 0 1 ${-r} ${-r}v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}Z"
    }

    private fun zbuduj(nazwa: String, vararg sciezki: String): ImageVector {
        val budowniczy = ImageVector.Builder(
            name = nazwa,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (d in sciezki) {
            budowniczy.addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return budowniczy.build()
    }

    val chmura = zbuduj("cloud", "M7 18a5 5 0 0 1-.6-9.96A7 7 0 0 1 20 10a4 4 0 0 1 0 8H7Z")
    val ludzik = zbuduj("user", kolo(12f, 8f, 4f), "M4 21a8 8 0 0 1 16 0")
    val pinezka = zbuduj("pin", "M20 10c0 5-8 11-8 11S4 15 4 10a8 8 0 1 1 16 0Z", kolo(12f, 10f, 2.5f))
    val wiatr = zbuduj("wind", "M3 8h11a3 3 0 1 0-3-3M3 12h16M3 16h9a3 3 0 1 1-3 3")
    val kropla = zbuduj("drop", "M12 2S5 10 5 15a7 7 0 0 0 14 0c0-5-7-13-7-13Z")
    val lisc = zbuduj("leaf", "M20 4C10 4 5 8 5 14c0 3 2 5 5 5 6 0 10-5 10-15Z", "M4 21c2-5 6-9 12-12")
    val strzalka = zbuduj("chevron", "m9 18 6-6-6-6")
    val wstecz = zbuduj("back", "m12 5-7 7 7 7M5 12h14")
    val dzwonek = zbuduj("bell", "M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9", "M10 21h4")
    val tarcza = zbuduj("shield", "M12 22S20 18 20 10V5l-8-3-8 3v5c0 8 8 12 8 12Z")
    val serce = zbuduj("heart", "M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8Z")
    val klodka = zbuduj("lock", prostokat(4f, 10f, 16f, 11f, 2f), "M8 10V7a4 4 0 0 1 8 0v3")
    val mail = zbuduj("mail", prostokat(3f, 5f, 18f, 14f, 2f), "m3 7 9 6 9-6")
    val telefon = zbuduj("phone", prostokat(6f, 2f, 12f, 20f, 2f), "M10 18h4")
    val suwaki = zbuduj("sliders", "M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3", "M1 14h6M9 8h6M17 16h6")
    val zegar = zbuduj("clock", kolo(12f, 12f, 9f), "M12 7v5l3 2")
    val plus = zbuduj("plus", "M12 5v14M5 12h14")
    val bieganie = zbuduj("run", kolo(14f, 4f, 2f), "m8 21 3-7-3-3 5-4 3 4h4M13 14l4 3-2 4M4 13l4-2")
    val rower = zbuduj("bike", kolo(6f, 17f, 4f), kolo(18f, 17f, 4f), "m6 17 4-8h4l4 8M10 9l4 8H6M9 6h3")
    val spacer = zbuduj("walk", kolo(13f, 4f, 2f), "m10 21 2-7-3-3 3-4 3 3 3 1M12 14l4 3v4M9 11l-3 4")
    val kosz = zbuduj("trash", "M3 6h18M8 6V4h8v2M19 6l-1 15H6L5 6", "M10 11v5M14 11v5")
    val ptaszek = zbuduj("check", "m5 12 4 4L19 6")
    val oko = zbuduj("eye", "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z", kolo(12f, 12f, 3f))
    val okoZamkniete = zbuduj("eye-off", "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z", kolo(12f, 12f, 3f), "M4 4l16 16")
    val krzyzyk = zbuduj("x", "M6 6l12 12M18 6 6 18")

    fun aktywnosci(aktywnosc: String): ImageVector {
        if (aktywnosc == "rower") {
            return rower
        }
        if (aktywnosc == "spacer") {
            return spacer
        }
        return bieganie
    }
}

@Composable
fun Ikona(ikona: ImageVector, kolor: Color, rozmiar: Dp = 22.dp, modifier: Modifier = Modifier) {
    Icon(imageVector = ikona, contentDescription = null, tint = kolor, modifier = modifier.size(rozmiar))
}
