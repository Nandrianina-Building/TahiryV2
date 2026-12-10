package mg.tahiry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Poppins = FontFamily(Font(R.font.poppins_regular), Font(R.font.poppins_semibold, FontWeight.SemiBold), Font(R.font.poppins_bold, FontWeight.Bold))
private fun TextStyle.p() = copy(fontFamily = Poppins)
val AppType = Typography().run {
    Typography(displayLarge.p(), displayMedium.p(), displaySmall.p(), headlineLarge.p(), headlineMedium.p(), headlineSmall.p(),
        titleLarge.p(), titleMedium.p(), titleSmall.p(), bodyLarge.p(), bodyMedium.p(), bodySmall.p(),
        labelLarge.p(), labelMedium.p(), labelSmall.p())
}

private val Shade = Color(0xFF14082A)

/* Coordonnées relatives : x et y entre 0 et 1. */
private fun DrawScope.shape(color: Color, vararg pts: Float) = drawPath(Path().apply {
    moveTo(pts[0] * size.width, pts[1] * size.height)
    for (k in 2 until pts.size step 2) lineTo(pts[k] * size.width, pts[k + 1] * size.height)
    close()
}, color)

private fun DrawScope.baobab(x: Float, top: Float, w: Float) {
    shape(Shade, x - w, .86f, x - w * .55f, top, x + w * .55f, top, x + w, .86f)
    listOf(-3f to -.10f, -1.5f to -.17f, 0f to -.19f, 1.5f to -.16f, 3f to -.09f).forEach { (dx, dy) ->
        val end = Offset((x + dx * w) * size.width, (top + dy) * size.height)
        drawLine(Shade, Offset(x * size.width, (top + .02f) * size.height), end, w * size.width * .35f, StrokeCap.Round)
        drawCircle(Shade, size.height * .035f, end)
    }
}

/* Allée des baobabs au coucher du soleil, avec un zébu. */
@Composable
fun Scene() = Canvas(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(20.dp))) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3B1670), Color(0xFFC2557A), Color(0xFFF2B866))))
    drawCircle(Color(0xFFFFE3A3), size.height * .17f, Offset(size.width * .52f, size.height * .60f))
    shape(Color(0xFF5A2A63), 0f, .74f, .22f, .62f, .45f, .76f, .70f, .60f, 1f, .72f, 1f, 1f, 0f, 1f)
    shape(Shade, 0f, .86f, .5f, .82f, 1f, .87f, 1f, 1f, 0f, 1f)
    baobab(.13f, .30f, .028f)
    baobab(.30f, .46f, .017f)
    baobab(.82f, .24f, .034f)
    val w = size.width
    val h = size.height
    drawRoundRect(Shade, Offset(w * .54f, h * .70f), Size(w * .11f, h * .10f), CornerRadius(h * .05f))
    drawCircle(Shade, h * .045f, Offset(w * .55f, h * .70f))
    drawCircle(Shade, h * .042f, Offset(w * .655f, h * .72f))
    listOf(.555f, .580f, .615f, .638f).forEach { drawRect(Shade, Offset(w * it, h * .76f), Size(w * .008f, h * .10f)) }
    shape(Shade, .655f, .70f, .645f, .61f, .668f, .69f, .69f, .62f, .675f, .72f)
}

/* Frise géométrique inspirée du lamba. */
@Composable
fun LambaBand() = Canvas(Modifier.fillMaxWidth().height(14.dp)) {
    val s = size.height
    val colors = listOf(Color(0xFFC62828), Gold, Color(0xFF2E7D32))
    for (k in 0..(size.width / s).toInt()) {
        val x = k * s
        drawPath(Path().apply {
            moveTo(x + s / 2, 0f); lineTo(x + s, s / 2); lineTo(x + s / 2, s); lineTo(x, s / 2); close()
        }, colors[k % 3])
    }
}
