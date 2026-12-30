package br.com.mo2log.mobile.ui

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.PorterDuff
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

/** Exclamacao que avisa que a animacao nao mostra exatamente o exercicio. */
class Mo2ApproximateBadgeView(context: Context) : FrameLayout(context) {
    init {
        background = Mo2Drawables.rounded(context, Mo2Colors.WarningSoft, Mo2Radius.Pill)
        addView(
            Mo2ActionIconView(context, Mo2ActionIcon.Warning, Mo2Colors.OnWarningSoft),
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT).apply {
                val inset = (3 * resources.displayMetrics.density).roundToInt()
                setMargins(inset, inset, inset, inset)
            },
        )
    }
}

/** Miniatura da animacao incluida no app; sem animacao local, mostra o icone de halter. */
@SuppressLint("ViewConstructor")
class Mo2ExerciseThumbnailView(
    context: Context,
    fallbackColor: Int,
    private val fallbackSurface: Int,
    private val animate: Boolean,
) : FrameLayout(context) {
    private val density = resources.displayMetrics.density
    private val image = ImageView(context)
    private val fallback = Mo2ActionIconView(context, Mo2ActionIcon.Dumbbell, fallbackColor)
    private val approximateBadge = Mo2ApproximateBadgeView(context)
    private var boundLink: String? = null

    init {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        clipToOutline = true
        image.scaleType = ImageView.ScaleType.FIT_CENTER
        image.setColorFilter(Mo2Colors.MediaTint, PorterDuff.Mode.MULTIPLY)
        addView(image, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(fallback, LayoutParams(px(22), px(22), Gravity.CENTER))
        addView(approximateBadge, LayoutParams(px(22), px(22), Gravity.BOTTOM or Gravity.END).apply {
            setMargins(0, 0, px(4), px(4))
        })
        showFallback()
    }

    fun bind(links: List<String>, approximate: Boolean) {
        approximateBadge.visibility = if (approximate) VISIBLE else GONE
        val link = links.firstOrNull { it.startsWith(BundledPrefix) }
        if (link != null && link == boundLink) return
        boundLink = link
        showFallback()
        if (link == null) return
        val assetPath = link.removePrefix(BundledPrefix)
        decoder.execute {
            if (boundLink != link) return@execute
            val drawable = try {
                decode(assetPath)
            } catch (_: Exception) {
                null
            }
            // post() so roda com a view na janela, e aqui ela pode ainda nao estar.
            mainHandler.post { if (drawable != null && boundLink == link) show(drawable) }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        setRunning(true)
    }

    override fun onDetachedFromWindow() {
        setRunning(false)
        super.onDetachedFromWindow()
    }

    private fun show(drawable: Drawable) {
        background = Mo2Drawables.rounded(context, Mo2Colors.MediaTint, CornerDp)
        fallback.visibility = GONE
        image.setImageDrawable(drawable)
        setRunning(isAttachedToWindow)
    }

    private fun showFallback() {
        setRunning(false)
        image.setImageDrawable(null)
        fallback.visibility = VISIBLE
        background = Mo2Drawables.rounded(context, fallbackSurface, CornerDp)
    }

    private fun setRunning(running: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val animated = image.drawable as? AnimatedImageDrawable ?: return
        if (running && animate) animated.start() else animated.stop()
    }

    private fun decode(assetPath: String): Drawable? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) return decodeAnimated(assetPath)
        return context.assets.open(assetPath).use { input ->
            BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = 2 })
        }?.let { BitmapDrawable(resources, it) }
    }

    @TargetApi(Build.VERSION_CODES.P)
    private fun decodeAnimated(assetPath: String): Drawable {
        val source = ImageDecoder.createSource(context.assets, assetPath)
        val fit = ImageDecoder.OnHeaderDecodedListener { imageDecoder, info, _ ->
            val scale = px(WidthDp).toFloat() / max(info.size.width, 1)
            if (scale < 1f) {
                imageDecoder.setTargetSize(
                    max((info.size.width * scale).roundToInt(), 1),
                    max((info.size.height * scale).roundToInt(), 1),
                )
            }
        }
        // Parada, guarda so o primeiro quadro: a lista inteira ocupa bem menos memoria.
        return if (animate) ImageDecoder.decodeDrawable(source, fit) else BitmapDrawable(resources, ImageDecoder.decodeBitmap(source, fit))
    }

    private fun px(value: Int): Int = (value * density).roundToInt()

    companion object {
        const val WidthDp = 88
        const val HeightDp = 66
        private const val CornerDp = 12
        private const val BundledPrefix = "asset://"
        private val decoder = Executors.newFixedThreadPool(2)
        private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    }
}
