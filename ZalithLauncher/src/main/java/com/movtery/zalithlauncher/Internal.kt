/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher

import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.path.URL_PROJECT_INFO
import com.movtery.zalithlauncher.upgrade.GithubContentApi
import com.movtery.zalithlauncher.utils.network.NamedTextSource
import com.movtery.zalithlauncher.utils.network.safeBodyAsJson
import com.movtery.zalithlauncher.utils.network.safeBodyAsText
import com.movtery.zalithlauncher.utils.network.withRetry
import com.movtery.zalithlauncher.utils.string.decodeBase64
import io.ktor.client.request.*

fun launcherName(): String = "Nil Launcher"

/** Reads release and community metadata from Nil Launcher's own repository only. */
fun projectInfoSources(path: String): List<NamedTextSource> = listOf(
    source("nil-github") {
        val api = GLOBAL_CLIENT.get("$URL_PROJECT_INFO/$path").safeBodyAsJson<GithubContentApi>()
        decodeBase64(api.content)
    }
)

private fun source(name: String, fetch: suspend () -> String) = NamedTextSource(name) {
    withRetry(logTag = "ProjectInfo-$name", maxRetries = 2) { fetch() }
}
