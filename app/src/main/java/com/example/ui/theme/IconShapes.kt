package com.example.ui.theme

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val SQUIRCLE_HANDLE_RATIO = 0.842f // Matches superellipse n ≈ 3.4 (distinct from circle 0.552 and rounded 0.24)

private fun buildCachedPathOutline(
    cache: MutableMap<Long, Outline.Generic>,
    size: Size,
    buildPath: Path.(w: Float, h: Float) -> Unit
): Outline {
    val w = size.width
    val h = size.height
    val key = (w.toBits().toLong() shl 32) or (h.toBits().toLong() and 0xFFFFFFFFL)
    synchronized(cache) {
        cache[key]?.let { return it }
    }
    val path = Path().apply { buildPath(w, h) }
    val outline = Outline.Generic(path)
    synchronized(cache) {
        if (cache.size >= 16) {
            val firstKey = cache.keys.firstOrNull()
            if (firstKey != null) cache.remove(firstKey)
        }
        cache[key] = outline
    }
    return outline
}

enum class IconShapeType(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Círculo"),
    TEARDROP("Lágrima"),
    ROUNDED("Suave"),
    HEXAGON("Hexágono"),
    PEBBLE("Guijarro");

    companion object {
        fun fromName(name: String?): IconShapeType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SQUIRCLE
    }
}

fun IconShapeType.toComposeShape(): Shape = when (this) {
    IconShapeType.CIRCLE -> CircleCustomShape
    IconShapeType.SQUIRCLE -> SquircleShape
    IconShapeType.TEARDROP -> TeardropShape
    IconShapeType.ROUNDED -> RoundedCornerIconShape
    IconShapeType.HEXAGON -> HexagonIconShape
    IconShapeType.PEBBLE -> PebbleIconShape
}

private val CircleCustomShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = size.minDimension / 2f
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)))
    }
}

private val RoundedCornerIconShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = size.minDimension * 0.24f
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)))
    }
}

private val squircleCache = LinkedHashMap<Long, Outline.Generic>(16)

private val SquircleShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return buildCachedPathOutline(squircleCache, size) { w, h ->
            val rx = w * 0.5f
            val ry = h * 0.5f
            val kx = rx * SQUIRCLE_HANDLE_RATIO
            val ky = ry * SQUIRCLE_HANDLE_RATIO
            moveTo(rx, 0f)
            cubicTo(rx + kx, 0f, w, ry - ky, w, ry)
            cubicTo(w, ry + ky, rx + kx, h, rx, h)
            cubicTo(rx - kx, h, 0f, ry + ky, 0f, ry)
            cubicTo(0f, ry - ky, rx - kx, 0f, rx, 0f)
            close()
        }
    }
}

private val TeardropShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val big = w * 0.5f
        val sharp = w * 0.14f
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = w,
                bottom = h,
                topLeftCornerRadius = CornerRadius(big, big),
                topRightCornerRadius = CornerRadius(big, big),
                bottomRightCornerRadius = CornerRadius(sharp, sharp),
                bottomLeftCornerRadius = CornerRadius(big, big)
            )
        )
    }
}

private val hexagonCache = LinkedHashMap<Long, Outline.Generic>(16)

private val HexagonIconShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return buildCachedPathOutline(hexagonCache, size) { w, h ->
            val cx = w * 0.5f
            val cy = h * 0.5f
            val radius = minOf(w, h) * 0.49f
            for (i in 0 until 6) {
                val angle = (PI / 3.0 * i) - PI / 2.0
                val x = cx + (radius * cos(angle)).toFloat()
                val y = cy + (radius * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }
}

private val PebbleIconShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = w,
                bottom = h,
                topLeftCornerRadius = CornerRadius(w * 0.42f, h * 0.42f),
                topRightCornerRadius = CornerRadius(w * 0.30f, h * 0.30f),
                bottomRightCornerRadius = CornerRadius(w * 0.46f, h * 0.46f),
                bottomLeftCornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
            )
        )
    }
}
