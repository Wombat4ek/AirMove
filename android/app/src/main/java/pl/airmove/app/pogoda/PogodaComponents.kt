package pl.airmove.app.pogoda

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.airmove.app.konto.px

internal val PogodaTlo: Color
    @Composable get() = MaterialTheme.colorScheme.background
internal val PogodaKarta: Color
    @Composable get() = MaterialTheme.colorScheme.surface
internal val PogodaZielony: Color
    @Composable get() = MaterialTheme.colorScheme.primary
internal val PogodaZielonyCiemny: Color
    @Composable get() = MaterialTheme.colorScheme.secondary
internal val PogodaTekst: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface
internal val PogodaSzary: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val PogodaRamka: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant
internal val PogodaPasek: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

@Composable
internal fun PogodaIkona(
    rodzaj: String,
    kolor: Color,
    rozmiar: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(rozmiar)) {
        val s = size.minDimension
        val stroke = Stroke(width = s * 0.075f, cap = StrokeCap.Round)
        val cx = size.width / 2f
        val cy = size.height / 2f

        when (rodzaj) {
            "cloud" -> {
                val path = Path().apply {
                    moveTo(s * 0.18f, s * 0.69f)
                    cubicTo(s * 0.08f, s * 0.67f, s * 0.08f, s * 0.49f, s * 0.20f, s * 0.45f)
                    cubicTo(s * 0.23f, s * 0.27f, s * 0.48f, s * 0.22f, s * 0.56f, s * 0.39f)
                    cubicTo(s * 0.72f, s * 0.34f, s * 0.88f, s * 0.47f, s * 0.84f, s * 0.61f)
                    cubicTo(s * 0.83f, s * 0.70f, s * 0.74f, s * 0.72f, s * 0.66f, s * 0.72f)
                    lineTo(s * 0.18f, s * 0.69f)
                }
                drawPath(path, kolor, style = stroke)
            }
            "leaf" -> {
                val path = Path().apply {
                    moveTo(s * 0.18f, s * 0.78f)
                    cubicTo(s * 0.22f, s * 0.27f, s * 0.55f, s * 0.10f, s * 0.86f, s * 0.17f)
                    cubicTo(s * 0.83f, s * 0.53f, s * 0.58f, s * 0.84f, s * 0.18f, s * 0.78f)
                    moveTo(s * 0.25f, s * 0.72f)
                    cubicTo(s * 0.42f, s * 0.57f, s * 0.59f, s * 0.40f, s * 0.78f, s * 0.23f)
                }
                drawPath(path, kolor, style = stroke)
            }
            "drop" -> {
                val path = Path().apply {
                    moveTo(cx, s * 0.10f)
                    cubicTo(s * 0.40f, s * 0.38f, s * 0.20f, s * 0.58f, s * 0.22f, s * 0.68f)
                    cubicTo(s * 0.22f, s * 0.88f, s * 0.78f, s * 0.88f, s * 0.78f, s * 0.68f)
                    cubicTo(s * 0.80f, s * 0.58f, s * 0.60f, s * 0.38f, cx, s * 0.10f)
                }
                drawPath(path, kolor, style = stroke)
            }
            "pin" -> {
                val path = Path().apply {
                    moveTo(cx, s * 0.91f)
                    cubicTo(s * 0.36f, s * 0.68f, s * 0.18f, s * 0.49f, s * 0.18f, s * 0.35f)
                    cubicTo(s * 0.18f, s * 0.12f, s * 0.82f, s * 0.12f, s * 0.82f, s * 0.35f)
                    cubicTo(s * 0.82f, s * 0.49f, s * 0.64f, s * 0.68f, cx, s * 0.91f)
                }
                drawPath(path, kolor, style = stroke)
                drawCircle(kolor, radius = s * 0.10f, center = Offset(cx, s * 0.36f), style = stroke)
            }
            "bell" -> {
                val path = Path().apply {
                    moveTo(s * 0.23f, s * 0.69f)
                    cubicTo(s * 0.31f, s * 0.60f, s * 0.28f, s * 0.48f, s * 0.32f, s * 0.36f)
                    cubicTo(s * 0.40f, s * 0.15f, s * 0.65f, s * 0.15f, s * 0.72f, s * 0.36f)
                    cubicTo(s * 0.76f, s * 0.48f, s * 0.72f, s * 0.60f, s * 0.80f, s * 0.69f)
                    lineTo(s * 0.23f, s * 0.69f)
                }
                drawPath(path, kolor, style = stroke)
                drawLine(kolor, Offset(s * 0.18f, s * 0.72f), Offset(s * 0.84f, s * 0.72f), strokeWidth = s * 0.07f, cap = StrokeCap.Round)
                drawArc(kolor, 20f, 140f, false, Offset(s * 0.42f, s * 0.72f), Size(s * 0.16f, s * 0.12f), style = stroke)
            }
            "sun" -> {
                drawCircle(kolor, s * 0.23f, Offset(cx, cy), style = stroke)
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val inner = s * 0.34f
                    val outer = s * 0.45f
                    drawLine(
                        kolor,
                        Offset(cx + kotlin.math.cos(angle).toFloat() * inner, cy + kotlin.math.sin(angle).toFloat() * inner),
                        Offset(cx + kotlin.math.cos(angle).toFloat() * outer, cy + kotlin.math.sin(angle).toFloat() * outer),
                        strokeWidth = s * 0.07f,
                        cap = StrokeCap.Round
                    )
                }
            }
            "cloudRain" -> {
                val path = Path().apply {
                    moveTo(s * 0.18f, s * 0.57f)
                    cubicTo(s * 0.08f, s * 0.55f, s * 0.10f, s * 0.39f, s * 0.22f, s * 0.35f)
                    cubicTo(s * 0.26f, s * 0.19f, s * 0.49f, s * 0.16f, s * 0.58f, s * 0.31f)
                    cubicTo(s * 0.73f, s * 0.27f, s * 0.87f, s * 0.39f, s * 0.84f, s * 0.51f)
                    cubicTo(s * 0.82f, s * 0.59f, s * 0.74f, s * 0.60f, s * 0.65f, s * 0.60f)
                    lineTo(s * 0.18f, s * 0.57f)
                }
                drawPath(path, kolor, style = stroke)
                drawLine(kolor, Offset(s * 0.37f, s * 0.67f), Offset(s * 0.31f, s * 0.82f), s * 0.07f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.64f, s * 0.67f), Offset(s * 0.58f, s * 0.82f), s * 0.07f, cap = StrokeCap.Round)
            }
            "fog" -> {
                drawLine(kolor, Offset(s * 0.17f, s * 0.42f), Offset(s * 0.83f, s * 0.42f), s * 0.07f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.10f, s * 0.58f), Offset(s * 0.74f, s * 0.58f), s * 0.07f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.24f, s * 0.74f), Offset(s * 0.88f, s * 0.74f), s * 0.07f, cap = StrokeCap.Round)
            }
            "snow" -> {
                val arms = listOf(0.0, 60.0, 120.0)
                arms.forEach { degrees ->
                    val angle = Math.toRadians(degrees)
                    val dx = kotlin.math.cos(angle).toFloat() * s * 0.30f
                    val dy = kotlin.math.sin(angle).toFloat() * s * 0.30f
                    drawLine(kolor, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), s * 0.065f, cap = StrokeCap.Round)
                }
                drawCircle(kolor, s * 0.035f, Offset(cx, cy))
            }
            "storm" -> {
                val cloud = Path().apply {
                    moveTo(s * 0.15f, s * 0.52f)
                    cubicTo(s * 0.08f, s * 0.49f, s * 0.10f, s * 0.33f, s * 0.25f, s * 0.31f)
                    cubicTo(s * 0.30f, s * 0.13f, s * 0.58f, s * 0.14f, s * 0.64f, s * 0.32f)
                    cubicTo(s * 0.82f, s * 0.27f, s * 0.91f, s * 0.44f, s * 0.82f, s * 0.54f)
                    lineTo(s * 0.15f, s * 0.52f)
                }
                drawPath(cloud, kolor, style = stroke)
                val bolt = Path().apply {
                    moveTo(s * 0.55f, s * 0.55f)
                    lineTo(s * 0.40f, s * 0.77f)
                    lineTo(s * 0.53f, s * 0.77f)
                    lineTo(s * 0.44f, s * 0.94f)
                }
                drawPath(bolt, kolor, style = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            "runner" -> {
                drawCircle(kolor, s * 0.10f, Offset(s * 0.62f, s * 0.16f), style = stroke)
                drawLine(kolor, Offset(s * 0.54f, s * 0.30f), Offset(s * 0.42f, s * 0.53f), s * 0.09f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.48f, s * 0.36f), Offset(s * 0.76f, s * 0.42f), s * 0.08f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.48f, s * 0.37f), Offset(s * 0.25f, s * 0.31f), s * 0.08f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.42f, s * 0.53f), Offset(s * 0.68f, s * 0.72f), s * 0.09f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.42f, s * 0.53f), Offset(s * 0.19f, s * 0.78f), s * 0.09f, cap = StrokeCap.Round)
            }
            "bike" -> {
                // Symetryczny, wycentrowany rower: dwa koła i czytelna rama.
                val rearWheel = Offset(s * 0.24f, s * 0.69f)
                val frontWheel = Offset(s * 0.76f, s * 0.69f)
                val wheelRadius = s * 0.155f
                val bikeStroke = s * 0.062f

                drawCircle(kolor, wheelRadius, rearWheel, style = Stroke(width = bikeStroke))
                drawCircle(kolor, wheelRadius, frontWheel, style = Stroke(width = bikeStroke))

                val rearAxle = rearWheel
                val frontAxle = frontWheel
                val crank = Offset(s * 0.50f, s * 0.69f)
                val seatJoint = Offset(s * 0.40f, s * 0.35f)
                val headJoint = Offset(s * 0.64f, s * 0.35f)

                val frame = Path().apply {
                    moveTo(rearAxle.x, rearAxle.y)
                    lineTo(seatJoint.x, seatJoint.y)
                    lineTo(headJoint.x, headJoint.y)
                    lineTo(crank.x, crank.y)
                    lineTo(rearAxle.x, rearAxle.y)
                    moveTo(seatJoint.x, seatJoint.y)
                    lineTo(crank.x, crank.y)
                    moveTo(headJoint.x, headJoint.y)
                    lineTo(frontAxle.x, frontAxle.y)
                }
                drawPath(frame, kolor, style = Stroke(width = bikeStroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))

                // Sztyca i siodełko.
                drawLine(kolor, Offset(s * 0.40f, s * 0.35f), Offset(s * 0.34f, s * 0.27f), bikeStroke, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.29f, s * 0.27f), Offset(s * 0.40f, s * 0.27f), bikeStroke, cap = StrokeCap.Round)

                // Mostek i kierownica z przodu.
                drawLine(kolor, headJoint, Offset(s * 0.70f, s * 0.25f), bikeStroke, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.65f, s * 0.25f), Offset(s * 0.82f, s * 0.25f), bikeStroke, cap = StrokeCap.Round)

                // Korba i pedał.
                drawLine(kolor, crank, Offset(s * 0.56f, s * 0.78f), bikeStroke, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.52f, s * 0.78f), Offset(s * 0.60f, s * 0.78f), bikeStroke, cap = StrokeCap.Round)
            }
            "walk" -> {
                drawCircle(kolor, s * 0.09f, Offset(s * 0.56f, s * 0.16f), style = stroke)
                drawLine(kolor, Offset(s * 0.52f, s * 0.29f), Offset(s * 0.46f, s * 0.56f), s * 0.08f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.49f, s * 0.37f), Offset(s * 0.27f, s * 0.46f), s * 0.07f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.49f, s * 0.37f), Offset(s * 0.71f, s * 0.46f), s * 0.07f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.46f, s * 0.56f), Offset(s * 0.29f, s * 0.83f), s * 0.08f, cap = StrokeCap.Round)
                drawLine(kolor, Offset(s * 0.46f, s * 0.56f), Offset(s * 0.67f, s * 0.80f), s * 0.08f, cap = StrokeCap.Round)
            }
            "warning" -> {
                drawCircle(kolor, s * 0.43f, Offset(cx, cy), style = stroke)
                drawLine(kolor, Offset(cx, s * 0.25f), Offset(cx, s * 0.53f), s * 0.08f, cap = StrokeCap.Round)
                drawCircle(kolor, s * 0.045f, Offset(cx, s * 0.69f))
            }
        }
    }
}

@Composable
internal fun PogodaPasekPostepu(
    wartosc: Float,
    kolor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(4.dp)
            .clip(CircleShape)
            .background(PogodaPasek)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(wartosc.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(kolor)
        )
    }
}

@Composable
internal fun NaglowekSekcji(
    etykieta: String,
    tytul: String,
    akcja: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = etykieta.uppercase(),
                color = PogodaSzary,
                fontSize = px(9f),
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.45.sp
            )
            Text(
                text = tytul,
                color = PogodaTekst,
                fontSize = px(16f),
                lineHeight = px(19f),
                fontWeight = FontWeight.Medium
            )
        }
        if (akcja != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = akcja,
                    color = PogodaZielonyCiemny,
                    fontSize = px(10f),
                    fontWeight = FontWeight.SemiBold
                )
                Text("  ›", color = PogodaZielony, fontSize = px(18f))
            }
        }
    }
}

@Composable
internal fun KartaBiala(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PogodaKarta)
            .border(1.dp, PogodaRamka, RoundedCornerShape(18.dp))
    ) {
        content()
    }
}
