package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlanTier
import com.example.data.UserProfile
import com.example.data.safeEnum
import com.example.ui.theme.BroadcastAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.RecordingCoral
import com.example.ui.theme.StudioDeck
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.TimelineSurface

@Composable
fun CloudMonetizationScreen(
    displayName: String,
    email: String,
    profile: UserProfile?,
    projectCount: Int,
    usedStorageMb: Long,
    onSelectPlan: (PlanTier) -> Unit,
    onSignOut: () -> Unit,
) {
    val activeTier = safeEnum(profile?.planTier, PlanTier.FREE)
    val quotaMb = profile?.storageQuotaMb ?: activeTier.quotaMb
    val fraction = (usedStorageMb.toFloat() / quotaMb.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Pro & Cloud Store",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Google Play ready monetization & direct cloud workspace",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Creator Account Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(StudioDeck)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { "RonMaster Creator" },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (activeTier == PlanTier.FREE) ElectricCyan.copy(alpha = 0.14f) else BroadcastAmber.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${activeTier.label.uppercase()} • ${activeTier.quotaDisplay}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeTier == PlanTier.FREE) ElectricCyan else BroadcastAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = RecordingCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sign_out), color = RecordingCoral)
                }
            }
        }

        // Cloud Quota Breakdown
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0C221D), StudioDeck)))
                    .border(1.dp, StudioEmerald.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = StudioEmerald)
                        Text("Cloud Sync Storage", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("$projectCount Projects", style = MaterialTheme.typography.labelSmall, color = StudioEmerald)
                }
                LinearProgressIndicator(
                    progress = { fraction },
                    color = StudioEmerald,
                    trackColor = MaterialTheme.colorScheme.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "$usedStorageMb MB used of ${activeTier.quotaDisplay} (${(fraction * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Monetization Plans
        item {
            Text(
                text = "SUBSCRIPTION TIERS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        PlanTier.entries.forEach { tier ->
            item(key = tier.name) {
                val isActive = tier == activeTier
                val accent = when (tier) {
                    PlanTier.FREE -> ElectricCyan
                    PlanTier.PRO -> BroadcastAmber
                    PlanTier.STUDIO -> StudioEmerald
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isActive) Color(0xFF141B29) else StudioDeck)
                        .border(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) accent else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = accent)
                            Text(tier.label, style = MaterialTheme.typography.titleLarge)
                        }
                        Text(tier.priceLabel, style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    Text(
                        text = tier.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanBadge("${tier.quotaDisplay} Cloud", accent)
                        PlanBadge(tier.maxResolutionLabel, MaterialTheme.colorScheme.onSurface)
                        if (tier.removesWatermark) {
                            PlanBadge("No Watermark", StudioEmerald)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = { onSelectPlan(tier) },
                        enabled = !isActive,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = ObsidianCanvas,
                            disabledContainerColor = TimelineSurface,
                            disabledContentColor = accent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("select_plan_${tier.name.lowercase()}")
                    ) {
                        Text(
                            text = if (isActive) "Active Plan" else "Preview ${tier.label}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Play Store Compliance Readiness Checklist
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TimelineSurface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = StudioEmerald)
                    Text("Google Play Store Ready", style = MaterialTheme.typography.titleSmall)
                }
                ComplianceRow("Zero-permission Android Photo Picker & SAF audio import")
                ComplianceRow("Adaptive launcher icon & Play-compliant title (RonMaster)")
                ComplianceRow("Per-user isolated Cloud Firestore security rules verified")
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.play_billing_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlanBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ComplianceRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = StudioEmerald,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
