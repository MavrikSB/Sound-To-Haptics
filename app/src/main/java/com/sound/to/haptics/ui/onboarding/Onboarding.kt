package com.sound.to.haptics.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.sound.to.haptics.R
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.HapticEngine
import com.sound.to.haptics.settings.ThemeStyle
import com.sound.to.haptics.ui.MotorTuneRow
import com.sound.to.haptics.ui.apple.AppleCheckRow
import com.sound.to.haptics.ui.apple.AppleDivider
import com.sound.to.haptics.ui.apple.AppleGroup
import com.sound.to.haptics.ui.apple.ApplePillButton
import com.sound.to.haptics.ui.apple.AppleSlider
import com.sound.to.haptics.ui.apple.AppleToggleRow
import com.sound.to.haptics.ui.icons.SfIcons
import com.sound.to.haptics.ui.rememberMotorTune
import com.sound.to.haptics.ui.theme.GlassAccentRed
import kotlinx.coroutines.delay

private enum class Step { WELCOME, HAPTICS, CALIBRATE, LOOK, APPEARANCE, TINT, DONE }

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val settings by AppSettings.state.collectAsState()
    val glass = settings.themeStyle == ThemeStyle.LIQUID_GLASS
    val transient = settings.hapticEngine == HapticEngine.TRANSIENT
    val steps = remember(glass, transient) { Step.entries.filter { (it != Step.TINT || glass) && (it != Step.CALIBRATE || transient) } }
    val tune = rememberMotorTune()
    var index by rememberSaveable { mutableIntStateOf(0) }
    var forward by remember { mutableStateOf(true) }
    val step = steps[index.coerceIn(0, steps.lastIndex)]
    fun go(delta: Int) {
        forward = delta > 0
        index = (index + delta).coerceIn(0, steps.lastIndex)
    }
    val uncalibrated = step == Step.CALIBRATE && settings.motorHz <= 0f
    BackHandler(enabled = index > 0) { if (!tune.running) go(-1) }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        AuroraBackdrop(step.ordinal)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val dir = if (forward) 1 else -1
                    (slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)) { dir * it / 3 } + fadeIn(tween(320, delayMillis = 60))) togetherWith
                        (slideOutHorizontally(tween(260)) { -dir * it / 4 } + fadeOut(tween(180)))
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "onboardingStep",
            ) { current ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (current) {
                        Step.WELCOME -> Welcome()
                        Step.HAPTICS -> Haptics(settings.hapticEngine)
                        Step.CALIBRATE -> Calibrate(tune, settings.motorHz, settings.reduceMotion)
                        Step.LOOK -> Look(glass)
                        Step.APPEARANCE -> Appearance(settings.fullBleedArtwork, settings.animatedCover)
                        Step.TINT -> Tint(settings.glassTint)
                        Step.DONE -> Done()
                    }
                }
            }
            Dots(steps.size, index, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp))
            Row(
                Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (index > 0 && step != Step.DONE) {
                    if (uncalibrated && tune.failed) ApplePillButton("Skip", onClick = { go(1) }, filled = false, enabled = !tune.running, modifier = Modifier.weight(1f))
                    else ApplePillButton("Back", onClick = { go(-1) }, filled = false, enabled = !tune.running, modifier = Modifier.weight(1f))
                }
                ApplePillButton(
                    when (step) {
                        Step.WELCOME -> "Get Started"
                        Step.DONE -> "Start Listening"
                        Step.CALIBRATE -> if (tune.running) "Calibrating…" else if (!uncalibrated) "Continue" else if (tune.failed) "Try Again" else "Calibrate"
                        else -> "Continue"
                    },
                    onClick = {
                        when {
                            step == Step.DONE -> onDone()
                            uncalibrated -> tune.start()
                            else -> go(1)
                        }
                    },
                    enabled = !tune.running,
                    modifier = Modifier.weight(if (index > 0 && step != Step.DONE) 1.4f else 1f),
                )
            }
        }
    }
}

@Composable
private fun AuroraBackdrop(step: Int) {
    val shift by animateFloatAsState(step / 6f, spring(stiffness = Spring.StiffnessVeryLow), label = "aurora")
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = 0.55f }.background(
            Brush.radialGradient(
                listOf(GlassAccentRed.copy(alpha = 0.45f), Color(0xFF5E2B97).copy(alpha = 0.25f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(300f + 500f * shift, 200f + 300f * shift),
                radius = 1400f,
            ),
        ),
    )
}

@Composable
private fun rememberPop(damping: Float): Float {
    val scale = remember { androidx.compose.animation.core.Animatable(0.6f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = damping, stiffness = Spring.StiffnessLow)) }
    return scale.value
}

@Composable
private fun Dots(count: Int, selected: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == selected) 22.dp else 7.dp, spring(dampingRatio = 0.7f), label = "dot")
            val color by animateColorAsState(if (i == selected) GlassAccentRed else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f), label = "dotColor")
            Box(Modifier.height(7.dp).width(width).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun Staggered(order: Int, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(90L * order); shown = true }
    AnimatedVisibility(
        shown,
        enter = fadeIn(tween(420)) + slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)) { it / 3 },
    ) { content() }
}

@Composable
private fun ColumnScope.Heading(title: String, body: String) {
    Staggered(1) {
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(Modifier.height(10.dp))
    Staggered(2) {
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 23.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ColumnScope.Welcome() {
    val context = LocalContext.current
    val icon = remember { runCatching { context.packageManager.getApplicationIcon(context.packageName).toBitmap(384, 384).asImageBitmap() }.getOrNull() }
    Spacer(Modifier.weight(1f))
    Staggered(0) {
        val pulse = rememberPop(0.45f)
        Box(
            Modifier.size(112.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }.shadow(28.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp)),
        ) {
            if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
    Spacer(Modifier.height(28.dp))
    Heading("Welcome to\nSound To Haptics", "Feel your music. Every beat, kick and bassline turned into touch.")
    Spacer(Modifier.height(28.dp))
    Staggered(3) {
        Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Feature(SfIcons.Waves, "Haptics for any song", "Convert your own files, or stream with BitChord.")
            Feature(SfIcons.Notes, "Lyrics that move with you", "Word-by-word timing from many lyric sources.")
            Feature(SfIcons.Appearance, "Make it yours", "Pick a look now, change it any time in Settings.")
        }
    }
    Spacer(Modifier.weight(1f))
}

@Composable
private fun Feature(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onBackground)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ColumnScope.Haptics(engine: HapticEngine) {
    Spacer(Modifier.height(36.dp))
    Heading("Choose your haptics", "How the vibration should follow the music. You can change it later in Settings.")
    Spacer(Modifier.height(24.dp))
    Staggered(3) {
        AppleGroup(modifier = Modifier.widthIn(max = 520.dp)) {
            HapticEngine.entries.forEachIndexed { i, choice ->
                if (i > 0) AppleDivider(inset = 16.dp)
                AppleCheckRow(choice.label, engine == choice, onClick = { AppSettings.setHapticEngine(choice) }, subtitle = choice.description)
            }
        }
    }
}

@Composable
private fun ColumnScope.Calibrate(tune: MotorTuneRow, hz: Float, still: Boolean) {
    Spacer(Modifier.height(36.dp))
    Heading(
        if (tune.running) "Keep it still" else if (hz > 0f) "Calibrated" else "Calibrate your phone",
        when {
            tune.running -> "Your phone hums for 10 seconds while it learns its own motor."
            hz > 0f -> "Transient is now tuned to this phone."
            tune.failed -> tune.subtitle
            else -> "Put your phone on a bed or couch, then tap Calibrate. Don't touch it for 10 seconds."
        },
    )
    Spacer(Modifier.height(40.dp))
    Staggered(3) { RestingPhone(still || tune.running || hz > 0f, Modifier.widthIn(max = 400.dp).fillMaxWidth().aspectRatio(1.5f)) }
}

@Composable
private fun ColumnScope.Look(glass: Boolean) {
    Spacer(Modifier.height(36.dp))
    Heading("Choose your look", "Original uses solid surfaces. Liquid Glass bends and frosts what's behind it.")
    Spacer(Modifier.height(28.dp))
    Staggered(3) {
        Row(Modifier.widthIn(max = 480.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LookCard("Original", selected = !glass, Modifier.weight(1f), onClick = { AppSettings.setThemeStyle(ThemeStyle.STANDARD) }) { PhonePreview(R.drawable.onboarding_original) }
            LookCard("Liquid Glass", selected = glass, Modifier.weight(1f), onClick = { AppSettings.setThemeStyle(ThemeStyle.LIQUID_GLASS) }) { PhonePreview(R.drawable.onboarding_glass_clear, R.drawable.onboarding_glass_tinted, 0.5f) }
        }
    }
}

@Composable
private fun LookCard(title: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit, preview: @Composable () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1f else 0.94f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow), label = "lookScale")
    val ring by animateColorAsState(if (selected) GlassAccentRed else Color.Transparent, label = "lookRing")
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().border(3.dp, ring, RoundedCornerShape(22.dp)).padding(6.dp)) { preview() }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val fill by animateColorAsState(if (selected) GlassAccentRed else Color.Transparent, label = "radio")
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(fill).border(1.5.dp, if (selected) GlassAccentRed else MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (selected) Icon(SfIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp)) }
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
private fun PhonePreview(image: Int, overlay: Int? = null, overlayAlpha: Float = 0f) {
    Box(Modifier.fillMaxWidth().aspectRatio(0.45f).clip(RoundedCornerShape(18.dp)).background(Color.Black)) {
        Image(painterResource(image), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (overlay != null) {
            Image(painterResource(overlay), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = overlayAlpha })
        }
    }
}

@Composable
private fun ColumnScope.Appearance(fullCover: Boolean, animatedCover: Boolean) {
    Spacer(Modifier.height(36.dp))
    Heading("Set up the player", "How the artwork should look while a song plays.")
    Spacer(Modifier.height(24.dp))
    Staggered(3) {
        Box(Modifier.width(150.dp)) { Crossfade(fullCover, label = "cover") { PhonePreview(if (it) R.drawable.onboarding_player_full else R.drawable.onboarding_player_square) } }
    }
    Staggered(4) {
        AppleGroup(modifier = Modifier.widthIn(max = 520.dp)) {
            AppleToggleRow(
                title = "Full-screen cover art",
                subtitle = "Runs the cover to the edges of the player instead of a square sleeve",
                checked = fullCover,
                onCheckedChange = AppSettings::setFullBleedArtwork,
            )
            AppleDivider()
            AppleToggleRow(
                title = "Animated cover art",
                subtitle = "Plays the looping video some releases ship instead of a still sleeve",
                checked = animatedCover,
                onCheckedChange = AppSettings::setAnimatedCover,
            )
        }
    }
}

@Composable
private fun ColumnScope.Tint(tint: Float) {
    Spacer(Modifier.height(36.dp))
    Heading("Glass tint", "Clearer glass shows more of what's behind it. More tint makes text easier to read.")
    Spacer(Modifier.height(24.dp))
    Staggered(3) {
        Box(Modifier.width(150.dp)) { PhonePreview(R.drawable.onboarding_glass_clear, R.drawable.onboarding_glass_tinted, tint) }
    }
    Spacer(Modifier.height(24.dp))
    Staggered(4) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(tint * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Clear", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AppleSlider(tint, AppSettings::setGlassTint, Modifier.weight(1f))
                Text("Tinted", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ColumnScope.Done() {
    Spacer(Modifier.weight(1f))
    Staggered(0) {
        val pop = rememberPop(0.4f)
        Box(
            Modifier.size(96.dp).graphicsLayer { scaleX = pop; scaleY = pop }.clip(CircleShape).background(GlassAccentRed),
            contentAlignment = Alignment.Center,
        ) { Icon(SfIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp)) }
    }
    Spacer(Modifier.height(28.dp))
    Heading("You're all set", "Everything you picked can be changed later in Settings → Appearance.")
    Spacer(Modifier.weight(1f))
}
