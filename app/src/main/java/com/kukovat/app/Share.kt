package com.kukovat.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

fun shareCounter(ctx: Context, headline: String, number: String, caption: String, dateLine: String) {
    val size = 1080
    val sf = size.toFloat()
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(
        0f, 0f, sf, sf,
        intArrayOf(0xFF06142B.toInt(), 0xFF0B2A4A.toInt(), 0xFF1B6CA8.toInt()), null, Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, sf, sf, p)
    p.shader = null
    val card = RectF(70f, 130f, 1010f, 950f)
    p.color = 0x22FFFFFF
    c.drawRoundRect(card, 64f, 64f, p)
    p.style = Paint.Style.STROKE
    p.strokeWidth = 3f
    p.color = 0x66FFFFFF
    c.drawRoundRect(card, 64f, 64f, p)

    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
    tp.color = Color.WHITE
    tp.textAlign = Paint.Align.CENTER
    tp.textSize = 64f
    c.drawText(headline, 540f, 270f, tp)
    tp.textSize = 280f
    tp.isFakeBoldText = true
    c.drawText(number, 540f, 540f, tp)

    val lp = TextPaint(Paint.ANTI_ALIAS_FLAG)
    lp.color = 0xFFB7E3FF.toInt()
    lp.textSize = 46f
    val layout = StaticLayout.Builder.obtain(caption, 0, caption.length, lp, 800)
        .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
    c.save()
    c.translate(140f, 600f)
    layout.draw(c)
    c.restore()

    tp.isFakeBoldText = false
    tp.textSize = 38f
    tp.color = 0xCCFFFFFF.toInt()
    c.drawText("Домой: $dateLine", 540f, 890f, tp)

    val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
    val f = File(dir, "counter.png")
    FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "$headline: $number. Держусь!")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(i, "Поделиться"))
}
