/*
 * Zalith Launcher 2 / Nil Launcher
 * Copyright (C) 2025-2026 MovTery and contributors.
 * Copyright (C) 2026 Baseplated and contributors.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.movtery.zalithlauncher.ui.screens.content.settings

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import rikka.shizuku.Shizuku
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

private data class DeviceMemory(
    val totalBytes: Long,
    val availableBytes: Long,
    val launcherHeapUsed: Long,
    val launcherHeapMax: Long,
    val storageAvailable: Long
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0L)
    val usedRatio: Float get() = if (totalBytes > 0L) usedBytes.toFloat() / totalBytes else 0f
}

private data class RecentApp(
    val packageName: String,
    val label: String,
    val lastUsed: Long
)

@Composable
fun PerformanceCenterScreen(
    key: NestedNavKey.Settings,
    settingsScreenKey: TitledNavKey?,
    mainScreenKey: TitledNavKey?
) {
    BaseScreen(
        Triple(key, mainScreenKey, false),
        Triple(NormalNavKey.Settings.Performance, settingsScreenKey, false)
    ) { isVisible ->
        val context = LocalContext.current
        var memory by remember { mutableStateOf(readDeviceMemory(context)) }
        var usageAccess by remember { mutableStateOf(hasUsageAccess(context)) }
        var recentApps by remember { mutableStateOf(emptyList<RecentApp>()) }
        var refreshNonce by remember { mutableStateOf(0) }

        LaunchedEffect(isVisible, refreshNonce) {
            if (isVisible) {
                memory = withContext(Dispatchers.IO) { readDeviceMemory(context) }
                usageAccess = hasUsageAccess(context)
                recentApps = if (usageAccess) {
                    withContext(Dispatchers.IO) { loadRecentlyUsedApps(context) }
                } else {
                    emptyList()
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(com.movtery.zalithlauncher.R.string.performance_center_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(com.movtery.zalithlauncher.R.string.performance_center_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(com.movtery.zalithlauncher.R.string.performance_device_ram),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(com.movtery.zalithlauncher.R.string.performance_ram_used, formatBytes(memory.usedBytes), formatBytes(memory.totalBytes)),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    LinearProgressIndicator(
                        progress = memory.usedRatio.coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(com.movtery.zalithlauncher.R.string.performance_ram_available, formatBytes(memory.availableBytes)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(com.movtery.zalithlauncher.R.string.performance_ram_used_percent, (memory.usedRatio * 100).toInt()),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (memory.availableBytes < 1024L * 1024L * 1024L) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(com.movtery.zalithlauncher.R.string.performance_low_ram_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = stringResource(com.movtery.zalithlauncher.R.string.performance_low_ram_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(com.movtery.zalithlauncher.R.string.performance_ram_headroom_ok),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(com.movtery.zalithlauncher.R.string.performance_launcher_process), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(com.movtery.zalithlauncher.R.string.performance_launcher_heap, formatBytes(memory.launcherHeapUsed), formatBytes(memory.launcherHeapMax)),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        stringResource(com.movtery.zalithlauncher.R.string.performance_launcher_heap_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(com.movtery.zalithlauncher.R.string.performance_storage_available, formatBytes(memory.storageAvailable)),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { refreshNonce++ }
                ) {
                    Text(stringResource(com.movtery.zalithlauncher.R.string.performance_refresh))
                }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { openUsageAccessSettings(context) }
                ) {
                    Text(if (usageAccess) stringResource(com.movtery.zalithlauncher.R.string.performance_usage_access) else stringResource(com.movtery.zalithlauncher.R.string.performance_enable_app_list))
                }
            }

            NilSystemBridgeCard()

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(com.movtery.zalithlauncher.R.string.performance_recent_apps),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (usageAccess) {
                            stringResource(com.movtery.zalithlauncher.R.string.performance_recent_apps_note)
                        } else {
                            stringResource(com.movtery.zalithlauncher.R.string.performance_usage_access_needed)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!usageAccess) {
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { openUsageAccessSettings(context) }
                        ) {
                            Text(stringResource(com.movtery.zalithlauncher.R.string.performance_open_usage_settings))
                        }
                    } else if (recentApps.isEmpty()) {
                        Text(
                            text = stringResource(com.movtery.zalithlauncher.R.string.performance_no_recent_apps),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        recentApps.forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ) {
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = app.label.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = stringResource(com.movtery.zalithlauncher.R.string.performance_last_used, DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(app.lastUsed))),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openAppSystemControls(context, app.packageName) }
                                ) {
                                    Text(stringResource(com.movtery.zalithlauncher.R.string.performance_manage_app))
                                }
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(com.movtery.zalithlauncher.R.string.performance_force_stop_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(com.movtery.zalithlauncher.R.string.performance_force_stop_android14),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(com.movtery.zalithlauncher.R.string.performance_force_stop_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}


@Composable
private fun NilSystemBridgeCard() {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    var binderReady by remember { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(false) }
    var backendLabel by remember { mutableStateOf("Not connected") }
    var dumpPermission by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var rootSnapshot by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == NIL_SHIZUKU_REQUEST_CODE) {
                message = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    "Shizuku access granted."
                } else {
                    "Shizuku access was not granted."
                }
                refresh++
            }
        }
        val binderListener = Shizuku.OnBinderReceivedListener { refresh++ }
        val deadListener = Shizuku.OnBinderDeadListener { refresh++ }
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListener(binderListener)
        Shizuku.addBinderDeadListener(deadListener)
        onDispose {
            Shizuku.removeRequestPermissionResultListener(permissionListener)
            Shizuku.removeBinderReceivedListener(binderListener)
            Shizuku.removeBinderDeadListener(deadListener)
        }
    }

    LaunchedEffect(refresh) {
        binderReady = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        permissionGranted = binderReady && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        backendLabel = if (!binderReady) {
            "Shizuku server not running"
        } else if (!permissionGranted) {
            "Connected · permission needed"
        } else {
            when (runCatching { Shizuku.getUid() }.getOrDefault(-1)) {
                0 -> "Root backend"
                2000 -> "ADB / wireless debugging backend"
                else -> "Shizuku backend"
            }
        }
        dumpPermission = permissionGranted && runCatching {
            Shizuku.checkRemotePermission("android.permission.DUMP") == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("NIL SYSTEM BRIDGE", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text("Optional advanced access", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold)
            Text(
                "Connect Shizuku or Sui to let Nil request explicitly approved system-level diagnostics. Nothing is changed silently.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Status: $backendLabel", style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium)
            Text(
                "Read-only system inspection (DUMP): " + if (dumpPermission) "available" else "not available",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val launch = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                        if (launch != null) {
                            context.startActivity(launch)
                        } else {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
                        }
                    }
                ) { Text("Open Shizuku") }
                Button(
                    modifier = Modifier.weight(1f),
                    enabled = binderReady && !permissionGranted,
                    onClick = {
                        runCatching { Shizuku.requestPermission(NIL_SHIZUKU_REQUEST_CODE) }
                            .onFailure { message = it.message ?: "Unable to request Shizuku permission." }
                    }
                ) { Text(if (permissionGranted) "Access ready" else "Grant access") }
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    rootSnapshot = "Requesting a read-only hardware snapshot…"
                    scope.launch {
                        rootSnapshot = withContext(Dispatchers.IO) {
                            runCatching {
                                val process = ProcessBuilder(
                                    "su", "-c",
                                    "getprop ro.hardware; getprop ro.board.platform; getprop ro.opengles.version; dumpsys SurfaceFlinger --display-id"
                                ).redirectErrorStream(true).start()
                                val output = process.inputStream.bufferedReader().use { it.readText() }.take(2600)
                                val exitCode = process.waitFor()
                                if (exitCode == 0 && output.isNotBlank()) {
                                    output
                                } else {
                                    "Root access was not granted or the device denied the diagnostic command."
                                }
                            }.getOrElse {
                                "Root access is unavailable: " + (it.message ?: "su could not be started.")
                            }
                        }
                    }
                }
            ) { Text("Run read-only root GPU snapshot") }
            rootSnapshot?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "The snapshot only reads hardware properties and SurfaceFlinger display information. It does not change system settings. Shizuku connection status is shown above; ADB and root backends expose different capabilities.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private const val NIL_SHIZUKU_REQUEST_CODE = 7419

private fun readDeviceMemory(context: Context): DeviceMemory {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    activityManager.getMemoryInfo(info)

    val runtime = Runtime.getRuntime()
    val launcherUsed = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
    val storage = StatFs(context.filesDir.absolutePath).availableBytes

    return DeviceMemory(
        totalBytes = info.totalMem,
        availableBytes = info.availMem,
        launcherHeapUsed = launcherUsed,
        launcherHeapMax = runtime.maxMemory(),
        storageAvailable = storage
    )
}

private fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    return appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    ) == AppOpsManager.MODE_ALLOWED
}

private fun loadRecentlyUsedApps(context: Context): List<RecentApp> {
    val usageManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val now = System.currentTimeMillis()
    val start = now - TimeUnit.DAYS.toMillis(1)
    val usageByPackage = usageManager.queryUsageStats(
        UsageStatsManager.INTERVAL_DAILY,
        start,
        now
    ).orEmpty()
        .filter { it.lastTimeUsed in start..now }
        .groupBy { it.packageName }
        .mapValues { (_, entries) -> entries.maxByOrNull { stat -> stat.lastTimeUsed } }
        .mapNotNull { (packageName, stat) ->
            stat?.let { packageName to it.lastTimeUsed }
        }
        .toMap()

    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    val launchableApps = context.packageManager.queryIntentActivities(intent, 0)

    return launchableApps
        .mapNotNull { resolveInfo ->
            val packageName = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
            if (packageName == context.packageName) return@mapNotNull null
            val lastUsed = usageByPackage[packageName] ?: return@mapNotNull null
            RecentApp(
                packageName = packageName,
                label = resolveInfo.loadLabel(context.packageManager).toString(),
                lastUsed = lastUsed
            )
        }
        .distinctBy(RecentApp::packageName)
        .sortedByDescending(RecentApp::lastUsed)
        .take(12)
}

private fun openUsageAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun openAppSystemControls(context: Context, packageName: String) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:$packageName")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "${bytes} B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    do {
        value /= 1024.0
        unit++
    } while (value >= 1024.0 && unit < units.lastIndex)
    return String.format(java.util.Locale.getDefault(), "%.1f %s", value, units[unit])
}
