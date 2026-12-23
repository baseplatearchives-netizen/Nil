/*
 * Nil Launcher desktop environment.
 * Based on the upstream Zalith Launcher project; retain repository license notices.
 */
package com.movtery.zalithlauncher.ui.screens.content.home

import android.annotation.SuppressLint
import android.media.AudioManager
import android.media.ToneGenerator
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.petlib.PetAnimation
import com.movtery.petlib.PetTapReaction
import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.account.wardrobe.toArmModel
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.components.PetModelView
import com.movtery.zalithlauncher.ui.screens.content.elements.backgroundGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class NilDesktopApp {
    MINECRAFT, BROWSER, INSTANCES, ACCOUNTS, MODS, SETTINGS
}

private data class DesktopAppInfo(
    val app: NilDesktopApp,
    val title: String,
    val icon: Int,
    val accent: Color
)

private val desktopApps = listOf(
    DesktopAppInfo(NilDesktopApp.MINECRAFT, "Minecraft", R.drawable.ic_nil_minecraft, Color(0xFF5B9A42)),
    DesktopAppInfo(NilDesktopApp.BROWSER, "Nil Browser", R.drawable.ic_nil_browser, Color(0xFF6689EA)),
    DesktopAppInfo(NilDesktopApp.INSTANCES, "Instances", R.drawable.ic_folder_filled, Color(0xFFE3B64C)),
    DesktopAppInfo(NilDesktopApp.ACCOUNTS, "Accounts", R.drawable.ic_person_filled, Color(0xFF6C9DDD)),
    DesktopAppInfo(NilDesktopApp.MODS, "Mods", R.drawable.ic_extension_outlined, Color(0xFF9D7CE8)),
    DesktopAppInfo(NilDesktopApp.SETTINGS, "Settings", R.drawable.ic_settings_filled, Color(0xFF9AA6B9))
)

/**
 * Windows-inspired desktop shell. The parent screen continues rendering the user's
 * selected wallpaper (including the existing image/GIF background support).
 */
@Composable
fun NilDesktop(
    onPlay: (Version?) -> Unit,
    onInstances: () -> Unit,
    onAccounts: () -> Unit,
    onSettings: () -> Unit,
    onMods: () -> Unit,
) {
    val openWindows = remember { mutableStateListOf<NilDesktopApp>() }
    var minimizedWindows by remember { mutableStateOf(setOf<NilDesktopApp>()) }
    var startOpen by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var muted by remember { mutableStateOf(false) }
    var currentTime by remember { mutableStateOf(LocalDateTime.now()) }
    val tone = remember { ToneGenerator(AudioManager.STREAM_SYSTEM, 22) }

    fun playUiSound() {
        if (!muted) tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 42)
    }

    fun focusWindow(app: NilDesktopApp) {
        if (app in openWindows) openWindows.remove(app)
        openWindows.add(app)
        minimizedWindows = minimizedWindows - app
    }

    fun openApp(app: NilDesktopApp) {
        playUiSound()
        focusWindow(app)
        startOpen = false
        searchText = ""
    }

    fun closeApp(app: NilDesktopApp) {
        playUiSound()
        openWindows.remove(app)
        minimizedWindows = minimizedWindows - app
    }

    fun minimizeApp(app: NilDesktopApp) {
        playUiSound()
        minimizedWindows = minimizedWindows + app
    }

    DisposableEffect(tone) {
        onDispose { tone.release() }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalDateTime.now()
            delay(30_000)
        }
    }

    val visibleApps = desktopApps.filter {
        searchText.isBlank() || it.title.contains(searchText, ignoreCase = true)
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            desktopApps.forEach { info ->
                DesktopShortcut(info = info) { openApp(info.app) }
            }
        }

        DesktopPlayerWidget(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 76.dp),
            onAccounts = { openApp(NilDesktopApp.ACCOUNTS) }
        )

        // Fictional archive telemetry: atmospheric UI only, never a real device/security report.
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
                .widthIn(max = 164.dp)
                .background(Color(0xB8141825), RoundedCornerShape(10.dp))
                .border(1.dp, Color(0x557F6BBD), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "RECOVERED SIGNAL / 07",
                color = Color(0xFFB7A5FF),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "ARCHIVE STATUS: PARTIAL",
                color = Color.White.copy(alpha = .82f),
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                "LAST ENTRY: [UNREADABLE]",
                color = Color(0xFFB7B9C7),
                style = MaterialTheme.typography.labelSmall
            )
        }

        // All open windows remain composed together; focusing only changes z-order.
        openWindows.forEachIndexed { index, app ->
            key(app) {
                NilDesktopWindow(
                    app = app,
                    stackIndex = index,
                    minimized = app in minimizedWindows,
                    onClose = { closeApp(app) },
                    onMinimize = { minimizeApp(app) },
                    onFocus = { focusWindow(app) },
                    onPlay = onPlay,
                    onInstances = onInstances,
                    onAccounts = onAccounts,
                    onSettings = onSettings,
                    onMods = onMods
                )
            }
        }

        if (startOpen) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 70.dp)
                    .widthIn(max = 430.dp)
                    .fillMaxWidth(.88f)
                    .shadow(24.dp, RoundedCornerShape(22.dp))
                    .backgroundGlass(28, Color(0xD9222637))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xF2262B40), Color(0xF0191D2C))
                        ),
                        RoundedCornerShape(22.dp)
                    )
                    .border(1.dp, Color.White.copy(alpha = .20f), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_nil_start),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(27.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Start", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(BuildKeys.LAUNCHER_NAME, color = Color.White.copy(alpha = .64f), style = MaterialTheme.typography.labelMedium)
                }

                BasicTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF121625), RoundedCornerShape(11.dp))
                        .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(11.dp))
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        Box {
                            if (searchText.isEmpty()) {
                                Text("Search apps and settings", color = Color.White.copy(alpha = .46f), style = MaterialTheme.typography.bodyMedium)
                            }
                            inner()
                        }
                    }
                )

                Text("Pinned", color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                    modifier = Modifier.heightIn(max = 190.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(visibleApps, key = { it.app.name }) { info ->
                        StartPinnedApp(info = info) { openApp(info.app) }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Baseplated", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { muted = !muted }) {
                        Text(if (muted) "Sounds off" else "Sounds on", color = Color.White.copy(alpha = .78f))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(62.dp)
                .backgroundGlass(22, Color(0xC91B2030))
                .background(Color(0xE91B2030))
                .border(1.dp, Color.White.copy(alpha = .16f), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.weight(1f))
            TaskbarButton(
                icon = R.drawable.ic_nil_start,
                title = "Start",
                active = startOpen,
                customTint = true
            ) {
                playUiSound()
                startOpen = !startOpen
                if (!startOpen) searchText = ""
            }
            TaskbarButton(R.drawable.ic_search, "Search") {
                startOpen = true
                searchText = ""
                playUiSound()
            }
            desktopApps.forEach { info ->
                val appOpen = info.app in openWindows
                TaskbarButton(
                    icon = info.icon,
                    title = info.title,
                    active = appOpen && info.app !in minimizedWindows,
                    customTint = info.app == NilDesktopApp.MINECRAFT || info.app == NilDesktopApp.BROWSER
                ) {
                    playUiSound()
                    if (appOpen && info.app !in minimizedWindows && openWindows.lastOrNull() == info.app) {
                        minimizeApp(info.app)
                    } else {
                        focusWindow(info.app)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier.padding(horizontal = 7.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(currentTime.format(DateTimeFormatter.ofPattern("HH:mm")), color = Color.White, style = MaterialTheme.typography.labelMedium)
                Text(currentTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), color = Color.White.copy(alpha = .70f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DesktopShortcut(info: DesktopAppInfo, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(76.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(45.dp)
                .shadow(8.dp, RoundedCornerShape(12.dp))
                .background(Color(0xAA171D2E), RoundedCornerShape(12.dp))
                .border(1.dp, Color.White.copy(alpha = .18f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(info.icon),
                contentDescription = info.title,
                tint = if (info.app == NilDesktopApp.MINECRAFT || info.app == NilDesktopApp.BROWSER) Color.Unspecified else Color.White,
                modifier = Modifier.size(29.dp)
            )
        }
        Text(info.title, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun StartPinnedApp(info: DesktopAppInfo, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(43.dp)
                .background(info.accent.copy(alpha = .19f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(info.icon),
                contentDescription = info.title,
                tint = if (info.app == NilDesktopApp.MINECRAFT || info.app == NilDesktopApp.BROWSER) Color.Unspecified else Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(info.title, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun TaskbarButton(
    icon: Int,
    title: String,
    active: Boolean = false,
    customTint: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(36.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = title,
            tint = if (customTint) Color.Unspecified else Color.White,
            modifier = Modifier.size(25.dp)
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(width = if (active) 18.dp else 5.dp, height = 3.dp)
                .background(if (active) Color(0xFFB9A1FF) else Color.White.copy(alpha = .35f), RoundedCornerShape(2.dp))
        )
    }
}

@Composable
private fun DesktopPlayerWidget(modifier: Modifier = Modifier, onAccounts: () -> Unit) {
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val refreshWardrobe by AccountsManager.refreshWardrobe.collectAsStateWithLifecycle()
    val skinStamp = account?.getSkinFile()?.lastModified()
    val capeStamp = account?.getCapeFile()?.lastModified()
    val skinBytes by produceState<ByteArray?>(null, account, refreshWardrobe, skinStamp) {
        value = withContext(Dispatchers.IO) {
            account?.getSkinFile()?.takeIf { it.exists() }?.inputStream()?.use { it.readBytes() }
        }
    }
    val capeBytes by produceState<ByteArray?>(null, account, refreshWardrobe, capeStamp) {
        value = withContext(Dispatchers.IO) {
            account?.getCapeFile()?.takeIf { it.exists() }?.inputStream()?.use { it.readBytes() }
        }
    }

    Column(
        modifier = modifier
            .width(168.dp)
            .shadow(18.dp, RoundedCornerShape(20.dp))
            .backgroundGlass(25, Color(0xC91B2030))
            .background(Color(0xD51C2233), RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(alpha = .19f), RoundedCornerShape(20.dp))
            .clickable(onClick = onAccounts)
            .padding(11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("PLAYER PROFILE", color = Color.White.copy(alpha = .65f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        Box(Modifier.fillMaxWidth().height(155.dp), contentAlignment = Alignment.Center) {
            PetModelView(
                modifier = Modifier.fillMaxSize(),
                skin = skinBytes,
                cape = capeBytes,
                arm = account?.skinModelType?.toArmModel(),
                yaw = 0.0f,
                lightAzimuth = 20f,
                animation = PetAnimation.Idle,
                tapReaction = PetTapReaction.Interact,
                dragYaw = true
            )
        }
        Text(account?.username ?: "No Minecraft account", color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        Text(
            if (account == null) "Add an account" else "Minecraft account",
            color = Color.White.copy(alpha = .68f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun NilDesktopWindow(
    app: NilDesktopApp,
    stackIndex: Int,
    minimized: Boolean,
    onClose: () -> Unit,
    onMinimize: () -> Unit,
    onFocus: () -> Unit,
    onPlay: (Version?) -> Unit,
    onInstances: () -> Unit,
    onAccounts: () -> Unit,
    onSettings: () -> Unit,
    onMods: () -> Unit
) {
    var dragX by remember(app) { mutableFloatStateOf(0f) }
    var dragY by remember(app) { mutableFloatStateOf(0f) }
    var maximized by remember(app) { mutableStateOf(false) }
    val info = desktopApps.first { it.app == app }
    val title = info.title
    val windowShape = RoundedCornerShape(14.dp)

    val positionModifier = if (maximized) {
        Modifier.fillMaxSize().padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 68.dp)
    } else {
        Modifier
            .widthIn(min = 270.dp, max = 530.dp)
            .fillMaxWidth(.82f)
            .heightIn(min = 230.dp, max = if (app == NilDesktopApp.BROWSER) 500.dp else 390.dp)
            .padding(start = 82.dp, top = 54.dp, end = 8.dp, bottom = 70.dp)
            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .offset(x = (stackIndex * 10).dp, y = (stackIndex * 8).dp)
    }

    Column(
        modifier = positionModifier
            .offset(x = if (minimized) (-2400).dp else 0.dp, y = if (minimized) (-2400).dp else 0.dp)
            .zIndex(stackIndex.toFloat() + 1f)
            .shadow(26.dp, windowShape)
            .backgroundGlass(28, Color(0xD81D2335))
            .background(
                Brush.verticalGradient(listOf(Color(0xF0262D42), Color(0xEA191F30))),
                windowShape
            )
            .border(1.dp, Color.White.copy(alpha = .23f), windowShape)
            .clip(windowShape)
            .clickable(onClick = onFocus)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF252C40).copy(alpha = .96f))
                .pointerInput(app, maximized) {
                    if (!maximized) {
                        detectDragGestures { change, amount ->
                            change.consume()
                            dragX += amount.x
                            dragY += amount.y
                        }
                    }
                }
                .padding(start = 11.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(info.icon),
                contentDescription = null,
                tint = if (app == NilDesktopApp.MINECRAFT || app == NilDesktopApp.BROWSER) Color.Unspecified else Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(9.dp))
            Text(title, modifier = Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
            WindowControl("—", onMinimize)
            WindowControl(if (maximized) "❐" else "□", onClick = { maximized = !maximized })
            WindowControl("×", onClose, close = true)
        }

        when (app) {
            NilDesktopApp.MINECRAFT -> MinecraftWindowContent(onPlay, onInstances)
            NilDesktopApp.BROWSER -> NilBrowserContent()
            NilDesktopApp.INSTANCES -> InstancesWindowContent(onPlay, onInstances)
            NilDesktopApp.ACCOUNTS -> AccountsWindowContent(onAccounts)
            NilDesktopApp.MODS -> ModsWindowContent(onMods)
            NilDesktopApp.SETTINGS -> SettingsWindowContent(onSettings)
        }
    }
}

@Composable
private fun WindowControl(label: String, onClick: () -> Unit, close: Boolean = false) {
    Box(
        modifier = Modifier
            .size(width = 34.dp, height = 28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (close) Color.Transparent else Color.White.copy(alpha = .05f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (close) Color(0xFFFFB7BE) else Color.White.copy(alpha = .90f), style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun MinecraftWindowContent(onPlay: (Version?) -> Unit, onInstances: () -> Unit) {
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val currentVersion by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_nil_minecraft), null, tint = Color.Unspecified, modifier = Modifier.size(38.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Minecraft Java Edition", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(currentVersion?.getVersionName() ?: "No selected installation", color = Color.White.copy(alpha = .67f), style = MaterialTheme.typography.labelSmall)
            }
        }
        Button(onClick = { onPlay(currentVersion) }, modifier = Modifier.fillMaxWidth(), enabled = currentVersion != null) {
            Text("PLAY")
        }
        Text(versions.size.toString() + " installed profile(s)", color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.labelSmall)
        TextButton(onClick = onInstances) { Text("Manage installations") }
    }
}

@Composable
private fun InstancesWindowContent(onPlay: (Version?) -> Unit, onInstances: () -> Unit) {
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Installed instances", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(versions.size.toString(), color = Color.White.copy(alpha = .65f), style = MaterialTheme.typography.labelSmall)
        }
        if (versions.isEmpty()) {
            Text("No Minecraft installations yet.", color = Color.White.copy(alpha = .75f), style = MaterialTheme.typography.bodySmall)
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(versions, key = { it.getVersionName() }) { version ->
                    Row(
                        Modifier.fillMaxWidth()
                            .background(Color.White.copy(alpha = .055f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(version.getVersionName(), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            Text("Minecraft profile", color = Color.White.copy(alpha = .55f), style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { onPlay(version) }) { Text("Play") }
                    }
                }
            }
        }
        TextButton(onClick = onInstances) { Text("Open full instance manager") }
    }
}

@Composable
private fun AccountsWindowContent(onAccounts: () -> Unit) {
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Minecraft account", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(42.dp).background(Color(0xFF3B4562), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_person_filled), null, tint = Color.White, modifier = Modifier.size(27.dp))
            }
            Column {
                Text(account?.username ?: "No account connected", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Text(if (account == null) "Sign in to play" else "Minecraft account", color = Color.White.copy(alpha = .65f), style = MaterialTheme.typography.labelSmall)
            }
        }
        Button(onClick = onAccounts, modifier = Modifier.fillMaxWidth()) { Text("Manage accounts") }
    }
}

@Composable
private fun ModsWindowContent(onMods: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Mods & content", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Manage mods, resource packs, shader packs and add-ons for your selected Minecraft installation.", color = Color.White.copy(alpha = .75f), style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniFeatureChip("Mods")
            MiniFeatureChip("Resource packs")
            MiniFeatureChip("Shaders")
        }
        Button(onClick = onMods, modifier = Modifier.fillMaxWidth()) { Text("Open mod manager") }
    }
}

@Composable
private fun SettingsWindowContent(onSettings: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("Quick settings", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        SettingsQuickRow(R.drawable.ic_settings_filled, "Personalization", "Wallpaper, theme and desktop")
        SettingsQuickRow(R.drawable.ic_download_2_filled, "Performance", "Memory and background apps")
        SettingsQuickRow(R.drawable.ic_videogame_asset_outlined, "Minecraft", "Java, controls and rendering")
        Button(onClick = onSettings, modifier = Modifier.fillMaxWidth()) { Text("Open all settings") }
    }
}

@Composable
private fun SettingsQuickRow(icon: Int, title: String, description: String) {
    Row(
        Modifier.fillMaxWidth().background(Color.White.copy(alpha = .055f), RoundedCornerShape(10.dp)).padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(painterResource(icon), null, tint = Color.White, modifier = Modifier.size(23.dp))
        Column {
            Text(title, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Text(description, color = Color.White.copy(alpha = .6f), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun MiniFeatureChip(label: String) {
    Box(Modifier.background(Color(0xFF383252), RoundedCornerShape(8.dp)).padding(horizontal = 9.dp, vertical = 6.dp)) {
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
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
        if (raw.isBlank()) return
        val target = when {
            raw.startsWith("https://") || raw.startsWith("http://") -> raw
            raw.contains('.') && !raw.contains(' ') -> "https://$raw"
            else -> "https://www.google.com/search?q=" + android.net.Uri.encode(raw)
        }
        address = target
        webView?.loadUrl(target)
    }

    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            BrowserControl("‹") { webView?.let { if (it.canGoBack()) it.goBack() } }
            BrowserControl("›") { webView?.let { if (it.canGoForward()) it.goForward() } }
            BrowserControl("↻") { webView?.reload() }
            BasicTextField(
                value = address,
                onValueChange = { address = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                modifier = Modifier.weight(1f)
                    .background(Color(0xFF111827), RoundedCornerShape(8.dp))
                    .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            )
            BrowserControl("Go") { navigate() }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(pageTitle, modifier = Modifier.weight(1f), color = Color.White.copy(alpha = .7f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            if (loading) Text("Loading…", color = Color(0xFFB9A1FF), style = MaterialTheme.typography.labelSmall)
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(8.dp)).background(Color.White),
            factory = {
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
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
private fun BrowserControl(label: String, onClick: () -> Unit) {
    Box(
        Modifier.height(34.dp).background(Color(0xFF343D57), RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}
