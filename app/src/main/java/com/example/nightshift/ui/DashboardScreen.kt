package com.example.nightshift.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.nightshift.data.DimmerConfig
import com.example.nightshift.ui.theme.NightShiftTheme
import com.example.nightshift.util.ColorCodeParser
import com.example.nightshift.util.OverlayPermissionHelper
import kotlin.math.roundToInt

/**
 * Color preset data class for RGB quick filters.
 */
data class PresetColor(
    val name: String,
    val red: Int,
    val green: Int,
    val blue: Int,
    val displayColor: Color,
)

val ColorPresets = listOf(
    PresetColor("Warm Amber", 255, 191, 0, Color(0xFFFFBF00)),
    PresetColor("Deep Red", 255, 50, 50, Color(0xFFFF3232)),
    PresetColor("Candlelight", 255, 147, 41, Color(0xFFFF9329)),
    PresetColor("Classic Dark", 0, 0, 0, Color(0xFF1E1E1E))
)

@Composable
fun DashboardScreen(
    viewModel: DimmerViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    DashboardContent(
        uiState = uiState,
        onServiceEnabledChange = { enabled ->
            if (enabled && ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            viewModel.setServiceEnabled(enabled)
        },
        onIntensityChange = { viewModel.updateIntensity(it) },
        onRgbChange = { r, g, b -> viewModel.updateRgb(r, g, b) },
        onAutoNightModeChange = { viewModel.setAutoNightModeEnabled(it) },
        onNightModeMultiplierChange = { viewModel.updateNightModeMultiplier(it) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    uiState: DimmerConfig,
    onServiceEnabledChange: (Boolean) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onRgbChange: (Int, Int, Int) -> Unit,
    onAutoNightModeChange: (Boolean) -> Unit,
    onNightModeMultiplierChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasOverlayPermission by remember {
        mutableStateOf(OverlayPermissionHelper.hasPermission(context))
    }
    var isAccessibilityEnabled by remember {
        mutableStateOf(OverlayPermissionHelper.isAccessibilityServiceEnabled(context))
    }
    val canDimScreen = hasOverlayPermission || isAccessibilityEnabled

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = OverlayPermissionHelper.hasPermission(context)
                isAccessibilityEnabled = OverlayPermissionHelper.isAccessibilityServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightlightRound,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Night Shift Dimmer",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // 1. Permission Alert Card (when neither overlay nor accessibility is enabled)
            AnimatedVisibility(
                visible = !canDimScreen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                PermissionAlertCard(
                    onGrantClick = {
                        OverlayPermissionHelper.requestOverlayPermission(context)
                    }
                )
            }

            // 1b. Trusted Accessibility Overlay Card (prevents blocking 2FA/protected dialogs)
            AnimatedVisibility(
                visible = !isAccessibilityEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                TrustedOverlayAlertCard(
                    onEnableClick = {
                        OverlayPermissionHelper.requestAccessibilityPermission(context)
                    }
                )
            }

            // 2. Service Master Switch Card
            ServiceMasterSwitchCard(
                isServiceEnabled = uiState.isServiceEnabled,
                isOverlayActive = uiState.isOverlayActive,
                hasOverlayPermission = canDimScreen,
                onServiceEnabledChange = onServiceEnabledChange
            )

            // 3. Intensity Slider Card
            IntensitySliderCard(
                intensity = uiState.intensity,
                effectiveIntensity = uiState.effectiveIntensity,
                isAutoNightModeActive = uiState.isAutoNightModeEnabled && uiState.isSystemNightModeActive,
                onIntensityChange = onIntensityChange
            )

            // 4. RGB Color Filter Section
            RgbColorFilterCard(
                red = uiState.red,
                green = uiState.green,
                blue = uiState.blue,
                effectiveIntensity = uiState.effectiveIntensity,
                onRgbChange = onRgbChange
            )

            // 5. System Night Mode Auto-Trigger Section
            NightModeAutoTriggerCard(
                isAutoNightModeEnabled = uiState.isAutoNightModeEnabled,
                isSystemNightModeActive = uiState.isSystemNightModeActive,
                nightModeMultiplier = uiState.nightModeMultiplier,
                onAutoNightModeChange = onAutoNightModeChange,
                onMultiplierChange = onNightModeMultiplierChange
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * 1. Permission Alert Card
 */
@Composable
fun PermissionAlertCard(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Permission Warning",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Overlay Permission Required",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "SYSTEM_ALERT_WINDOW",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
                    )
                }
            }

            Text(
                text = "Night Shift needs permission to display over other apps in order to apply screen dimming and eye-care color filters.",
                style = MaterialTheme.typography.bodyMedium
            )

            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Grant Overlay Permission",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * 1b. Trusted Accessibility Overlay Card
 */
@Composable
fun TrustedOverlayAlertCard(
    onEnableClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = "Trusted Overlay",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Enable Trusted Overlay",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Accessibility Service (Recommended)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                    )
                }
            }

            Text(
                text = "Standard overlays can block taps on security-sensitive dialogs (like GitHub 2FA approvals or permission prompts). Enable Night shift in Accessibility settings to dim without blocking touches.",
                style = MaterialTheme.typography.bodyMedium
            )

            Button(
                onClick = onEnableClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Open Accessibility Settings",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * 2. Service Master Switch Card
 */
@Composable
fun ServiceMasterSwitchCard(
    isServiceEnabled: Boolean,
    isOverlayActive: Boolean,
    onServiceEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hasOverlayPermission: Boolean = true,
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isServiceEnabled) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isServiceEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        tint = if (isServiceEnabled) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = "Screen Dimmer Service",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isServiceEnabled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = when {
                            !hasOverlayPermission -> "Grant overlay permission above to enable"
                            isServiceEnabled -> "Service Active & Dimming Screen"
                            isOverlayActive -> "Active via Auto Night Mode"
                            else -> "Service Disabled"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isServiceEnabled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = isServiceEnabled,
                onCheckedChange = onServiceEnabledChange,
                enabled = hasOverlayPermission || isServiceEnabled,
                modifier = Modifier.semantics {
                    contentDescription = "Toggle Screen Dimmer Service"
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}

/**
 * 3. Intensity Slider Card
 */
@Composable
fun IntensitySliderCard(
    intensity: Float,
    effectiveIntensity: Float,
    isAutoNightModeActive: Boolean,
    onIntensityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Opacity,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Dimming Intensity",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${(intensity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            if (isAutoNightModeActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Night Mode Ramped Intensity: ${(effectiveIntensity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Slider(
                value = intensity.coerceIn(0.0f, 0.8f),
                onValueChange = onIntensityChange,
                valueRange = 0.0f..0.8f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "0% (Clear)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "40%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "80% (Max Dim)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 4. RGB Color Filter Section Card
 */
@Composable
fun RgbColorFilterCard(
    red: Int,
    green: Int,
    blue: Int,
    effectiveIntensity: Float,
    onRgbChange: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedHex = remember(red, green, blue) {
        ColorCodeParser.formatHex(red, green, blue)
    }
    var colorCodeInput by remember(formattedHex) { mutableStateOf(formattedHex) }
    var isCodeInvalid by remember(formattedHex) { mutableStateOf(false) }

    OutlinedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ColorLens,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RGB Color Tint Filter",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Live Color Swatch / Preview Box
            ColorPreviewBox(
                red = red,
                green = green,
                blue = blue,
                effectiveIntensity = effectiveIntensity
            )

            // Direct Hex / RGB Code Input
            OutlinedTextField(
                value = colorCodeInput,
                onValueChange = { rawInput ->
                    colorCodeInput = rawInput
                    val parsed = ColorCodeParser.parseColorCode(rawInput)
                    if (parsed != null) {
                        isCodeInvalid = false
                        onRgbChange(parsed.first, parsed.second, parsed.third)
                    } else {
                        isCodeInvalid = rawInput.isNotBlank()
                    }
                },
                label = { Text("Color Code (Hex or R, G, B)") },
                placeholder = { Text("#FFBF00 or 255, 191, 0") },
                isError = isCodeInvalid,
                supportingText = if (isCodeInvalid) {
                    { Text("Use #RRGGBB (e.g. #FFBF00) or R, G, B (0-255)") }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Preset Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Presets",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ColorPresets.forEach { (name, presetRed, presetGreen, presetBlue, displayColor) ->
                        val isSelected = (red == presetRed) && (green == presetGreen) && (blue == presetBlue)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onRgbChange(presetRed, presetGreen, presetBlue) },
                            label = { Text(name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(displayColor)
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // RGB Sliders + Numeric Text fields
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RgbChannelInput(
                    label = "Red",
                    color = Color(0xFFE53935),
                    value = red,
                    onValueChange = { newRed -> onRgbChange(newRed, green, blue) }
                )

                RgbChannelInput(
                    label = "Green",
                    color = Color(0xFF43A047),
                    value = green,
                    onValueChange = { newGreen -> onRgbChange(red, newGreen, blue) }
                )

                RgbChannelInput(
                    label = "Blue",
                    color = Color(0xFF1E88E5),
                    value = blue,
                    onValueChange = { newBlue -> onRgbChange(red, green, newBlue) }
                )
            }
        }
    }
}

/**
 * Live Color Swatch / Preview box showing selected RGB tint blended with current intensity.
 */
@Composable
fun ColorPreviewBox(
    red: Int,
    green: Int,
    blue: Int,
    effectiveIntensity: Float,
    modifier: Modifier = Modifier
) {
    val pureColor = Color(red, green, blue)
    val blendedTint = pureColor.copy(alpha = effectiveIntensity.coerceIn(0.0f, 0.8f))
    val baseSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val compositedColor = blendedTint.compositeOver(baseSurface)
    val textColor = if (compositedColor.luminance() > 0.35f) Color.Black else Color.White

    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val hexString = String.format(locale, "#%02X%02X%02X", red, green, blue)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 90.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(compositedColor)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live Tint Preview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Text(
                    text = "RGB($red, $green, $blue) • Opacity ${(effectiveIntensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                color = pureColor,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
            ) {
                Text(
                    text = hexString,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (pureColor.luminance() > 0.35f) Color.Black else Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Individual RGB channel control with slider and numeric text field input.
 */
@Composable
fun RgbChannelInput(
    label: String,
    color: Color,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var textValue by remember(value) { mutableStateOf(value.toString()) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Channel color indicator & label
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.width(64.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Slider for 0 to 255
        Slider(
            value = value.toFloat(),
            onValueChange = { floatVal ->
                val intVal = floatVal.roundToInt().coerceIn(0, 255)
                textValue = intVal.toString()
                onValueChange(intVal)
            },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ),
            modifier = Modifier.weight(1f)
        )

        // Numeric text field for 0 to 255
        OutlinedTextField(
            value = textValue,
            onValueChange = { input ->
                val filtered = input.filter { it.isDigit() }.take(3)
                textValue = filtered
                val parsed = filtered.toIntOrNull()
                if (parsed != null) {
                    onValueChange(parsed.coerceIn(0, 255))
                } else if (filtered.isEmpty()) {
                    onValueChange(0)
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .width(64.dp)
                .height(52.dp)
        )
    }
}

/**
 * 5. System Night Mode Auto-Trigger Section
 */
@Composable
fun NightModeAutoTriggerCard(
    isAutoNightModeEnabled: Boolean,
    isSystemNightModeActive: Boolean,
    nightModeMultiplier: Float,
    onAutoNightModeChange: (Boolean) -> Unit,
    onMultiplierChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Auto-Trigger on System Night Mode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Auto-Ramp when Dark Theme turns on",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = isAutoNightModeEnabled,
                    onCheckedChange = onAutoNightModeChange,
                    modifier = Modifier.semantics {
                        contentDescription = "Toggle Auto Night Mode"
                    },
                )
            }

            // Real-time System Night Mode Indicator
            Surface(
                color = if (isSystemNightModeActive) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isSystemNightModeActive) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = null,
                        tint = if (isSystemNightModeActive) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isSystemNightModeActive) "System Night Mode: ACTIVE" else "System Night Mode: INACTIVE",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSystemNightModeActive) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = if (isSystemNightModeActive) {
                                "Dark theme detected on device"
                            } else {
                                "Light theme active on device"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSystemNightModeActive) {
                                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            }
                        )
                    }
                }
            }

            // Night Mode Ramp Multiplier Slider
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Night Mode Ramp Multiplier",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${String.format(locale, "%.2f", nightModeMultiplier)}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "Intensity boost factor applied automatically when device switches to Night Mode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Slider(
                    value = nightModeMultiplier.coerceIn(1.0f, 2.0f),
                    onValueChange = onMultiplierChange,
                    valueRange = 1.0f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.tertiary,
                        activeTrackColor = MaterialTheme.colorScheme.tertiary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "1.0x (No Boost)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "1.5x",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "2.0x (Double)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Previews
@Preview(name = "Dashboard Light Mode", showBackground = true)
@Composable
fun DashboardContentPreviewLight() {
    NightShiftTheme(darkTheme = false) {
        DashboardContent(
            uiState = DimmerConfig(
                intensity = 0.35f,
                red = 255,
                green = 191,
                blue = 0,
                isServiceEnabled = true,
                isAutoNightModeEnabled = true,
                nightModeMultiplier = 1.25f,
                isSystemNightModeActive = true
            ),
            onServiceEnabledChange = {},
            onIntensityChange = {},
            onRgbChange = { _, _, _ -> },
            onAutoNightModeChange = {},
            onNightModeMultiplierChange = {}
        )
    }
}

@Preview(name = "Dashboard Dark Mode", showBackground = true)
@Composable
fun DashboardContentPreviewDark() {
    NightShiftTheme(darkTheme = true) {
        DashboardContent(
            uiState = DimmerConfig(
                intensity = 0.40f,
                red = 255,
                green = 50,
                blue = 50,
                isServiceEnabled = false,
                isAutoNightModeEnabled = true,
                nightModeMultiplier = 1.5f,
                isSystemNightModeActive = false
            ),
            onServiceEnabledChange = {},
            onIntensityChange = {},
            onRgbChange = { _, _, _ -> },
            onAutoNightModeChange = {},
            onNightModeMultiplierChange = {}
        )
    }
}
