package com.example.htmlwidget

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.RemoteViews

/**
 * Android-виджеты не умеют показывать HTML напрямую,
 * поэтому HTML рисуется в скрытом WebView, превращается в картинку,
 * и эта картинка кладётся в виджет.
 */
object WidgetRenderer {
    private const val PREFS = "widgets"

    const val DEFAULT_HTML = """<body style="margin:0;height:100vh;display:flex;flex-direction:column;justify-content:center;padding:0 22px;box-sizing:border-box;background:#000;color:#fff;font-family:sans-serif">
  <div id="t" style="font-size:52px;font-weight:300"></div>
  <div style="opacity:.6;margin-top:4px">Мой HTML-виджет</div>
  <script>
    var d = new Date();
    document.getElementById('t').textContent = d.toTimeString().slice(0, 5);
  </script>
</body>"""

    fun getHtml(ctx: Context, id: Int): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("html_$id", DEFAULT_HTML) ?: DEFAULT_HTML

    fun saveHtml(ctx: Context, id: Int, html: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("html_$id", html).apply()
    }

    fun delete(ctx: Context, id: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove("html_$id").apply()
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun render(ctx: Context, mgr: AppWidgetManager, id: Int, done: () -> Unit = {}) {
        val app = ctx.applicationContext
        val opts = mgr.getAppWidgetOptions(id)
        val d = app.resources.displayMetrics.density.coerceAtMost(2.5f)
        val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250).coerceAtLeast(60)
        val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110).coerceAtLeast(60)
        val w = (wDp * d).toInt()
        val h = (hDp * d).toInt()
        val html = getHtml(app, id)

        Handler(Looper.getMainLooper()).post {
            val web = WebView(app)
            web.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            web.settings.javaScriptEnabled = true
            web.setBackgroundColor(Color.BLACK)
            web.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            web.layout(0, 0, w, h)

            web.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    view.postDelayed({
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        val r = 28f * d
                        val path = Path().apply {
                            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, Path.Direction.CW)
                        }
                        canvas.clipPath(path)
                        view.draw(canvas)
                        view.destroy()

                        val rv = RemoteViews(app.packageName, R.layout.widget)
                        rv.setImageViewBitmap(R.id.img, bmp)

                        // Тап по виджету открывает редактор для этого виджета
                        val intent = Intent(app, MainActivity::class.java)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        val pi = PendingIntent.getActivity(
                            app, id, intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        rv.setOnClickPendingIntent(R.id.root, pi)

                        mgr.updateAppWidget(id, rv)
                        done()
                    }, 300)
                }
            }
            web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
        }
    }
}
