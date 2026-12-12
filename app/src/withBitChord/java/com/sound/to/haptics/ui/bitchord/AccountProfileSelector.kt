package com.sound.to.haptics.ui.bitchord

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sound.to.haptics.bitchord.auth.GoogleAccountSession
import com.sound.to.haptics.bitchord.auth.YouTubeProfile
import com.sound.to.haptics.ui.apple.AppleAlert
import com.sound.to.haptics.ui.icons.SfIcons
import com.sound.to.haptics.ui.liquid.backdrop.drawBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.effects.blur
import com.sound.to.haptics.ui.liquid.backdrop.effects.colorControls

@Composable
fun AccountProfileSelector(
    accounts: List<GoogleAccountSession>,
    activeAccountId: String?,
    activeProfileId: String?,
    onSelect: (GoogleAccountSession, YouTubeProfile) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (GoogleAccountSession) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var managing by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<GoogleAccountSession?>(null) }
    BackHandler(onBack = onDismiss)
    val shape = MaterialTheme.shapes.extraLarge
    val surface = MaterialTheme.colorScheme.surface
    val dark = surface.luminance() < 0.5f
    com.sound.to.haptics.ui.apple.InOverlay {
    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = .48f))
            .clickable(onClick = onDismiss),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = shape,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 56.dp, start = 20.dp, end = 20.dp)
                .fillMaxWidth()
                .selectorMaterial(shape, dark)
                .border(
                    0.5.dp,
                    if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f),
                    shape,
                )
                .clickable(onClick = {}),
        ) {
            LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
                item { Text("Switch account", style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(20.dp, 18.dp, 20.dp, 8.dp)) }
                accounts.forEach { account ->
                item {
                    Text(account.email.ifBlank { account.name.ifBlank { "Accounts" } },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp, 12.dp, 20.dp, 4.dp))
                }
                items(account.profiles.size) { index ->
                    val profile = account.profiles[index]
                    ProfileRow(profile, account.accountId == activeAccountId && profile.profileId == activeProfileId,
                        managing, { onSelect(account, profile); onDismiss() }, { removing = account })
                }
                }
                item { SelectorAction(SfIcons.Add, "Add another account", onClick = onAddAccount) }
                item { SelectorAction(SfIcons.Close, if (managing) "Done" else "Manage accounts") { managing = !managing } }
            }
        }
    }
    }
    removing?.let { account ->
        AppleAlert(
            title = "Remove ${account.email.ifBlank { account.name.ifBlank { "this account" } }}?",
            message = "This account is signed out on this device. Its playlists and likes stay with the account, and you can add it again later.",
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = { removing = null; onRemoveAccount(account) },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun Modifier.selectorMaterial(shape: androidx.compose.ui.graphics.Shape, dark: Boolean): Modifier {
    if (!com.sound.to.haptics.ui.liquid.isLiquidGlassSupported() || !com.sound.to.haptics.ui.theme.LocalLiquidGlass.current) {
        return clip(shape).background(MaterialTheme.colorScheme.surface)
    }
    val wash = if (dark) Color.Black.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.40f)
    val base = if (dark) com.sound.to.haptics.ui.apple.MenuFrostDark.copy(alpha = com.sound.to.haptics.ui.apple.MENU_FROST_ALPHA) else Color(0xFFF2F2F7).copy(alpha = 0.55f)
    return drawBackdrop(
        backdrop = com.sound.to.haptics.ui.liquid.LocalAppBackdrop.current,
        shape = { shape },
        effects = {
            colorControls(saturation = 1.25f)
            blur(40.dp.toPx())
        },
        highlight = null,
        onDrawSurface = { drawRect(base); drawRect(wash) },
    )
}

@Composable private fun ProfileRow(profile: YouTubeProfile, selected: Boolean, managing: Boolean,
    onClick: () -> Unit, onRemove: () -> Unit) {
    val description = if (selected) "Selected account" else "Switch account"
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.RadioButton, onClick = if (managing) onRemove else onClick)
        .semantics { contentDescription = description }
        .padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (profile.avatar != null) AsyncImage(profile.avatar, null, Modifier.size(38.dp).clip(CircleShape), contentScale = ContentScale.Crop)
        else Icon(SfIcons.AccountPlaceholder, null, Modifier.size(38.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) {
            Text(profile.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(profile.handle.ifBlank { if (profile.isBrandAccount) "Brand account" else "Personal" },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected && !managing) Icon(Icons.Rounded.Check, "Selected account", tint = MaterialTheme.colorScheme.primary)
        if (managing) Box(
            Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                .clickable(role = Role.Button, onClick = onRemove)
                .semantics { contentDescription = "Remove account" },
            contentAlignment = Alignment.Center,
        ) { Icon(SfIcons.Close, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error) }
    }
}

@Composable private fun SelectorAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconSize: Dp = 24.dp,
    onClick: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(38.dp), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(iconSize)) }
        Spacer(Modifier.width(12.dp)); Text(label)
    }
}
