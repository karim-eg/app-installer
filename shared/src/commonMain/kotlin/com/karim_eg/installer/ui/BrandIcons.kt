package com.karim_eg.installer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

const val GITHUB_URL = "https://github.com/karim-eg"
const val WEBSITE_URL = "https://karim-eg.github.io"
const val PLAY_DEV_URL = "https://play.google.com/store/apps/dev?id=6033125290854254520"

private const val GITHUB_PATH = "M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"

// Globe icon for the website link.
private const val WEB_PATH = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 17.93c-3.95-.49-7-3.85-7-7.93 0-.62.08-1.21.21-1.79L9 15v1c0 1.1.9 2 2 2v1.93zm6.9-2.54c-.26-.81-1-1.39-1.9-1.39h-1v-3c0-.55-.45-1-1-1H8v-2h2c.55 0 1-.45 1-1V7h2c1.1 0 2-.9 2-2v-.41c2.93 1.19 5 4.06 5 7.41 0 2.08-.8 3.97-2.1 5.39z"

// Google Play mark: a rounded triangle pointing right, cut into four facets like the store logo.
private const val PLAY_PATH = "M3.6 2.4 L13.4 12 L3.6 21.6 C3.2 21.3 3 20.9 3 20.4 V3.6 C3 3.1 3.2 2.7 3.6 2.4 Z M14.8 10.6 L5.4 1.3 L18.2 8.6 Z M14.8 13.4 L18.2 15.4 L5.4 22.7 Z M19.6 9.4 L21.4 10.4 C22.2 10.9 22.2 13.1 21.4 13.6 L19.6 14.6 L16.2 12 Z"

private fun brandIcon(name: String, path: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
        .build()

// Four squares: the Apps tab.
private const val APPS_PATH = "M4 4h7v7H4z M13 4h7v7h-7z M4 13h7v7H4z M13 13h7v7h-7z"

fun appsIcon(): ImageVector = brandIcon("apps", APPS_PATH)

/** The two developer links as icon buttons. They open through the system, so no extra permission is needed. */
@Composable
fun DeveloperIconLinks(tint: Color) {
    val uri = LocalUriHandler.current
    val github = remember { brandIcon("github", GITHUB_PATH) }
    val web = remember { brandIcon("website", WEB_PATH) }
    val play = remember { brandIcon("googleplay", PLAY_PATH) }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = { runCatching { uri.openUri(GITHUB_URL) } }) {
            Icon(github, contentDescription = "GitHub", tint = tint, modifier = Modifier.size(26.dp))
        }
        IconButton(onClick = { runCatching { uri.openUri(WEBSITE_URL) } }) {
            Icon(web, contentDescription = "Website", tint = tint, modifier = Modifier.size(26.dp))
        }
        IconButton(onClick = { runCatching { uri.openUri(PLAY_DEV_URL) } }) {
            Icon(play, contentDescription = "Google Play", tint = tint, modifier = Modifier.size(26.dp))
        }
    }
}
