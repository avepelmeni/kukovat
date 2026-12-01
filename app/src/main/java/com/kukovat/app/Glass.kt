package com.kukovat.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** «Жидкое стекло»: полупрозрачная заливка + светящаяся рамка. */
fun Modifier.glass(shape: Shape = RoundedCornerShape(28.dp), alpha: Float = 0.12f): Modifier =
    this
        .clip(shape)
        .background(
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = alpha + 0.08f), Color.White.copy(alpha = alpha * 0.5f))
            )
        )
        .border(
            1.dp,
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.25f))
            ),
            shape
        )

@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "bg")
    val a by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse),
        label = "a"
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF06142B), Color(0xFF0B2A4A), Color(0xFF123B5E))))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun blob(color: Color, cx: Float, cy: Float, r: Float) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(color, Color.Transparent), center = Offset(cx, cy), radius = r),
                    radius = r,
                    center = Offset(cx, cy)
                )
            }
            blob(Color(0x8837D5FF), w * (0.15f + 0.6f * a), h * 0.18f, w * 0.75f)
            blob(Color(0x77A06BFF), w * (0.9f - 0.6f * a), h * 0.55f, w * 0.8f)
            blob(Color(0x6600E5B0), w * (0.2f + 0.4f * a), h * (0.9f - 0.15f * a), w * 0.7f)
        }
        content()
    }
}

@Composable
fun GlassButton(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "press"
    )
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .graphicsLayer { scaleX = s; scaleY = s }
            .clip(shape)
            .background(tint.copy(alpha = 0.22f))
            .glass(shape, 0.1f)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, fontSize = 15.sp)
    }
}

@Composable
fun GlassDropdown(
    label: String,
    value: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .glass(RoundedCornerShape(16.dp), 0.1f)
                .clickable { open = true }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(value, color = Color.White, fontSize = 16.sp)
            Text("▾", color = Color.White.copy(alpha = 0.7f))
        }
    }
    if (open) {
        GlassPicker(label, options, options.indexOf(value).coerceAtLeast(0), { open = false }) { i ->
            onSelect(i)
            open = false
        }
    }
}

@Composable
fun GlassPicker(
    title: String,
    options: List<String>,
    selected: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val shape = RoundedCornerShape(28.dp)
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(160)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.88f)
        ) {
            val state = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(0, selected - 2))
            Column(
                Modifier
                    .padding(horizontal = 40.dp)
                    .widthIn(max = 340.dp)
                    .heightIn(max = 440.dp)
                    .clip(shape)
                    .background(Color(0xF2102A4A))
                    .glass(shape, 0.12f)
                    .padding(vertical = 14.dp)
            ) {
                Text(
                    title,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 22.dp, bottom = 8.dp)
                )
                LazyColumn(state = state) {
                    itemsIndexed(options) { i, o ->
                        val sel = i == selected
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(
                                    if (sel) Brush.horizontalGradient(listOf(Color(0x5538BDF8), Color(0x1A38BDF8)))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable { onPick(i) }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                o,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassConfirm(
    title: String,
    text: String,
    confirm: String,
    dismiss: String,
    tint: Color = Color(0xFF34D399),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val shape = RoundedCornerShape(28.dp)
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(160)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.88f)
        ) {
            Column(
                Modifier
                    .padding(horizontal = 32.dp)
                    .widthIn(max = 360.dp)
                    .clip(shape)
                    .background(Color(0xF2102A4A))
                    .glass(shape, 0.12f)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                    Text(text, color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(dismiss, Modifier.weight(1f)) { onDismiss() }
                    GlassButton(confirm, Modifier.weight(1f), tint) { onConfirm() }
                }
            }
        }
    }
}
