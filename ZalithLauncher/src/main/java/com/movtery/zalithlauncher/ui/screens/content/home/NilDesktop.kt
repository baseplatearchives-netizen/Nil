/*
 * Nil Launcher desktop environment.
 * Based on the upstream Zalith Launcher project; retain repository license notices.
 */
package com.movtery.zalithlauncher.ui.screens.content.home

import android.annotation.SuppressLint
import android.media.AudioManager
import android.media.ToneGenerator
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.screens.content.elements.backgroundGlass
import kotlin.math.roundToInt

private enum class NilWindow { BROWSER, INSTANCES, ACCOUNTS, SETTINGS, MODS }

@Composable
fun NilDesktop(
    onPlay: () -> Unit,
    onInstances: () -> Unit,
    onAccounts: () -> Unit,
    onSettings: () -> Unit,
    onMods: () -> Unit,
) {
    var startOpen by remember { mutableStateOf(false) }
    var activeWindow by remember { mutableStateOf(NilWindow.BROWSER) }
    var openWindows by remember { mutableStateOf(setOf<NilWindow>()) }
    var muted by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val tone = remember { ToneGenerator(AudioManager.STREAM_SYSTEM, 22) }
    val accent = Color(0xFF8B5CF6)

    fun playUiSound() {
        if (!muted) tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 45)
    }
    fun openWindow(window: NilWindow) {
        playUiSound()
        openWindows = openWindows + window
        activeWindow = window
        startOpen = false
    }

    DisposableEffect(tone) { onDispose { tone.release() } }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DesktopShortcut("⛏", "Minecraft") { playUiSound(); onPlay() }
            DesktopShortcut("📁", "Instances") { openWindow(NilWindow.INSTANCES) }
            DesktopShortcut("🌐", "Nil Browser") { openWindow(NilWindow.BROWSER) }
            DesktopShortcut("🧩", "Mods") { openWindow(NilWindow.MODS) }
            DesktopShortcut("⚙", "Settings") { openWindow(NilWindow.SETTINGS) }
        }

        Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
            color = Color(0x9920263A),
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(BuildKeys.LAUNCHER_NAME, style = MaterialTheme.typography.titleMedium)
                Text("A desktop for Minecraft Java", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(.76f))
            }
        }

        // Independent floating windows. The browser remains inside the desktop activity,
        // so opening another Nil window does not discard its current page.
        openWindows.forEach { window ->
            keyWindow(window) {
                if (window == activeWindow) {
                    NilDesktopWindow(
                        window = window,
                        onClose = { playUiSound(); openWindows = openWindows - window },
                        onMinimize = { playUiSound(); activeWindow = openWindows.firstOrNull { it != window } ?: window; openWindows = if (openWindows.size == 1) emptySet() else openWindows },
                        onFocus = { activeWindow = window },
                        onPlay = onPlay,
                        onInstances = onInstances,
                        onAccounts = onAccounts,
                        onSettings = onSettings,
                        onMods = onMods
                    )
                }
            }
        }

        // Acrylic Start menu.
        AnimatedVisibility(
            visible = startOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 66.dp)
        ) {
            Column(
                Modifier.width(292.dp).shadow(22.dp, RoundedCornerShape(22.dp))
                    .backgroundGlass(24, Color(0xDD171B2B))
                    .background(Color(0xE8171B2B), RoundedCornerShape(22.dp))
                    .border(1.dp, Color.White.copy(.16f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("Start", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("Pinned applications", color = Color.White.copy(.65f), style = MaterialTheme.typography.labelSmall)
                StartItem("⛏", "Minecraft") { playUiSound(); startOpen = false; onPlay() }
                StartItem("🌐", "Nil Browser") { openWindow(NilWindow.BROWSER) }
                StartItem("📁", "Instances") { openWindow(NilWindow.INSTANCES) }
                StartItem("👤", "Accounts") { openWindow(NilWindow.ACCOUNTS) }
                StartItem("🧩", "Mods") { openWindow(NilWindow.MODS) }
                StartItem("⚙", "Settings") { openWindow(NilWindow.SETTINGS) }
            }
        }

        // Windows 11-like centered taskbar with acrylic tint.
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(58.dp)
                .backgroundGlass(20, Color(0xB9171A29))
                .background(Color(0xD9171A29))
                .border(1.dp, Color.White.copy(.12f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            TaskbarItem("⊞", "Start") { playUiSound(); startOpen = !startOpen }
            Spacer(Modifier.width(6.dp))
            TaskbarItem("⛏", "Minecraft") { playUiSound(); onPlay() }
            TaskbarItem("🌐", "Browser") { openWindow(NilWindow.BROWSER) }
            TaskbarItem("📁", "Instances") { openWindow(NilWindow.INSTANCES) }
            TaskbarItem("👤", "Accounts") { openWindow(NilWindow.ACCOUNTS) }
            TaskbarItem("⚙", "Settings") { openWindow(NilWindow.SETTINGS) }
            Spacer(Modifier.width(10.dp))
            Text(if (muted) "🔇" else "🔊", Modifier.clickable { muted = !muted; playUiSound() }.padding(8.dp), color = Color.White)
        }
    }
}

@Composable
private fun keyWindow(window: NilWindow, content: @Composable () -> Unit) {
    content()
}

@Composable
private fun DesktopShortcut(symbol: String, label: String, onClick: () -> Unit) {
    Column(
        Modifier.width(72.dp).clickable(onClick = onClick).padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            Modifier.size(48.dp).shadow(8.dp, RoundedCornerShape(13.dp))
                .background(Color(0xA820263A), RoundedCornerShape(13.dp))
                .border(1.dp, Color.White.copy(.18f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) { Text(symbol, style = MaterialTheme.typography.titleLarge) }
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun TaskbarItem(symbol: String, label: String, onClick: () -> Unit) {
    Column(
        Modifier.size(width = 42.dp, height = 48.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(symbol, style = MaterialTheme.typography.titleMedium, color = Color.White)
        Box(Modifier.padding(top = 2.dp).size(width = 14.dp, height = 3.dp).background(Color(0xFFB9A1FF), RoundedCornerShape(3.dp)))
    }
}

@Composable
private fun StartItem(symbol: String, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(symbol, style = MaterialTheme.typography.titleMedium)
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NilDesktopWindow(
    window: NilWindow,
    onClose: () -> Unit,
    onMinimize: () -> Unit,
    onFocus: () -> Unit,
    onPlay: () -> Unit,
    onInstances: () -> Unit,
    onAccounts: () -> Unit,
    onSettings: () -> Unit,
    onMods: () -> Unit,
) {
    var dragX by remember(window) { mutableFloatStateOf(0f) }
    var dragY by remember(window) { mutableFloatStateOf(0f) }
    val title = when (window) {
        NilWindow.BROWSER -> "Nil Browser"
        NilWindow.INSTANCES -> "File Explorer · Instances"
        NilWindow.ACCOUNTS -> "Accounts"
        NilWindow.SETTINGS -> "Settings"
        NilWindow.MODS -> "Mods & Add-ons"
    }

    Column(
        Modifier.offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .padding(start = 82.dp, top = 70.dp, end = 10.dp, bottom = 70.dp)
            .widthIn(min = 260.dp, max = 520.dp)
            .fillMaxWidth()
            .shadow(24.dp, RoundedCornerShape(18.dp))
            .backgroundGlass(26, Color(0xD91D2233))
            .background(Color(0xE91D2233), RoundedCornerShape(18.dp))
            .border(1.dp, Color.White.copy(.22f), RoundedCornerShape(18.dp))
            .clickable { onFocus() }
    ) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF252B40), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .pointerInput(window) {
                    detectDragGestures { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                    }
                }
                .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleSmall)
            Text("—", Modifier.clickable { onMinimize() }.padding(horizontal = 9.dp), color = Color.White)
            Text("×", Modifier.clickable { onClose() }.padding(horizontal = 9.dp), color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
        when (window) {
            NilWindow.BROWSER -> NilBrowserContent()
            NilWindow.INSTANCES -> WindowActionContent("Manage installed Minecraft versions and profiles.", "Open Instances") { onInstances() }
            NilWindow.ACCOUNTS -> WindowActionContent("Manage Microsoft and offline accounts.", "Open Accounts") { onAccounts() }
            NilWindow.SETTINGS -> WindowActionContent("Personalize Nil, configure performance, controls and rendering.", "Open Settings") { onSettings() }
            NilWindow.MODS -> WindowActionContent("Manage mods, resource packs, shaders and add-ons for a selected instance.", "Open Mods") { onMods() }
        }
    }
}

@Composable
private fun WindowActionContent(description: String, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(description, color = Color.White.copy(.82f), style = MaterialTheme.typography.bodyMedium)
        Surface(
            color = Color(0xFF7652D8),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.clickable(onClick = onClick)
        ) {
            Text(action, Modifier.padding(horizontal = 16.dp, vertical = 11.dp), color = Color.White)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun NilBrowserContent() {
    val context = LocalContext.current
    var address by remember { mutableStateOf("https://www.google.com") }
    var pageTitle by remember { mutableStateOf("New tab") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun navigate() {
        val raw = address.trim()
        val target = if (raw.startsWith("http://") || raw.startsWith("https://")) raw
            else if (raw.contains('.') && !raw.contains(' ')) "https://$raw"
            else "https://www.google.com/search?q=" + android.net.Uri.encode(raw)
        address = target
        webView?.loadUrl(target)
    }

    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BrowserButton("‹") { webView?.let { if (it.canGoBack()) it.goBack() } }
            BrowserButton("›") { webView?.let { if (it.canGoForward()) it.goForward() } }
            BrowserButton("↻") { webView?.reload() }
            BasicTextField(
                value = address,
                onValueChange = { address = it },
                singleLine = true,
                modifier = Modifier.weight(1f).background(Color(0xFF111827), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White)
            )
            BrowserButton("Go") { navigate() }
        }
        if (loading) Text("Loading…", color = Color.White.copy(.7f), style = MaterialTheme.typography.labelSmall)
        Text(pageTitle, color = Color.White.copy(.7f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(250.dp).background(Color.White, RoundedCornerShape(10.dp)),
            factory = {
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            loading = true
                            if (url != null) address = url
                        }
                        override fun onPageFinished(view: WebView?, url: String?) {
                            loading = false
                            pageTitle = view?.title ?: "Nil Browser"
                            if (url != null) address = url
                        }
                    }
                    webChromeClient = WebChromeClient()
                    loadUrl(address)
                    webView = this
                }
            },
            update = { }
        )
        DisposableEffect(Unit) {
            onDispose {
                webView?.stopLoading()
                webView?.removeAllViews()
                webView?.destroy()
                webView = null
            }
        }
    }
}

@Composable
private fun BrowserButton(label: String, onClick: () -> Unit) {
    Surface(
        color = Color(0xFF30384F),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(label, Modifier.padding(horizontal = 10.dp, vertical = 8.dp), color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}
