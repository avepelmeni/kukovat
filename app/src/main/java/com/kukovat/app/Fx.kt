package com.kukovat.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class P(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var life: Float, val maxLife: Float, val color: Color, val size: Float,
    val g: Float, val confetti: Boolean, var rot: Float, val vr: Float
)

/** Каждый раз, когда trigger растёт, запускаются фейерверки и конфетти. */
@Composable
fun FireworksOverlay(trigger: Int) {
    val ps = remember { mutableListOf<P>() }
    var frame by remember { mutableLongStateOf(0L) }
    var sz by remember { mutableStateOf(IntSize.Zero) }
    val dens = LocalDensity.current.density
    val palette = remember {
        listOf(
            Color(0xFFFF5252), Color(0xFFFFD740), Color(0xFF69F0AE),
            Color(0xFF40C4FF), Color(0xFFE040FB), Color.White
        )
    }

    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        val rnd = Random(System.nanoTime())
        repeat(150) {
            ps.add(
                P(
                    rnd.nextFloat() * sz.width, -rnd.nextFloat() * sz.height * 0.4f,
                    (rnd.nextFloat() - 0.5f) * 120f * dens, (200f + rnd.nextFloat() * 350f) * dens,
                    7f, 7f, palette[rnd.nextInt(palette.size)], (7f + rnd.nextFloat() * 7f) * dens,
                    60f * dens, true, rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 600f
                )
            )
        }
        var last = withFrameNanos { it }
        var t = 0f
        var next = 0f
        while ((t < 3.6f || ps.isNotEmpty()) && t < 12f) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
            t += dt
            if (t < 3.2f && t >= next && sz.width > 0) {
                val cx = sz.width * (0.15f + rnd.nextFloat() * 0.7f)
                val cy = sz.height * (0.12f + rnd.nextFloat() * 0.38f)
                val col = palette[rnd.nextInt(palette.size)]
                repeat(46) {
                    val ang = rnd.nextFloat() * 6.2832f
                    val sp = (150f + rnd.nextFloat() * 350f) * dens
                    ps.add(
                        P(
                            cx, cy, cos(ang) * sp, sin(ang) * sp, 1.3f, 1.3f, col,
                            (3f + rnd.nextFloat() * 2.5f) * dens, 260f * dens, false, 0f, 0f
                        )
                    )
                }
                next += 0.4f
            }
            val iter = ps.iterator()
            while (iter.hasNext()) {
                val p = iter.next()
                p.vy += p.g * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.rot += p.vr * dt
                p.life -= dt
                if (p.life <= 0f || p.y > sz.height + 60f) iter.remove()
            }
            frame = now
        }
        ps.clear()
        frame = 0L
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { sz = it }) {
        @Suppress("UNUSED_VARIABLE")
        val f = frame
        ps.forEach { p ->
            val a = (p.life / p.maxLife).coerceIn(0f, 1f)
            if (p.confetti) {
                rotate(p.rot, Offset(p.x, p.y)) {
                    drawRect(
                        p.color.copy(alpha = minOf(1f, a * 3f)),
                        Offset(p.x - p.size / 2f, p.y - p.size / 3f),
                        Size(p.size, p.size * 0.6f)
                    )
                }
            } else {
                drawCircle(p.color.copy(alpha = a), p.size, Offset(p.x, p.y))
            }
        }
    }
}
