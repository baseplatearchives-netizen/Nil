/*
 * Nil Launcher desktop home.
 * Upstream launcher licensing and attribution are retained in the repository.
 */
package com.movtery.zalithlauncher.ui.screens.content.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.R

/**
 * Windows-inspired launcher desktop. The launcher background (including existing
 * image/GIF wallpaper support) is supplied by the parent screen.
 */
@Composable
fun NilDesktop(
    onPlay: () -> Unit,
    onInstances: () -> Unit,
    onAccounts: () -> Unit,
    onSettings: () -> Unit,
    onDownloads: () -> Unit,
) {
    var startOpen by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    val desktopText = Color.White

    Box(modifier = Modifier.fillMaxSize()) {
        // Desktop shortcuts
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DesktopShortcut(
                icon = R.drawable.ic_videogame_asset_outlined,
                label = "Minecraft",
                onClick = onPlay
            )
            DesktopShortcut(
                icon = R.drawable.ic_folder_filled,
                label = "Instances",
                onClick = onInstances
            )
            DesktopShortcut(
                icon = R.drawable.ic_download_2_filled,
                label = "Downloads",
                onClick = onDownloads
            )
            DesktopShortcut(
                icon = R.drawable.ic_settings_filled,
                label = "Settings",
                onClick = onSettings
            )
        }

        // Small desktop identity and selected product state
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            color = Color(0x990D1020),
            contentColor = desktopText,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(BuildKeys.LAUNCHER_NAME, style = MaterialTheme.typography.titleMedium)
                Text("Minecraft Java • Android", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = .78f))
            }
        }

        // Start menu
        AnimatedVisibility(
            visible = startOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 68.dp)
        ) {
            Surface(
                modifier = Modifier
                    .width(300.dp)
                    .shadow(18.dp, RoundedCornerShape(22.dp)),
                color = MaterialTheme.colorScheme.surface.copy(alpha = .97f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Welcome to Nil", style = MaterialTheme.typography.titleLarge, color = accent)
                    Text("Your Minecraft Java desktop", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    StartMenuItem(R.drawable.ic_play_arrow_filled, "Play Minecraft", onPlay)
                    StartMenuItem(R.drawable.ic_folder_filled, "Instances", onInstances)
                    StartMenuItem(R.drawable.ic_home_filled, "Accounts", onAccounts)
                    StartMenuItem(R.drawable.ic_download_2_filled, "Downloads", onDownloads)
                    StartMenuItem(R.drawable.ic_settings_filled, "Settings & personalization", onSettings)
                }
            }
        }

        // Windows-like taskbar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(56.dp),
            color = Color(0xE61A1B27),
            contentColor = Color.White,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (startOpen) accent.copy(alpha = .35f) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(42.dp).clickable { startOpen = !startOpen }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_home_filled),
                            contentDescription = "Start",
                            tint = Color.White,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Text("Nil", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                TaskbarIcon(R.drawable.ic_play_arrow_filled, "Play", onPlay)
                TaskbarIcon(R.drawable.ic_folder_filled, "Instances", onInstances)
                TaskbarIcon(R.drawable.ic_home_filled, "Accounts", onAccounts)
                TaskbarIcon(R.drawable.ic_settings_filled, "Settings", onSettings)
                Column(horizontalAlignment = Alignment.End) {
                    Text("NIL", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Text("JAVA", color = Color.White.copy(alpha = .7f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun DesktopShortcut(icon: Int, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(76.dp)
            .clickable(onClick = onClick)
            .padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            color = Color(0xAA171A2B),
            shape = RoundedCornerShape(15.dp),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), contentDescription = label, tint = Color.White, modifier = Modifier.size(27.dp))
            }
        }
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun StartMenuItem(icon: Int, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TaskbarIcon(icon: Int, label: String, onClick: () -> Unit) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(38.dp).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}
