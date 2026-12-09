package com.example.htmlwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val mgr = AppWidgetManager.getInstance(this)
        val isConfigure = intent.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
        var id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        // Открыли из лаунчера — редактируем первый добавленный виджет
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            id = mgr.getAppWidgetIds(ComponentName(this, HtmlWidgetProvider::class.java))
                .firstOrNull() ?: AppWidgetManager.INVALID_APPWIDGET_ID
        }
        val widgetId = id
        val hasWidget = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID

        // Если нажать «назад» при добавлении — виджет не добавится
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))

        val initial = if (hasWidget) WidgetRenderer.getHtml(this, widgetId)
        else WidgetRenderer.DEFAULT_HTML

        setContent {
            AppTheme {
                Editor(initial = initial, canSave = hasWidget) { html ->
                    WidgetRenderer.saveHtml(this, widgetId, html)
                    WidgetRenderer.render(this, mgr, widgetId)
                    if (isConfigure) {
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        )
                        finish()
                    } else {
                        Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val base = if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(ctx) else darkColorScheme()
    // Material You цвета + чисто чёрный фон
    val scheme = base.copy(background = Color.Black, surface = Color.Black)
    // Шрифт не задаём — по умолчанию используется системный
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun Editor(initial: String, canSave: Boolean, onSave: (String) -> Unit) {
    var html by remember { mutableStateOf(initial) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(16.dp)
    ) {
        Text("HTML виджет", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            if (canSave) "Пиши HTML — снизу превью, кнопка обновит виджет"
            else "Сначала добавь виджет «HTML Widget» на главный экран",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(28.dp)),
            factory = { c ->
                WebView(c).apply {
                    settings.javaScriptEnabled = true
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = {
                if (it.tag != html) {
                    it.tag = html
                    it.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
                }
            }
        )
        Spacer(Modifier.height(12.dp))

        TextField(
            value = html,
            onValueChange = { html = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent
            )
        )
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { onSave(html) },
            enabled = canSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Сохранить и обновить виджет")
        }
    }
}
