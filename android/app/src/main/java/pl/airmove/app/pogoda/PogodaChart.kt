package pl.airmove.app.pogoda

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.airmove.app.konto.px

internal data class PunktPrognozy(
    val godzina: String,
    val ocena: Int
)

@Composable
internal fun Prognoza24hWykres(
    punkty: List<PunktPrognozy>,
    najlepszyIndeks: Int?,
    onSelect: ((PunktPrognozy) -> Unit)? = null
) {
    val values = remember(punkty) { punkty.map { it.ocena.coerceIn(0, 100).toFloat() } }
    var selectedIndex by remember(punkty, najlepszyIndeks) {
        mutableIntStateOf(najlepszyIndeks?.coerceIn(0, (punkty.lastIndex).coerceAtLeast(0)) ?: 0)
    }

    KartaBiala {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (punkty.size < 2) {
                Box(Modifier.fillMaxWidth().height(116.dp), contentAlignment = Alignment.Center) {
                    Text("Brak danych prognozy", color = PogodaSzary, fontSize = px(10f))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.width(20.dp).height(112.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("100", color = PogodaSzary, fontSize = px(7f))
                        Text("50", color = PogodaSzary, fontSize = px(7f))
                        Text("0", color = PogodaSzary, fontSize = px(7f))
                    }

                    BoxWithConstraints(
                        modifier = Modifier.weight(1f).height(112.dp)
                    ) {
                        val chartWidth = maxWidth
                        val chartHeight = 112.dp
                        val best = najlepszyIndeks?.takeIf { it in values.indices }
                        val activeIndex = selectedIndex.coerceIn(0, values.lastIndex)
                        val activeFraction = activeIndex.toFloat() / values.lastIndex
                        val activeX = chartWidth * activeFraction
                        val activeY = 6.dp + chartHeight * 0.88f * (1f - values[activeIndex] / 100f)
                        val calloutWidth = 58.dp
                        val calloutHeight = 39.dp
                        val calloutX = (activeX - calloutWidth / 2)
                            .coerceIn(0.dp, (chartWidth - calloutWidth).coerceAtLeast(0.dp))
                        val calloutY = (activeY + 9.dp)
                            .coerceIn(2.dp, chartHeight - calloutHeight)

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(punkty) {
                                    detectTapGestures { tap ->
                                        val fraction = (tap.x / size.width).coerceIn(0f, 1f)
                                        val index = (fraction * values.lastIndex).toInt().coerceIn(values.indices)
                                        selectedIndex = index
                                        onSelect?.invoke(punkty[index])
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val topInset = 6.dp.toPx()
                            val bottomInset = 6.dp.toPx()
                            val plotHeight = h - topInset - bottomInset

                            listOf(0f, 0.5f, 1f).forEach { fraction ->
                                val y = topInset + plotHeight * fraction
                                drawLine(
                                    color = Color(0xFFE9EEEB),
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 0.75.dp.toPx()
                                )
                            }

                            if (best != null && values.size > 1) {
                                val leftIndex = (best - 1).coerceAtLeast(0)
                                val rightIndex = (best + 1).coerceAtMost(values.lastIndex)
                                val left = w * leftIndex / values.lastIndex
                                val right = w * rightIndex / values.lastIndex
                                drawRoundRect(
                                    color = Color(0x1F269362),
                                    topLeft = Offset(left, topInset),
                                    size = Size((right - left).coerceAtLeast(0f), plotHeight),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
                                )
                                val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                                drawLine(Color(0xFF9ECDB6), Offset(left, topInset), Offset(left, h - bottomInset), 1.dp.toPx(), pathEffect = dash)
                                drawLine(Color(0xFF9ECDB6), Offset(right, topInset), Offset(right, h - bottomInset), 1.dp.toPx(), pathEffect = dash)
                            }

                            val points = values.mapIndexed { index, value ->
                                Offset(
                                    x = w * index / values.lastIndex,
                                    y = topInset + plotHeight * (1f - value / 100f)
                                )
                            }

                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (index in 0 until points.lastIndex) {
                                    val previous = points[(index - 1).coerceAtLeast(0)]
                                    val current = points[index]
                                    val next = points[index + 1]
                                    val afterNext = points[(index + 2).coerceAtMost(points.lastIndex)]
                                    val minY = minOf(current.y, next.y)
                                    val maxY = maxOf(current.y, next.y)
                                    val control1 = Offset(
                                        current.x + (next.x - previous.x) / 6f,
                                        (current.y + (next.y - previous.y) / 6f).coerceIn(minY, maxY)
                                    )
                                    val control2 = Offset(
                                        next.x - (afterNext.x - current.x) / 6f,
                                        (next.y - (afterNext.y - current.y) / 6f).coerceIn(minY, maxY)
                                    )
                                    cubicTo(control1.x, control1.y, control2.x, control2.y, next.x, next.y)
                                }
                            }

                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(w, h - bottomInset)
                                lineTo(0f, h - bottomInset)
                                close()
                            }
                            drawPath(
                                areaPath,
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x553A9B75), Color(0x083A9B75)),
                                    startY = topInset,
                                    endY = h - bottomInset
                                )
                            )
                            drawPath(
                                linePath,
                                Color(0xFF32966D),
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )

                            best?.let { index ->
                                val point = points[index]
                                drawCircle(Color.White, radius = 4.5.dp.toPx(), center = point)
                                drawCircle(Color(0xFF32966D), radius = 4.5.dp.toPx(), center = point, style = Stroke(width = 1.8.dp.toPx()))
                            }

                            val selected = points[activeIndex]
                            if (activeIndex != best) {
                                drawLine(
                                    color = Color(0x7794BFA9),
                                    start = Offset(selected.x, topInset),
                                    end = Offset(selected.x, h - bottomInset),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                                )
                            }
                            drawCircle(Color.White, radius = 4.dp.toPx(), center = selected)
                            drawCircle(Color(0xFF32966D), radius = 4.dp.toPx(), center = selected, style = Stroke(width = 1.8.dp.toPx()))
                        }

                        Column(
                            modifier = Modifier.offset(x = calloutX, y = calloutY).width(calloutWidth),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                if (activeIndex == best) "Najlepszy wynik" else "Wybrana godzina",
                                color = PogodaZielonyCiemny,
                                fontSize = px(6f),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            Column(
                                modifier = Modifier.background(Color(0xFF32966D), RoundedCornerShape(7.dp)).padding(horizontal = 7.dp, vertical = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(punkty[activeIndex].ocena.toString(), color = Color.White, fontSize = px(10f), fontWeight = FontWeight.Bold)
                                Text(punkty[activeIndex].godzina, color = Color.White, fontSize = px(6f))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labelIndexes = remember(punkty.size) {
                        (0..6).map { index -> (index * (punkty.lastIndex) / 6) }.distinct()
                    }
                    labelIndexes.forEach { index ->
                        Text(
                            text = punkty[index].godzina.take(2),
                            color = PogodaSzary,
                            fontSize = px(7f)
                        )
                    }
                }
            }
        }
    }
}
