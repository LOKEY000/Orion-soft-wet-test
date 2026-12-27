package com.orion.emu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orion.emu.BuildConfig
import com.orion.emu.i18n.Text

private fun featureIcon(target: FeatureTarget): ImageVector = when (target) {
    FeatureTarget.MLD3D -> Icons.Cube
    FeatureTarget.SOFT_AND_WET -> Icons.Palette
    FeatureTarget.BACKUP_ZIP -> Icons.Save
    FeatureTarget.RECORDING -> Icons.Film
}

/**
 * Quiet top-bar sparkle button with an accent/star indicator. Appears only while the user still has
 * unchecked features in the current release and disappears permanently once checked out or dismissed.
 */
@Composable
fun WhatsNewButton(
    remainingCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val badgeColor = when {
        SoftWetLook -> SoftWetGold
        ExpressiveLook -> MaterialTheme.colorScheme.primary
        else -> Amber
    }
    Box(modifier.size(40.dp)) {
        RoundButton(
            icon = Icons.Sparkle,
            label = "What's new ($remainingCount remaining)",
            tint = badgeColor,
            onClick = onClick,
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp, end = 2.dp)
                .size(if (SoftWetLook) 12.dp else 9.dp)
                .clip(CircleShape)
                .background(Night.copy(alpha = 0.92f))
                .padding(1.5.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (SoftWetLook) {
                SoftWetStarMark(Modifier.fillMaxSize())
            } else {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(badgeColor))
            }
        }
    }
}

/**
 * Sleek theme-adaptive bottom sheet listing new features in this build with expandable
 * "How it works" explanations and direct navigation links.
 */
@Composable
fun WhatsNewSheet(
    visible: Boolean,
    progress: FeatureGuideProgress,
    onToggleFeature: (WhatsNewFeature) -> Unit,
    onOpenFeature: (WhatsNewFeature) -> Unit,
    onCompleteGuide: () -> Unit,
    onDismiss: () -> Unit,
) {
    val features = FeatureGuideCatalog.features
    var expandedId by remember(visible) { mutableStateOf<String?>(null) }
    val screen = LocalScreenful.current
    val navPadding = WindowInsets.navigationBars.asPaddingValues()
    val view = LocalView.current

    BackHandler(visible) { onDismiss() }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x9E000000))
                .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            contentAlignment = Alignment.BottomCenter,
        ) {
            val floating = screen.sideways || screen.width > 560.dp
            val sheetShape = if (floating) {
                RoundedCornerShape(28.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            }
            val sheetBg = when {
                SoftWetLook -> SoftWetPalette.SheetFill
                ExpressiveLook -> SheetFill
                else -> Color(0xF5111216)
            }
            val sheetOverlayBrush = when {
                SoftWetLook -> SoftWetPalette.GlassFill
                ExpressiveLook -> SolidColor(Color.Transparent)
                else -> Brush.verticalGradient(listOf(Color(0x1CFFFFFF), Color(0x06FFFFFF)))
            }
            val sheetEdgeBrush = when {
                SoftWetLook -> SoftWetPalette.Edge
                ExpressiveLook -> SolidColor(MaterialTheme.colorScheme.outlineVariant)
                else -> Brush.verticalGradient(listOf(Color(0x3DFFFFFF), Color(0x14FFFFFF), Color(0x1EFFFFFF)))
            }
            val accentFocus = if (SoftWetLook) SoftWetGold else Amber
            val checkedCount = features.count { it.id in progress.checkedIds }
            val allChecked = features.isNotEmpty() && checkedCount >= features.size
            val barFraction by animateFloatAsState(
                targetValue = if (features.isEmpty()) 1f else checkedCount.toFloat() / features.size.toFloat(),
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "guideProgress",
            )

            Column(
                Modifier
                    .animateEnterExit(
                        enter = slideInVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(220)),
                        exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(150)),
                    )
                    .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(
                            start = if (floating) 16.dp else 0.dp,
                            end = if (floating) 16.dp else 0.dp,
                            bottom = if (floating) (navPadding.calculateBottomPadding() + 14.dp) else 0.dp,
                        )
                        .then(if (ExpressiveLook) Modifier else Modifier.shadow(24.dp, sheetShape))
                        .clip(sheetShape)
                        .background(sheetBg)
                        .background(sheetOverlayBrush)
                        .border(1.dp, sheetEdgeBrush, sheetShape)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = 10.dp,
                            bottom = if (floating) 18.dp else (navPadding.calculateBottomPadding() + 18.dp),
                        ),
                ) {
                    // Drag indicator bar
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 38.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(InkFaint.copy(alpha = 0.45f)),
                    )
                    Spacer(Modifier.height(14.dp))

                    // Header row
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (SoftWetLook) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(SoftWetPalette.Aqua.copy(alpha = 0.16f))
                                    .border(1.dp, SoftWetPalette.Aqua.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                SoftWetStarMark(Modifier.size(20.dp))
                            }
                        } else {
                            IconTile(Icons.Sparkle, lit = true)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("What's New", color = Ink, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "v${BuildConfig.VERSION_NAME}",
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accentFocus.copy(alpha = 0.16f))
                                        .border(1.dp, accentFocus.copy(alpha = 0.34f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                    color = if (SoftWetLook) SoftWetGold else AmberLight,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (allChecked) "All $checkedCount new features checked"
                                else "Tap any feature for how it works ($checkedCount/${features.size} checked)",
                                color = if (allChecked) accentFocus else InkSoft,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        RoundButton(Icons.Close, "Close", size = 34.dp, onClick = onDismiss)
                    }

                    Spacer(Modifier.height(12.dp))

                    // Sleek animated progress bar
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(InkFaint.copy(alpha = 0.18f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(barFraction.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    if (SoftWetLook) Brush.horizontalGradient(listOf(SoftWetPalette.AquaDeep, SoftWetGold))
                                    else AccentBrush,
                                ),
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Scrollable feature cards
                    val scroll = rememberScrollState()
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = screen.height * 0.54f)
                            .fadingEdges(scroll)
                            .verticalScroll(scroll),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        features.forEach { feature ->
                            val isChecked = feature.id in progress.checkedIds
                            val isExpanded = expandedId == feature.id
                            FeatureCard(
                                feature = feature,
                                checked = isChecked,
                                expanded = isExpanded,
                                onToggle = {
                                    Feel.play(view, Feel.Cue.TAP)
                                    expandedId = if (isExpanded) null else feature.id
                                    onToggleFeature(feature)
                                },
                                onTry = {
                                    Feel.play(view, Feel.Cue.SELECT)
                                    onOpenFeature(feature)
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (allChecked) {
                        AccentButton(
                            text = "All set · Don't show again",
                            modifier = Modifier.fillMaxWidth(),
                            icon = Icons.Check,
                            onClick = onCompleteGuide,
                        )
                    } else {
                        GlassButton(
                            text = "Got it · Don't show again",
                            modifier = Modifier.fillMaxWidth(),
                            icon = Icons.Check,
                            onClick = onCompleteGuide,
                        )
                    }
                }
        }
    }
}

@Composable
private fun FeatureCard(
    feature: WhatsNewFeature,
    checked: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onTry: () -> Unit,
) {
    val cardShape = RoundedCornerShape(if (ExpressiveLook) 20.dp else 18.dp)
    val accentTone = if (SoftWetLook) SoftWetPalette.Aqua else Amber
    val statusTone = if (SoftWetLook) SoftWetGold else Amber
    val targetFill = when {
        expanded && SoftWetLook -> Color(0xCC0B2332)
        expanded && ExpressiveLook -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        expanded -> Color(0xD81B1D24)
        SoftWetLook -> Color(0x9E081926)
        ExpressiveLook -> ExpressiveCardSurface
        else -> Color(0xAA17181E)
    }
    val fill by animateColorAsState(targetFill, tween(200), label = "cardFill")
    val borderBrush: Brush = when {
        expanded && SoftWetLook -> Brush.horizontalGradient(listOf(SoftWetPalette.Aqua.copy(alpha = 0.65f), SoftWetGold.copy(alpha = 0.45f)))
        expanded && ExpressiveLook -> SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        expanded -> Brush.horizontalGradient(listOf(Amber.copy(alpha = 0.55f), AmberLight.copy(alpha = 0.30f)))
        SoftWetLook -> SoftWetPalette.Edge
        ExpressiveLook -> SolidColor(MaterialTheme.colorScheme.outlineVariant)
        else -> SolidColor(Color(0x28FFFFFF))
    }

    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
            .clip(cardShape)
            .background(fill)
            .border(1.dp, borderBrush, cardShape)
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconTile(featureIcon(feature.target), lit = checked || expanded)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        feature.title,
                        Modifier.weight(1f, fill = false),
                        color = Ink,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!checked) {
                        Text(
                            "NEW",
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(statusTone.copy(alpha = 0.16f))
                                .border(1.dp, statusTone.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp),
                            color = statusTone,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    feature.tagline,
                    color = InkSoft,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = if (expanded) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (checked) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(statusTone.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Check, "Checked", Modifier.size(15.dp), tint = statusTone)
                }
            } else {
                Icon(
                    if (expanded) Icons.Up else Icons.Down,
                    null,
                    Modifier.size(18.dp),
                    tint = accentTone.copy(alpha = 0.85f),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(150)),
        ) {
            val detailFill = when {
                SoftWetLook -> Color(0x3D04111B)
                ExpressiveLook -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                else -> Color(0x52000000)
            }
            val detailShape = RoundedCornerShape(14.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(detailShape)
                    .background(detailFill)
                    .border(1.dp, InkFaint.copy(alpha = 0.18f), detailShape)
                    .padding(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (SoftWetLook) {
                        SoftWetStarMark(Modifier.size(12.dp))
                    } else {
                        Icon(Icons.Sparkle, null, Modifier.size(13.dp), tint = statusTone)
                    }
                    Text(
                        "How it works",
                        color = statusTone,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    feature.howItWorks,
                    color = Ink,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        feature.locationLabel,
                        Modifier.weight(1f),
                        color = InkFaint,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        Modifier
                            .clip(if (ExpressiveLook) RoundedCornerShape(12.dp) else CircleShape)
                            .background(AccentBrush)
                            .clickable(onClick = onTry)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "Try it",
                            color = OnAmber,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                        Icon(Icons.Forward, null, Modifier.size(14.dp), tint = OnAmber)
                    }
                }
            }
        }
    }
}
