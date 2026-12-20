package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.MarstanBrandLogo
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Configurable developer identity fields.
 * Leave blank until real official information is supplied; no invented contacts or external links.
 */
object DeveloperConfig {
    const val DEVELOPER_NAME: String = ""
    const val SUPPORT_EMAIL: String = ""
    const val WEBSITE_URL: String = ""
    const val COPYRIGHT_YEAR: String = "۱۴۰۵"
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val leftScroll = rememberScrollState()
    val rightScroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1733), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        MarstanTopBar(title = stringResource(R.string.about_title), onBack = onBack)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left Column: Brand logo, version, intro, developer config & copyright
            Column(
                modifier = Modifier
                    .weight(0.92f)
                    .fillMaxHeight()
                    .verticalScroll(leftScroll)
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MarstanBrandLogo(compact = true)
                Text(
                    text = stringResource(R.string.about_version),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = NeonCyan,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NeonCyan.copy(alpha = 0.14f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.about_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                // Configurable Developer Info card (never displays invented contact details or links)
                AboutSectionCard(
                    title = stringResource(R.string.about_developer_title),
                    icon = Icons.Rounded.Code,
                    accent = NeonEmerald
                ) {
                    val hasAnyInfo = DeveloperConfig.DEVELOPER_NAME.isNotBlank() ||
                        DeveloperConfig.SUPPORT_EMAIL.isNotBlank() ||
                        DeveloperConfig.WEBSITE_URL.isNotBlank()

                    if (!hasAnyInfo) {
                        Text(
                            text = stringResource(R.string.about_developer_not_configured),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        if (DeveloperConfig.DEVELOPER_NAME.isNotBlank()) {
                            Text(
                                text = "توسعه‌دهنده: ${DeveloperConfig.DEVELOPER_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                        if (DeveloperConfig.SUPPORT_EMAIL.isNotBlank()) {
                            Text(
                                text = "ایمیل پشتیبانی: ${DeveloperConfig.SUPPORT_EMAIL}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (DeveloperConfig.WEBSITE_URL.isNotBlank()) {
                            Text(
                                text = "وب‌سایت: ${DeveloperConfig.WEBSITE_URL}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                    }
                }

                // Copyright
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = RoyalGold.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Copyright, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${DeveloperConfig.COPYRIGHT_YEAR} — ${stringResource(R.string.about_copyright)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Right Column: Quick Tips, Online Mode Note, Privacy Policy, Terms & Changelog
            Column(
                modifier = Modifier
                    .weight(1.22f)
                    .fillMaxHeight()
                    .verticalScroll(rightScroll)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AboutSectionCard(
                    title = stringResource(R.string.about_tips_title),
                    icon = Icons.Rounded.Lightbulb,
                    accent = RoyalGold
                ) {
                    listOf(
                        stringResource(R.string.about_tip_1),
                        stringResource(R.string.about_tip_2),
                        stringResource(R.string.about_tip_3),
                        stringResource(R.string.about_tip_4)
                    ).forEach { tip ->
                        Row(modifier = Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(NeonEmerald)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tip, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.about_ai_note), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                AboutSectionCard(
                    title = stringResource(R.string.about_privacy_title),
                    icon = Icons.Rounded.PrivacyTip,
                    accent = NeonCyan
                ) {
                    Text(
                        text = stringResource(R.string.about_privacy_body),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                        color = TextSecondary
                    )
                }

                AboutSectionCard(
                    title = stringResource(R.string.about_terms_title),
                    icon = Icons.Rounded.Gavel,
                    accent = RoyalGold
                ) {
                    Text(
                        text = stringResource(R.string.about_terms_body),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                        color = TextSecondary
                    )
                }

                AboutSectionCard(
                    title = stringResource(R.string.about_changelog_title),
                    icon = Icons.Rounded.History,
                    accent = NeonEmerald
                ) {
                    listOf(
                        stringResource(R.string.about_changelog_v31),
                        stringResource(R.string.about_changelog_v30),
                        stringResource(R.string.about_changelog_v20),
                        stringResource(R.string.about_changelog_v10)
                    ).forEach { entry ->
                        Row(modifier = Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(entry, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun AboutSectionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = accent.copy(alpha = 0.4f)) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            content()
        }
    }
}
