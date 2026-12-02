package com.pedro.habito.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.pedro.habito.data.CheckType
import com.pedro.habito.data.Checkin
import com.pedro.habito.data.Habit
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.HabitStats
import com.pedro.habito.domain.Levels
import com.pedro.habito.domain.StatsCalculator
import com.pedro.habito.domain.isScheduled
import java.io.File
import java.io.FileOutputStream

/** Gera imagens 1080x1350 (formato de post) para compartilhar a sequência e os gráficos. */
object ShareCards {
    private const val W = 1080
    private const val H = 1350
    private const val BG = 0xFF0E1116.toInt()
    private const val CARD = 0xFF1B222C.toInt()
    private const val TEXT = 0xFFF0F3F6.toInt()
    private const val MUTED = 0xFF8B96A5.toInt()
    private const val FLAME = 0xFFFF7A1A.toInt()
    private const val ICE = 0xFF58A6FF.toInt()

    private fun paint(color: Int, size: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size; textAlign = align
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun withAlpha(color: Int, a: Float) = (color and 0x00FFFFFF) or ((a * 255).toInt() shl 24)

    private fun base(accent: Int): Pair<Bitmap, Canvas> {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(BG)
        val glow = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, H * 0.6f, withAlpha(accent, 0.35f), BG, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, W.toFloat(), H * 0.6f, glow)
        return bmp to c
    }

    private fun footer(c: Canvas) {
        c.drawText("🔥 Hábito · constância > intensidade", W / 2f, H - 50f, paint(MUTED, 32f, align = Paint.Align.CENTER))
    }

    private fun statBox(c: Canvas, x: Float, y: Float, w: Float, value: String, label: String, color: Int) {
        c.drawRoundRect(RectF(x, y, x + w, y + 170f), 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = CARD })
        c.drawText(value, x + w / 2, y + 90f, paint(color, 60f, true, Paint.Align.CENTER))
        c.drawText(label, x + w / 2, y + 140f, paint(MUTED, 30f, align = Paint.Align.CENTER))
    }

    private fun heatmap(c: Canvas, top: Float, weeks: Int, colorAt: (Long) -> Int?) {
        val today = Days.today()
        val start = today - Days.dow(today) - (weeks - 1) * 7
        val margin = 80f
        val gap = 8f
        val cell = (W - 2 * margin - gap * (weeks - 1)) / weeks
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (w in 0 until weeks) for (d in 0 until 7) {
            val day = start + w * 7 + d
            if (day > today) continue
            p.color = colorAt(day) ?: CARD
            val x = margin + w * (cell + gap)
            val y = top + d * (cell + gap)
            c.drawRoundRect(RectF(x, y, x + cell, y + cell), cell * 0.22f, cell * 0.22f, p)
        }
    }

    private fun wrap(text: String, p: Paint, max: Float): List<String> {
        val lines = mutableListOf<String>()
        var cur = ""
        text.split(" ").forEach { word ->
            val t = if (cur.isEmpty()) word else "$cur $word"
            if (p.measureText(t) > max && cur.isNotEmpty()) { lines += cur; cur = word } else cur = t
        }
        if (cur.isNotEmpty()) lines += cur
        return lines
    }

    fun habitCard(h: Habit, s: HabitStats, checkins: Map<Long, Checkin>): Bitmap {
        val color = h.color.toInt()
        val (bmp, c) = base(color)
        c.drawText(h.emoji, W / 2f, 230f, paint(TEXT, 150f, align = Paint.Align.CENTER))
        c.drawText(h.name, W / 2f, 340f, paint(TEXT, 64f, true, Paint.Align.CENTER))
        var y = 400f
        if (h.identity.isNotBlank()) {
            wrap("Eu sou uma pessoa que ${h.identity}", paint(MUTED, 36f), W - 160f).take(2).forEach {
                c.drawText(it, W / 2f, y, paint(MUTED, 36f, align = Paint.Align.CENTER)); y += 46f
            }
        }
        c.drawText("🔥 ${s.currentStreak}", W / 2f, 600f, paint(FLAME, 170f, true, Paint.Align.CENTER))
        c.drawText(if (s.currentStreak == 1) "dia seguido" else "dias seguidos", W / 2f, 665f, paint(TEXT, 44f, align = Paint.Align.CENTER))

        val bw = (W - 160f - 2 * 24f) / 3
        statBox(c, 80f, 720f, bw, "${s.bestStreak}", "recorde", TEXT)
        statBox(c, 80f + bw + 24f, 720f, bw, "${s.totalDone}", "repetições", TEXT)
        statBox(c, 80f + 2 * (bw + 24f), 720f, bw, "${(s.rate30 * 100).toInt()}%", "últimos 30 dias", color)

        heatmap(c, 940f, 20) { day ->
            val ck = checkins[day]
            when (ck?.type) {
                CheckType.FULL -> if ((ck?.count ?: 1) >= h.targetPerDay) color else withAlpha(color, 0.25f)
                CheckType.MINI -> withAlpha(color, 0.55f)
                CheckType.FREEZE -> withAlpha(ICE, 0.7f)
                else -> null
            }
        }
        // barra rumo ao automático
        val barTop = 1180f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = CARD }
        c.drawRoundRect(RectF(80f, barTop, W - 80f, barTop + 22f), 11f, 11f, p)
        p.color = color
        c.drawRoundRect(RectF(80f, barTop, 80f + (W - 160f) * s.automaticity.toFloat(), barTop + 22f), 11f, 11f, p)
        c.drawText("🧠 ${s.automaticityDays}/66 dias rumo ao automático", 80f, barTop + 70f, paint(MUTED, 32f))
        footer(c)
        return bmp
    }

    fun overallCard(xp: Int, habits: List<Pair<Habit, HabitStats>>, checkins: List<Checkin>): Bitmap {
        val (bmp, c) = base(FLAME)
        val level = Levels.levelOf(xp)
        c.drawText("Nível $level", W / 2f, 190f, paint(FLAME, 110f, true, Paint.Align.CENTER))
        c.drawText(Levels.title(level), W / 2f, 260f, paint(TEXT, 48f, align = Paint.Align.CENTER))
        val targets = habits.associate { it.first.id to it.first.targetPerDay }
        val real = checkins.filter { it.type != CheckType.FREEZE && StatsCalculator.isComplete(it, targets[it.habitId] ?: 1) }
        val best = habits.maxOfOrNull { it.second.bestStreak } ?: 0
        val current = habits.maxOfOrNull { it.second.currentStreak } ?: 0
        val bw = (W - 160f - 2 * 24f) / 3
        statBox(c, 80f, 320f, bw, "🔥$current", "sequência", FLAME)
        statBox(c, 80f + bw + 24f, 320f, bw, "$best", "recorde", TEXT)
        statBox(c, 80f + 2 * (bw + 24f), 320f, bw, "${real.size}", "check-ins", TEXT)

        var y = 600f
        habits.sortedByDescending { it.second.currentStreak }.take(5).forEach { (h, s) ->
            c.drawText("${h.emoji}  ${h.name}", 90f, y, paint(TEXT, 42f))
            c.drawText("🔥 ${s.currentStreak}", W - 90f, y, paint(h.color.toInt(), 42f, true, Paint.Align.RIGHT))
            y += 70f
        }

        val byDay = real.groupBy { it.day }
        heatmap(c, 970f, 20) { day ->
            val sched = habits.count { (h, _) -> h.isScheduled(day) && h.createdDay <= day }
            val done = byDay[day]?.size ?: 0
            if (done == 0 || sched == 0) null else withAlpha(FLAME, (0.3f + 0.7f * (done.toFloat() / sched).coerceAtMost(1f)))
        }
        footer(c)
        return bmp
    }

    fun share(context: Context, bmp: Bitmap, caption: String) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "habito-${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Compartilhar").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
