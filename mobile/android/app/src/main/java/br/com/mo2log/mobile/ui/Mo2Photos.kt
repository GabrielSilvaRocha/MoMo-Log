package br.com.mo2log.mobile.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** Fotos do Inicio, abertas uma vez e fora da tela: decodificar todas a cada visita travava a troca de aba. */
object Mo2Photos {
    private const val SidePx = 1080
    private val photos = ConcurrentHashMap<Int, Bitmap>()
    private val waiting = HashMap<Int, MutableList<() -> Unit>>()
    private val worker = Executors.newFixedThreadPool(2)
    private val main = Handler(Looper.getMainLooper())

    fun ready(imageRes: Int): Bitmap? = photos[imageRes]

    /** Chamar na thread principal. [onReady] so roda quando a foto ainda nao estava pronta. */
    fun load(context: Context, imageRes: Int, onReady: () -> Unit) {
        if (photos.containsKey(imageRes)) return
        waiting[imageRes]?.let { it += onReady; return }
        waiting[imageRes] = mutableListOf(onReady)
        val app = context.applicationContext
        worker.execute {
            val bitmap = runCatching { decode(app, imageRes) }.getOrNull()
            main.post {
                if (bitmap != null) photos[imageRes] = bitmap
                waiting.remove(imageRes)?.forEach { it() }
            }
        }
    }

    fun into(view: ImageView, imageRes: Int) {
        view.setImageBitmap(ready(imageRes))
        load(view.context, imageRes) { view.setImageBitmap(ready(imageRes)) }
    }

    private fun decode(context: Context, imageRes: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return BitmapFactory.decodeResource(context.resources, imageRes)
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.resources, imageRes)) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > SidePx) decoder.setTargetSize(info.size.width * SidePx / largest, info.size.height * SidePx / largest)
        }
    }
}
