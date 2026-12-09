package com.example.htmlwidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import java.util.concurrent.atomic.AtomicInteger

class HtmlWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val pending = goAsync()
        val left = AtomicInteger(ids.size)
        ids.forEach { id ->
            WidgetRenderer.render(context, mgr, id) {
                if (left.decrementAndGet() == 0) pending.finish()
            }
        }
    }

    // Перерисовать при изменении размера виджета
    override fun onAppWidgetOptionsChanged(
        context: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        WidgetRenderer.render(context, mgr, id)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { WidgetRenderer.delete(context, it) }
    }
}
