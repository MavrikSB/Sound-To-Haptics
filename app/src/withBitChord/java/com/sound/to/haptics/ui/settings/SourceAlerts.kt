package com.sound.to.haptics.ui.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sound.to.haptics.bitchord.data.proxy.ProxyConfig
import com.sound.to.haptics.bitchord.data.proxy.ProxyMode
import com.sound.to.haptics.bitchord.data.proxy.ProxyProtocol
import com.sound.to.haptics.bitchord.data.proxy.ProxySettings
import com.sound.to.haptics.bitchord.data.proxy.ProxyTester
import com.sound.to.haptics.bitchord.data.proxy.ProxyValidationError
import com.sound.to.haptics.bitchord.data.proxy.SourceProxy
import com.sound.to.haptics.bitchord.data.proxy.isValidProxyHost
import com.sound.to.haptics.bitchord.data.sources.SourceConfig
import com.sound.to.haptics.bitchord.data.sources.SourceKind
import com.sound.to.haptics.bitchord.data.sources.SourceRegistry
import com.sound.to.haptics.bitchord.data.sources.addon.AddonClient
import com.sound.to.haptics.ui.apple.AlertAction
import com.sound.to.haptics.ui.apple.AlertRule
import com.sound.to.haptics.ui.apple.AlertShell
import com.sound.to.haptics.ui.apple.AppleSwitch
import com.sound.to.haptics.ui.icons.SfIcons
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal data class EditorField(
    val value: String,
    val onChange: (String) -> Unit,
    val placeholder: String,
    val keyboardType: KeyboardType = KeyboardType.Text,
    val isPassword: Boolean = false,
)

@Composable
internal fun ServerEditorAlert(
    title: String,
    description: String,
    fields: List<EditorField>,
    status: String?,
    statusIsGood: Boolean,
    testing: Boolean,
    canSubmit: Boolean,
    onTest: () -> Unit,
    onSave: () -> Unit,
    removeLabel: String? = null,
    onRemove: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    AlertShell(onDismiss = onDismiss) { close ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AlertTitle(title)
            Text(
                text = status ?: description,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                color = statusColor(status != null, statusIsGood),
                textAlign = TextAlign.Center,
            )
            fields.forEachIndexed { index, field ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                PillTextField(
                    value = field.value,
                    onValueChange = field.onChange,
                    placeholder = field.placeholder,
                    enabled = !testing,
                    isPassword = field.isPassword,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = field.keyboardType,
                        imeAction = if (index == fields.lastIndex) ImeAction.Done else ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(onDone = { if (canSubmit && !testing) onSave() }),
                )
            }
        }
        AlertRule()
        AlertAction(if (testing) "Testing…" else "Test", emphasised = false, onClick = onTest, enabled = canSubmit && !testing)
        AlertRule()
        AlertAction("Save", emphasised = true, onClick = onSave, enabled = canSubmit && !testing)
        if (onRemove != null && removeLabel != null) {
            AlertRule()
            AlertAction(removeLabel, emphasised = false, destructive = true, onClick = { close(onRemove) }, enabled = !testing)
        }
        AlertRule()
        AlertAction("Cancel", emphasised = false, onClick = { close(onDismiss) }, enabled = !testing)
    }
}

@Composable
internal fun <T> ChoiceAlert(
    title: String,
    message: String?,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    detail: (T) -> String? = { null },
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertShell(onDismiss = onDismiss) { close ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AlertTitle(title)
            if (message != null) {
                Text(
                    text = message,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }
        options.forEach { option ->
            AlertRule()
            ChoiceRow(label(option), detail(option), option == selected) { close { onSelect(option) } }
        }
        AlertRule()
        AlertAction("Cancel", emphasised = false, onClick = { close(onDismiss) })
    }
}

@Composable
private fun ChoiceRow(label: String, detail: String?, checked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .background(if (pressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f) else Color.Transparent)
            .clickable(indication = null, interactionSource = interaction, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = MaterialTheme.colorScheme.onSurface)
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 15.sp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        if (checked) {
            Icon(SfIcons.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
internal fun ProxySettingsRow() {
    val proxy by ProxySettings.config.collectAsState()
    var editing by remember { mutableStateOf(false) }
    SettingsRow(
        icon = SfIcons.Dns,
        title = "Proxy",
        subtitle = when {
            !proxy.enabled -> "Off - using a direct connection"
            proxy.host.isBlank() || proxy.port == 0 -> "Enabled, but no endpoint is set"
            else -> "${proxy.protocol.name} · ${if (proxy.host.contains(':')) "[${proxy.host}]" else proxy.host}:${proxy.port}"
        },
        value = if (proxy.enabled) "On" else "Off",
        onClick = { editing = true },
    )
    if (editing) GlobalProxyEditorAlert(onDismiss = { editing = false })
}

@Composable
internal fun GlobalProxyEditorAlert(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(GlobalProxyDraft.from(ProxySettings.config.value)) }
    var testing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<ProxyStatus?>(null) }
    val validation = draft.validationError()
    val canSave = !testing && validation == null
    val canTest = canSave && draft.enabled
    AlertShell(onDismiss = onDismiss) { close ->
        ProxyAlertBody(title = "Proxy", description = "Route the app through an HTTP, HTTPS or SOCKS5 proxy.", status = status) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Use a proxy", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Send the app's network requests through the proxy below.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                AppleSwitch(draft.enabled, { draft = draft.copy(enabled = it); status = null })
            }
            Spacer(Modifier.height(12.dp))
            ProxyEndpointFields(
                protocol = draft.protocol,
                onProtocol = { draft = draft.copy(protocol = it); status = null },
                host = draft.host,
                onHost = { draft = draft.copy(host = it); status = null },
                port = draft.port,
                onPort = { draft = draft.copy(port = it.filter(Char::isDigit)); status = null },
                username = draft.username,
                onUsername = { draft = draft.copy(username = it); status = null },
                password = draft.password,
                onPassword = { draft = draft.copy(password = it); status = null },
                enabled = !testing,
            )
            ProxyNotes(draft.protocol, validation)
        }
        AlertRule()
        AlertAction(
            label = if (testing) "Testing..." else "Test connection",
            emphasised = false,
            enabled = canTest,
            onClick = {
                testing = true
                status = null
                scope.launch {
                    val result = ProxyTester.test(draft.toConfig())
                    testing = false
                    status = result.toStatus()
                }
            },
        )
        AlertRule()
        AlertAction("Save", emphasised = true, enabled = canSave, onClick = { ProxySettings.set(draft.toConfig()); close(onDismiss) })
        AlertRule()
        AlertAction("Reset", emphasised = false, enabled = !testing, onClick = { draft = GlobalProxyDraft(); status = null })
        AlertRule()
        AlertAction("Cancel", emphasised = false, enabled = !testing, onClick = { close(onDismiss) })
    }
}

@Composable
internal fun SourceProxyEditorAlert(config: SourceConfig, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var draft by remember(config.id) { mutableStateOf(SourceProxyDraft.from(config.proxy)) }
    var testing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<ProxyStatus?>(null) }
    val validation = draft.validationError()
    val canSave = !testing && validation == null
    AlertShell(onDismiss = onDismiss) { close ->
        ProxyAlertBody(title = "Proxy", description = config.displayName, status = status) {
            FieldLabel("Mode")
            PillSegmentedControl(
                options = ProxyMode.entries.map(::modeLabel),
                selectedIndex = draft.mode.ordinal,
                onSelect = { draft = draft.copy(mode = ProxyMode.entries[it]); status = null },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                modeDetail(draft.mode),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (draft.mode == ProxyMode.CUSTOM) {
                Spacer(Modifier.height(12.dp))
                ProxyEndpointFields(
                    protocol = draft.protocol,
                    onProtocol = { draft = draft.copy(protocol = it); status = null },
                    host = draft.host,
                    onHost = { draft = draft.copy(host = it); status = null },
                    port = draft.port,
                    onPort = { draft = draft.copy(port = it.filter(Char::isDigit)); status = null },
                    username = draft.username,
                    onUsername = { draft = draft.copy(username = it); status = null },
                    password = draft.password,
                    onPassword = { draft = draft.copy(password = it); status = null },
                    enabled = !testing,
                )
                ProxyNotes(draft.protocol, validation)
            }
        }
        AlertRule()
        AlertAction(
            label = if (testing) "Testing..." else "Test this source's proxy",
            emphasised = false,
            enabled = canSave,
            onClick = {
                testing = true
                status = null
                val target = testTarget(config)
                scope.launch {
                    val result = when (draft.mode) {
                        ProxyMode.INHERIT -> ProxyTester.test(ProxySettings.config.value.takeIf { it.enabled }, target)
                        ProxyMode.DIRECT -> ProxyTester.test(null, target)
                        ProxyMode.CUSTOM -> ProxyTester.test(draft.toSourceProxy().customConfig(), target)
                    }
                    testing = false
                    status = result.toStatus()
                }
            },
        )
        AlertRule()
        AlertAction(
            label = "Save",
            emphasised = true,
            enabled = canSave,
            onClick = {
                SourceRegistry.config(config.id)?.let { SourceRegistry.update(it.copy(proxy = draft.toSourceProxy())) }
                close(onDismiss)
            },
        )
        AlertRule()
        AlertAction("Reset", emphasised = false, enabled = !testing, onClick = { draft = SourceProxyDraft(); status = null })
        AlertRule()
        AlertAction("Cancel", emphasised = false, enabled = !testing, onClick = { close(onDismiss) })
    }
}

private data class ProxyStatus(val message: String, val good: Boolean)

private data class GlobalProxyDraft(
    val enabled: Boolean = false,
    val protocol: ProxyProtocol = ProxyProtocol.HTTP,
    val host: String = "",
    val port: String = "",
    val username: String = "",
    val password: String = "",
) {
    fun toConfig() = ProxyConfig(enabled, protocol, host.trim(), port.toIntOrNull() ?: 0, username.trim(), password)

    fun validationError(): ProxyValidationError? = if (enabled) endpointError(host, port) else null

    companion object {
        fun from(config: ProxyConfig) = GlobalProxyDraft(
            config.enabled,
            config.protocol,
            config.host,
            config.port.takeIf { it != 0 }?.toString().orEmpty(),
            config.username,
            config.password,
        )
    }
}

private data class SourceProxyDraft(
    val mode: ProxyMode = ProxyMode.INHERIT,
    val protocol: ProxyProtocol = ProxyProtocol.HTTP,
    val host: String = "",
    val port: String = "",
    val username: String = "",
    val password: String = "",
) {
    fun toSourceProxy() = SourceProxy(mode, protocol, host.trim(), port.toIntOrNull() ?: 0, username.trim(), password)

    fun validationError(): ProxyValidationError? = if (mode == ProxyMode.CUSTOM) endpointError(host, port) else null

    companion object {
        fun from(proxy: SourceProxy) = SourceProxyDraft(
            proxy.mode,
            proxy.protocol,
            proxy.host,
            proxy.port.takeIf { it != 0 }?.toString().orEmpty(),
            proxy.username,
            proxy.password,
        )
    }
}

private fun endpointError(host: String, port: String): ProxyValidationError? {
    if (host.isBlank()) return ProxyValidationError.HOST_REQUIRED
    if (!isValidProxyHost(host)) return ProxyValidationError.HOST_INVALID
    if (port.isBlank()) return ProxyValidationError.PORT_REQUIRED
    val number = port.toIntOrNull() ?: return ProxyValidationError.PORT_INVALID
    return if (number in 1..65535) null else ProxyValidationError.PORT_INVALID
}

@Composable
private fun ProxyAlertBody(title: String, description: String, status: ProxyStatus?, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AlertTitle(title)
        Text(
            text = status?.message ?: description,
            modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = statusColor(status != null, status?.good == true),
            textAlign = TextAlign.Center,
        )
        Column(Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState())) { content() }
    }
}

@Composable
private fun ProxyNotes(protocol: ProxyProtocol, validation: ProxyValidationError?) {
    if (protocol == ProxyProtocol.HTTPS) {
        Spacer(Modifier.height(10.dp))
        Text(
            "Android cannot open a TLS connection to the proxy itself. Use HTTP for HTTPS destinations; they are tunnelled with CONNECT.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (validation != null) {
        Spacer(Modifier.height(10.dp))
        Text(validationText(validation), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun ProxyEndpointFields(
    protocol: ProxyProtocol,
    onProtocol: (ProxyProtocol) -> Unit,
    host: String,
    onHost: (String) -> Unit,
    port: String,
    onPort: (String) -> Unit,
    username: String,
    onUsername: (String) -> Unit,
    password: String,
    onPassword: (String) -> Unit,
    enabled: Boolean,
) {
    FieldLabel("Protocol")
    PillSegmentedControl(
        options = ProxyProtocol.entries.map { it.name },
        selectedIndex = protocol.ordinal,
        onSelect = { onProtocol(ProxyProtocol.entries[it]) },
    )
    Spacer(Modifier.height(10.dp))
    ProxyField("Host", host, "proxy.example.com or 192.0.2.10", enabled, onChange = onHost)
    Spacer(Modifier.height(8.dp))
    ProxyField("Port", port, "8080", enabled, KeyboardType.Number, onChange = onPort)
    Spacer(Modifier.height(8.dp))
    ProxyField("Username (optional)", username, "Username (optional)", enabled, onChange = onUsername)
    Spacer(Modifier.height(8.dp))
    ProxyField("Password (optional)", password, "Password (optional)", enabled, isPassword = true, onChange = onPassword)
    Spacer(Modifier.height(6.dp))
    Text(
        "Only if the proxy asks for them. The password is stored encrypted on this device.",
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ProxyField(
    label: String,
    value: String,
    placeholder: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    onChange: (String) -> Unit,
) {
    FieldLabel(label)
    PillTextField(
        value = value,
        onValueChange = onChange,
        placeholder = placeholder,
        enabled = enabled,
        isPassword = isPassword,
        keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType, imeAction = ImeAction.Next),
    )
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.W600),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun AlertTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun statusColor(hasStatus: Boolean, good: Boolean): Color = when {
    !hasStatus -> MaterialTheme.colorScheme.onSurface
    good -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.error
}

@Composable
internal fun PillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(11.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                placeholder,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PillSegmentedControl(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    if (options.isEmpty()) return
    val density = LocalDensity.current
    val style = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val track = Color(0xFF767680).copy(alpha = if (light) 0.12f else 0.24f)
    val pill = if (light) Color.White else Color(0xFF636366)
    val labelColor = if (light) Color.Black else Color.White
    val selected = selectedIndex.takeIf { it in options.indices }
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(track)) {
        val inset = with(density) { 4.dp.toPx() }
        val labelPadding = with(density) { 18.dp.toPx() }
        val viewport = constraints.maxWidth.toFloat()
        val room = viewport - inset * 2f
        val natural = remember(options, style, density) {
            options.map { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width + labelPadding * 2f }
        }
        val needed = natural.sum()
        val scrolls = needed > room
        val widths = when {
            scrolls -> natural
            natural.max() * options.size <= room -> List(options.size) { room / options.size }
            else -> natural.map { it + (room - needed) / options.size }
        }
        val starts = widths.runningFold(inset) { start, width -> start + width }
        val contentWidth = if (scrolls) needed + inset * 2f else viewport
        val motion = spring<Float>(0.8f, Spring.StiffnessMediumLow)
        val pillStart by animateFloatAsState(selected?.let(starts::get) ?: 0f, motion, label = "segmentStart")
        val pillWidth by animateFloatAsState(selected?.let(widths::get) ?: 0f, motion, label = "segmentWidth")
        Box(Modifier.fillMaxWidth().then(if (scrolls) Modifier.horizontalScroll(rememberScrollState()) else Modifier)) {
            Box(Modifier.width(with(density) { contentWidth.toDp() }).padding(vertical = 4.dp)) {
                if (selected != null) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(Constraints.fixed(pillWidth.roundToInt().coerceAtLeast(0), constraints.maxHeight))
                                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(pillStart.roundToInt(), 0) }
                            }
                            .clip(RoundedCornerShape(50))
                            .background(pill),
                    )
                }
                options.forEachIndexed { index, label ->
                    Box(
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(constraints)
                                layout(placeable.width, placeable.height) { placeable.place(IntOffset(starts[index].roundToInt(), 0)) }
                            }
                            .width(with(density) { widths[index].toDp() })
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (index != selected) onSelect(index) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = style, color = labelColor, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

private fun modeLabel(mode: ProxyMode): String = when (mode) {
    ProxyMode.INHERIT -> "Use app proxy"
    ProxyMode.DIRECT -> "Direct connection"
    ProxyMode.CUSTOM -> "Custom proxy"
}

private fun modeDetail(mode: ProxyMode): String = when (mode) {
    ProxyMode.INHERIT -> "Follow the app-wide Network setting."
    ProxyMode.DIRECT -> "Always connect without a proxy, even when one is enabled."
    ProxyMode.CUSTOM -> "Use a different proxy for this source only."
}

internal fun proxySummary(proxy: SourceProxy): String = when (proxy.mode) {
    ProxyMode.INHERIT -> "Using the app proxy"
    ProxyMode.DIRECT -> "Direct connection"
    ProxyMode.CUSTOM ->
        if (proxy.host.isBlank() || proxy.port == 0) "Enabled, but no endpoint is set" else "${proxy.protocol.name} - ${proxy.host}:${proxy.port}"
}

private fun validationText(error: ProxyValidationError): String = when (error) {
    ProxyValidationError.HOST_REQUIRED -> "Enter the proxy host."
    ProxyValidationError.HOST_INVALID -> "Enter a valid hostname or IP address."
    ProxyValidationError.PORT_REQUIRED -> "Enter the proxy port."
    ProxyValidationError.PORT_INVALID -> "Enter a port between 1 and 65535."
}

private fun Result<Unit>.toStatus(): ProxyStatus = fold(
    onSuccess = { ProxyStatus("Connected.", good = true) },
    onFailure = { error ->
        val message = error.message.orEmpty()
        val text = if (message.contains("authentication", ignoreCase = true) || message.contains("407")) {
            "The proxy rejected the username or password."
        } else {
            "Could not connect: ${message.ifBlank { "The proxy could not be reached." }}"
        }
        ProxyStatus(text, good = false)
    },
)

private fun testTarget(config: SourceConfig): String {
    if (config.baseUrl.isBlank()) return ProxyTester.DEFAULT_TEST_URL
    return if (config.kind == SourceKind.ADDON) AddonClient.manifestUrl(AddonClient.normalizeBase(config.baseUrl)) else config.baseUrl
}
