package com.tolonio.monitordados

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator

private fun Context.dp(v: Float) = v * resources.displayMetrics.density
private fun Context.sp(v: Float) = v * resources.displayMetrics.scaledDensity

/** Anel de progresso do plano, animado. */
class RingView(ctx: Context, attrs: AttributeSet?) : View(ctx, attrs) {
    private val stroke = ctx.dp(16f)
    private val rect = RectF()
    private var shown = 0f
    private var target = 0f
    private var animator: ValueAnimator? = null

    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = ctx.getColor(R.color.track)
    }
    private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        strokeCap = Paint.Cap.ROUND
    }

    /** [p] de 0 a 1 (pode passar de 1 quando estoura o plano). */
    fun setProgress(p: Float) {
        target = p
        animator?.cancel()
        animator = ValueAnimator.ofFloat(shown, p).apply {
            duration = 900
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                shown = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val size = minOf(w, h).toFloat()
        val l = (w - size) / 2 + stroke / 2
        val t = (h - size) / 2 + stroke / 2
        rect.set(l, t, l + size - stroke, t + size - stroke)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawArc(rect, 0f, 360f, false, track)
        if (shown <= 0f) return
        val colors = when {
            target >= 1f -> intArrayOf(context.getColor(R.color.danger), Color.parseColor("#FFFF8A65"))
            target >= 0.8f -> intArrayOf(context.getColor(R.color.warn), context.getColor(R.color.danger))
            else -> intArrayOf(context.getColor(R.color.accent2), context.getColor(R.color.accent))
        }
        val sweep = 360f * shown.coerceAtMost(1f)
        val g = SweepGradient(rect.centerX(), rect.centerY(), colors, floatArrayOf(0f, maxOf(sweep / 360f, 0.01f)))
        g.setLocalMatrix(Matrix().apply { setRotate(-90f, rect.centerX(), rect.centerY()) })
        arc.shader = g
        canvas.drawArc(rect, -90f, sweep, false, arc)
    }
}

/** Gráfico de barras dos últimos dias; a última barra (hoje) fica destacada. */
class BarsView(ctx: Context, attrs: AttributeSet?) : View(ctx, attrs) {
    private var values: List<Long> = emptyList()
    private var labels: List<String> = emptyList()
    private var anim = 0f

    private val bar = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ctx.getColor(R.color.text_dim)
        textSize = ctx.sp(12f)
        textAlign = Paint.Align.CENTER
    }
    private val value = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ctx.getColor(R.color.text)
        textSize = ctx.sp(11f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val r = RectF()

    fun setData(v: List<Long>, l: List<String>) {
        values = v
        labels = l
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 700
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                anim = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (values.isEmpty()) return
        val n = values.size
        val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
        val labelH = context.dp(22f)
        val valueH = context.dp(18f)
        val chartH = height - labelH - valueH
        val slot = width.toFloat() / n
        val bw = slot * 0.46f
        val radius = context.dp(7f)
        for (i in 0 until n) {
            val cx = slot * i + slot / 2
            val h = (values[i] / max * chartH * anim).coerceAtLeast(context.dp(4f))
            val top = valueH + chartH - h
            r.set(cx - bw / 2, top, cx + bw / 2, valueH + chartH)
            val today = i == n - 1
            bar.color = if (today) context.getColor(R.color.accent) else context.getColor(R.color.track)
            canvas.drawRoundRect(r, radius, radius, bar)
            if (values[i] > 0) canvas.drawText(DataUsage.compact(values[i]), cx, top - context.dp(5f), value)
            label.color = if (today) context.getColor(R.color.text) else context.getColor(R.color.text_dim)
            canvas.drawText(labels.getOrElse(i) { "" }, cx, height - context.dp(4f), label)
        }
    }
}
