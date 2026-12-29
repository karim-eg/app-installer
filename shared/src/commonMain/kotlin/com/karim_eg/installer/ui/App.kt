package com.karim_eg.installer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontFamily

private fun mb(bytes: Long, unit: String): String {
    val tenths = (bytes * 10 / (1024 * 1024)).coerceAtLeast(1)
    return "${tenths / 10}.${tenths % 10} $unit"
}

@Composable
fun InstallerApp(
    state: UiState,
    actions: Actions,
    adSlot: @Composable (AdPlacement) -> Unit,
) {
    val s = if (state.arabic) ArStrings else EnStrings
    val dark = when (state.theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val direction = if (state.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors) {
            var tab by rememberSaveable { mutableIntStateOf(0) }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text(s.appName, fontWeight = FontWeight.SemiBold) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            MaterialTheme.colorScheme.background,
                            Color.Unspecified,
                            Color.Unspecified,
                            Color.Unspecified,
                            Color.Unspecified
                        ),
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavItem(tab == 0, { tab = 0 }, Icons.Default.Home, s.tabHome)
                        NavItem(tab == 1, { tab = 1 }, Icons.AutoMirrored.Filled.List, s.tabHistory)
                        NavItem(tab == 2, { tab = 2 }, Icons.Default.Settings, s.tabSettings)
                    }
                },
            ) { padding ->
                Box(Modifier.padding(padding).fillMaxSize()) {
                    when (tab) {
                        0 -> HomeTab(state, actions, s) { adSlot(it) }
                        1 -> HistoryTab(state, actions, s) { adSlot(it) }
                        else -> SettingsTab(state, actions, s)
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
) {
    // Only the selected item shows its label (Karim's rule for bottom navigation).
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label) },
        alwaysShowLabel = false,
        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun HomeTab(state: UiState, actions: Actions, s: Strings, adSlot: @Composable (AdPlacement) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            if (state.batch.isNotEmpty()) BatchCard(state, s, actions) else when (val p = state.phase) {
                Phase.Idle -> PickCard(s, actions)
                Phase.Analyzing -> BigCard {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(s.analyzing, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                is Phase.Ready -> ReadyCard(p.details, state.canInstall, state.uninstallError, s, actions) { adSlot(AdPlacement.InstallStrip) }
                is Phase.Installing -> InstallingCard(p, s)
                is Phase.Success -> SuccessCard(p.details, s, actions)
                is Phase.Failed -> FailedCard(p, state.uninstallError, s, actions)
            }
        }
        item { adSlot(AdPlacement.HomeBottom) }
    }
}

@Composable
private fun BigCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) { content() }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, size: Int = 72, tint: Boolean = true) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size((size / 2).dp),
        )
    }
}

@Composable
private fun PickCard(s: Strings, actions: Actions) {
    BigCard {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RoundIcon(Icons.Default.Add, 84)
            Text(
                s.pickTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlignCenter = true,
            )
            Text(
                s.pickSub,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlignCenter = true,
            )
            Chip(s.formats)
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = actions::pickFiles,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
            ) { Text(s.chooseFiles, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun Text(
    text: String,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    fontWeight: FontWeight? = null,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    textAlignCenter: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Text(
        text = text,
        style = style,
        color = color,
        fontWeight = fontWeight,
        fontSize = fontSize,
        textAlign = if (textAlignCenter) androidx.compose.ui.text.style.TextAlign.Center else null,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun Chip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun AppHeader(d: PackageDetails) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (d.icon != null) {
            Image(
                d.icon, null,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit,
            )
        } else {
            RoundIcon(Icons.Default.Add, 64)
        }
        Column(Modifier.weight(1f)) {
            Text(d.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 2)
            if (d.packageName.isNotEmpty()) {
                Text(d.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.padding(start = 16.dp))
    }
}

/** "1.0.0 (12)": the name the user reads next to the number Android actually compares. */
private fun versionWithCode(name: String, code: Long): String = if (code > 0) "$name ($code)" else name

/** Why "Uninstall and install" could not open Android's uninstall screen, shown under the button. */
@Composable
private fun UninstallNote(e: UninstallError, s: Strings) {
    if (e == UninstallError.None) return
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.errorContainer).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Default.Warning, null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
        )
        Text(
            if (e == UninstallError.Self) s.uninstallSelf else s.uninstallFailed,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun ReadyCard(
    d: PackageDetails,
    canInstall: Boolean,
    uninstallError: UninstallError,
    s: Strings,
    actions: Actions,
    adSlot: @Composable () -> Unit,
) {
    BigCard {
        AppHeader(d)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(d.kind.label)
            Chip(mb(d.sizeBytes, s.unitMb))
        }
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // Android compares versionCode, not versionName, so on a conflict both numbers are
            // shown: "1.0.0" over "1.0.0" looks like a bug until the codes are visible.
            val codes = d.conflict != ConflictKind.None
            if (d.versionName.isNotEmpty()) {
                Fact(s.version, if (codes) versionWithCode(d.versionName, d.versionCode) else d.versionName)
            }
            if (d.installedVersion != null) {
                Fact(s.installedNow, if (codes) versionWithCode(d.installedVersion, d.installedCode) else d.installedVersion)
            }
            if (d.splitCount > 1) Fact(s.splits, d.splitCount.toString())
        }
        VersionNote(d, s)
        SignatureSummaryCard(d, s)
        ConflictNotice(d, s)
        if (d.kind == PackageKind.Aab) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(s.aabTitle, fontWeight = FontWeight.SemiBold)
                    Text(s.aabBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        when {
            !canInstall -> {
                Text(s.allowTitle, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(s.allowBody, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Button(onClick = actions::allowInstalls, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) { Text(s.allowButton, fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = actions::reset, modifier = Modifier.fillMaxWidth()) { Text(s.cancel) }
            }
            else -> {
                // A compact native strip directly above the Install button, the placement Karim asked
                // for. It draws nothing at all when no ad filled, so the button keeps its position.
                Box(Modifier.fillMaxWidth().padding(bottom = 10.dp)) { adSlot() }
                if (d.conflict != ConflictKind.None) {
                    Button(onClick = actions::uninstallAndInstall, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) { Text(s.uninstallAndInstall, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = actions::install, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)) { Text(s.installAnyway) }
                } else {
                    Button(onClick = actions::install, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) { Text(s.install, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
                }
                UninstallNote(uninstallError, s)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = actions::reset, modifier = Modifier.fillMaxWidth()) { Text(s.cancel) }
            }
        }
    }
}

@Composable
private fun InstallingCard(p: Phase.Installing, s: Strings) {
    BigCard {
        AppHeader(p.details)
        Spacer(Modifier.height(20.dp))
        Text(s.installing, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { p.progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
        )
    }
}

@Composable
private fun SuccessCard(d: PackageDetails, s: Strings, actions: Actions) {
    BigCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIcon(Icons.Default.Check, 84)
            Text(s.successTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(d.label, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, textAlignCenter = true)
            Spacer(Modifier.height(4.dp))
            Button(onClick = { actions.openApp(d.packageName) }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) { Text(s.open, fontWeight = FontWeight.SemiBold) }
            TextButton(onClick = actions::reset, modifier = Modifier.fillMaxWidth()) { Text(s.done) }
        }
    }
}

@Composable
private fun FailedCard(p: Phase.Failed, uninstallError: UninstallError, s: Strings, actions: Actions) {
    val msg = when (p.reason) {
        FailReason.Blocked -> s.failBlocked
        FailReason.Conflict -> s.failConflict
        FailReason.Incompatible -> s.failIncompatible
        FailReason.Invalid -> s.failInvalid
        FailReason.Storage -> s.failStorage
        FailReason.Aborted -> s.failAborted
        FailReason.Downgrade -> s.failDowngrade
        FailReason.Signature -> s.failSignature
        FailReason.Unsupported -> s.invalidFile
        FailReason.Other -> s.failOther
    }
    // Android only reports a key mismatch or a downgrade after the install has already failed, so
    // offer the same way out here instead of leaving the user to uninstall by hand.
    val offerUninstall = p.details?.packageName?.isNotEmpty() == true &&
        (p.reason == FailReason.Signature || p.reason == FailReason.Downgrade || p.reason == FailReason.Conflict)
    BigCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIcon(Icons.Default.Close, 84)
            Text(s.failedTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlignCenter = true)
            val failed = p.details
            if (offerUninstall && failed != null) {
                // A same-name downgrade only explains itself once the versionCode sits next to the name.
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    if (failed.versionName.isNotEmpty()) {
                        Fact(s.version, versionWithCode(failed.versionName, failed.versionCode))
                    }
                    failed.installedVersion?.let { Fact(s.installedNow, versionWithCode(it, failed.installedCode)) }
                }
            }
            if (p.detail.isNotEmpty() && p.reason == FailReason.Other) {
                Text(p.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlignCenter = true)
            }
            Spacer(Modifier.height(4.dp))
            if (offerUninstall) {
                Button(onClick = actions::uninstallAndInstall, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) { Text(s.uninstallAndInstall, fontWeight = FontWeight.SemiBold) }
                UninstallNote(uninstallError, s)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = actions::reset, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)) { Text(s.tryAgain) }
            } else {
                Button(onClick = actions::reset, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) { Text(s.tryAgain, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun HistoryTab(state: UiState, actions: Actions, s: Strings, adSlot: @Composable (AdPlacement) -> Unit) {
    var ask by remember { mutableStateOf(false) }
    if (state.history.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIcon(Icons.AutoMirrored.Filled.List, 72)
                Text(s.historyEmpty, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            // One card, rows inside: lists should look like lists.
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    // The ad is a row of this list, after the second entry, instead of a block pinned
                    // under it: a list that keeps growing used to push the ad out of sight for good.
                    val adAfter = if (state.history.size > 2) 1 else state.history.lastIndex
                    state.history.forEachIndexed { i, h ->
                        if (i > 0) androidx.compose.material3.HorizontalDivider(
                            Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RoundIcon(if (h.ok) Icons.Default.Check else Icons.Default.Close, 40)
                            Column(Modifier.weight(1f)) {
                                Text(h.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(
                                    listOf(h.versionName, h.timeText).filter { it.isNotEmpty() }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                if (h.ok) s.installedOk else s.installedFail,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (i == adAfter) {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                                adSlot(AdPlacement.HistoryRow)
                            }
                        }
                    }
                }
            }
        }
        item {
            TextButton(onClick = { ask = true }, modifier = Modifier.fillMaxWidth()) { Text(s.historyClear) }
        }
    }
    if (ask) {
        AlertDialog(
            onDismissRequest = { ask = false },
            title = { Text(s.clearAsk) },
            confirmButton = { TextButton(onClick = { ask = false; actions.clearHistory() }) { Text(s.yes) } },
            dismissButton = { TextButton(onClick = { ask = false }) { Text(s.no) } },
        )
    }
}

@Composable
private fun SettingsTab(state: UiState, actions: Actions, s: Strings) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsSection(s.appearance) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(state.theme == ThemeMode.System, s.themeSystem) { actions.setTheme(ThemeMode.System) }
                    ChoiceChip(state.theme == ThemeMode.Light, s.themeLight) { actions.setTheme(ThemeMode.Light) }
                    ChoiceChip(state.theme == ThemeMode.Dark, s.themeDark) { actions.setTheme(ThemeMode.Dark) }
                }
            }
        }
        item {
            SettingsSection(s.language) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(state.lang == Lang.System, s.langSystem) { actions.setLang(Lang.System) }
                    ChoiceChip(state.lang == Lang.English, "English") { actions.setLang(Lang.English) }
                    ChoiceChip(state.lang == Lang.Arabic, "العربية") { actions.setLang(Lang.Arabic) }
                }
            }
        }
        item {
            SettingsSection(s.about) {
                Fact(s.versionLabel, state.appVersion)
                if (state.privacyOptionsRequired) {
                    androidx.compose.material3.TextButton(onClick = { actions.showPrivacyOptions() }) { Text(s.adsPrivacy) }
                }
            }
        }
        item { DeveloperCard(s) }
    }
}

@Composable
private fun DeveloperCard(s: Strings) {
    SettingsSection(s.devTitle) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "K",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(s.devName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(s.devRole, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DeveloperIconLinks(MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun ChoiceChip(selected: Boolean, label: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
        shape = RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            labelColor = c.onSurfaceVariant,
            selectedContainerColor = c.primaryContainer,
            selectedLabelColor = c.primary,
        ),
        border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = c.outlineVariant,
            selectedBorderColor = c.primary,
        ),
    )
}

/**
 * Shown on the ready card when the file cannot go over the installed app. Android refuses a
 * different key and an older version alike, so the card says which one it is and warns that the
 * installed copy has to go, data included.
 */
@Composable
private fun ConflictNotice(d: PackageDetails, s: Strings) {
    val kind = d.conflict
    if (kind == ConflictKind.None) return
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.errorContainer).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Default.Warning, null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(s.conflictTitle, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
            Text(
                when (kind) {
                    ConflictKind.Signature -> s.conflictSignature
                    ConflictKind.Downgrade -> s.conflictDowngrade
                    else -> s.conflictBoth
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                s.conflictDataNote,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun VersionNote(d: PackageDetails, s: Strings) {
    val text = when (d.versionRelation) {
        VersionRelation.Older -> s.warnDowngrade
        VersionRelation.Same -> s.verSame
        VersionRelation.Newer -> s.verNewer
        else -> return
    }
    val warn = d.versionRelation == VersionRelation.Older
    Row(
        Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            if (warn) Icons.Default.Warning else Icons.Default.Check, null,
            tint = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The signature and the permission list in one compact card under the version card. Each row states
 * the result for this file and its Show button opens the detail inside the card, so neither block
 * sits expanded on the page.
 */
@Composable
private fun SignatureSummaryCard(d: PackageDetails, s: Strings) {
    val sig = d.signatures
    val known = sig.error.isNotEmpty() || sig.file.isNotEmpty()
    var sigOpen by rememberSaveable(d.packageName) { mutableStateOf(false) }
    var permOpen by rememberSaveable(d.packageName) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(vertical = 4.dp),
    ) {
        if (known) {
            val broken = sig.error.isNotEmpty()
            DetailRow(
                label = when {
                    broken -> s.sigErrorShort
                    sig.mismatch -> s.sigMismatchShort
                    else -> s.sigValid
                },
                warn = broken || sig.mismatch,
                open = sigOpen,
                s = s,
                onToggle = { sigOpen = !sigOpen },
            )
            if (sigOpen) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) { SignatureDetail(sig, s) }
            }
            androidx.compose.material3.HorizontalDivider(
                Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        DetailRow(
            label = "${s.permTitle} (${d.permissions.size})",
            warn = false,
            open = permOpen,
            s = s,
            onToggle = { permOpen = !permOpen },
        )
        if (permOpen) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { PermissionsDetail(d, s) }
        }
    }
}

/** One row of [SignatureSummaryCard]: what the row is about on the left, Show/Hide on the right. */
@Composable
private fun DetailRow(label: String, warn: Boolean, open: Boolean, s: Strings, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (warn) MaterialTheme.colorScheme.error else Color.Unspecified,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onToggle,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                if (open) s.hide else s.show,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SignatureDetail(sig: Signatures, s: Strings) {
    if (sig.error.isNotEmpty()) {
        Text(
            "${s.sigError} ${sig.error}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        return
    }
    Text(s.sigInFile, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    sig.file.forEach { CertificateLines(it, s) }
    if (sig.installed.isNotEmpty()) {
        Text(s.sigInstalled, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        sig.installed.forEach { c ->
            androidx.compose.material3.Text(
                c.sha256,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            if (sig.mismatch) s.sigMismatch else s.sigMatch,
            style = MaterialTheme.typography.bodySmall,
            color = if (sig.mismatch) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun CertificateLines(c: Certificate, s: Strings) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        androidx.compose.material3.Text(
            c.sha256,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "${s.sigSubject}: ${c.subject}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
        )
        if (c.issuer.isNotEmpty() && c.issuer != c.subject) {
            Text(
                "${s.sigIssuer}: ${c.issuer}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
        Text(
            "${s.sigValidUntil}: ${c.validUntil}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PermissionsDetail(d: PackageDetails, s: Strings) {
    if (d.permissions.isEmpty()) {
        Text(s.permNone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    d.permissions.forEach { p ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                p.label,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            if (p.dangerous) {
                Text(
                    s.permDangerous,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BatchCard(state: UiState, s: Strings, actions: Actions) {
    val done = state.batch.count { it.state == BatchState.Installed }
    BigCard {
        Text(s.batchTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(s.batchSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        if (state.batchRunning) {
            LinearProgressIndicator(
                progress = { state.batchProgress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
            )
            Spacer(Modifier.height(10.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            state.batch.forEachIndexed { i, item ->
                if (i > 0) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val icon = when (item.state) {
                        BatchState.Installed -> Icons.Default.Check
                        BatchState.Failed -> Icons.Default.Close
                        else -> Icons.Default.Info
                    }
                    RoundIcon(icon, 36)
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.label.ifEmpty { item.packageName.ifEmpty { s.invalidFile } },
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            listOf(item.versionName, item.message).filter { it.isNotEmpty() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Text(
                        batchLabel(item.state, s),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.state == BatchState.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        when {
            !state.canInstall -> {
                Text(s.allowTitle, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(s.allowBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Button(onClick = actions::allowInstalls, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) {
                    Text(s.allowButton, fontWeight = FontWeight.SemiBold)
                }
            }
            state.batchRunning -> {
                Text(
                    "$done / ${state.batch.size} ${s.batchInstalled}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = actions::cancelBatch, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)) {
                    Text(s.batchCancel)
                }
            }
            else -> {
                Button(onClick = actions::installBatch, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) {
                    Text(s.batchStart, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = actions::cancelBatch, modifier = Modifier.fillMaxWidth()) { Text(s.cancel) }
            }
        }
    }
}

private fun batchLabel(state: BatchState, s: Strings): String = when (state) {
    BatchState.Pending -> s.batchWaiting
    BatchState.Running -> s.batchRunningItem
    BatchState.Installed -> s.batchInstalled
    BatchState.Failed -> s.batchFailed
}
