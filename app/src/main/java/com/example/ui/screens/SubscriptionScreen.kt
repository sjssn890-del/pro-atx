package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserAccount
import com.example.data.repository.formatExpiryDateAr
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.FoxEmerald
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxGoldContainer
import com.example.ui.theme.FoxLavender
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.FoxVioletContainer
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun SubscriptionScreen(
    account: UserAccount?,
    isRedeeming: Boolean,
    onRedeemCode: (String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var codeInput by rememberSaveable { mutableStateOf("") }
    val isActive = account?.hasActiveSubscription() == true
    val expiresAtMs = account?.subscriptionExpiresAtMs ?: 0L
    val currentPlan = account?.parsedPlan ?: SubscriptionPlan.NONE

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Current Subscription Status Card
            GlassCard(accentGlow = isActive, contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = if (isActive) FoxGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = "حالة الاشتراك",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isActive) currentPlan.titleAr else if (expiresAtMs > 0L) "اشتراكك منتهي الصلاحية" else "لا يوجد اشتراك مفعّل",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isActive) FoxGoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    StatusPill(
                        label = if (isActive) "فعّال" else if (expiresAtMs > 0L) "منتهي" else "غير مفعّل",
                        active = isActive
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoBox(
                        label = "تاريخ الانتهاء",
                        value = if (expiresAtMs > 0L) formatExpiryDateAr(expiresAtMs) else "—",
                        icon = Icons.Rounded.CalendarMonth,
                        modifier = Modifier.weight(1f)
                    )
                    InfoBox(
                        label = "الأيام المتبقية",
                        value = if (isActive) "${account.remainingDays()} يوم" else "0 يوم",
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Activation Code Redemption Card
            GlassCard(accentGlow = true, contentPadding = PaddingValues(18.dp)) {
                SectionHeader(
                    title = "إدخال كود التفعيل",
                    subtitle = "أدخل الكود الذي حصلت عليه لتفعيل أو تمديد البوت فوراً.",
                    icon = Icons.Rounded.Key
                )

                Spacer(modifier = Modifier.height(14.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase(Locale.US).take(32) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activation_code_input"),
                        label = { Text("FX-1M-XXXXXXXX / FX-3M-XXXXXXXX") },
                        placeholder = { Text("FX-1M-AB12CD34") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FoxGold,
                            unfocusedBorderColor = GlassBorderGold.copy(alpha = 0.5f),
                            focusedLabelColor = FoxGold,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            focusedTextColor = FoxGoldBright,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            cursorColor = FoxGold,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                GoldGradientButton(
                    text = "تفعيل الكود الآن",
                    icon = Icons.Rounded.AutoAwesome,
                    isLoading = isRedeeming,
                    enabled = codeInput.trim().length >= 4,
                    testTag = "redeem_code_button",
                    onClick = {
                        onRedeemCode(codeInput) {
                            codeInput = ""
                        }
                    }
                )
            }

            // Pricing Packages
            Text(
                text = "الباقات المتاحة",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlanCard(
                    plan = SubscriptionPlan.MONTHLY_20,
                    highlighted = false,
                    features = listOf("رد تلقائي 30 يوم", "حساب تلجرام واحد (1)", "تحديثات غير محدودة"),
                    modifier = Modifier.weight(1f)
                )
                PlanCard(
                    plan = SubscriptionPlan.QUARTERLY_50,
                    highlighted = true,
                    features = listOf("رد تلقائي 90 يوم", "حتى 3 حسابات تلجرام", "توفير \$10 كاملة"),
                    modifier = Modifier.weight(1f)
                )
            }

            // Future Roadmap (Informational, clearly labeled upcoming)
            GlassCard(
                borderColor = GlassBorderLight,
                contentPadding = PaddingValues(16.dp)
            ) {
                SectionHeader(
                    title = "مزايا قادمة قريباً",
                    subtitle = "مخططة للمرحلة القادمة من FOXGEN Reply",
                    icon = Icons.Rounded.AutoAwesome
                )
                Spacer(modifier = Modifier.height(10.dp))
                RoadmapRow(Icons.Rounded.PhoneAndroid, "ربط واتساب عبر سيرفر منفصل")
                RoadmapRow(Icons.Rounded.Payments, "دفع إلكتروني تلقائي بدل الأكواد")
                RoadmapRow(Icons.Rounded.Mic, "فهم الرسائل الصوتية والصور")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun InfoBox(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, GlassBorderLight)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = FoxGold, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PlanCard(
    plan: SubscriptionPlan,
    highlighted: Boolean,
    features: List<String>,
    modifier: Modifier = Modifier
) {
    val border = if (highlighted) {
        Brush.linearGradient(listOf(FoxGold, FoxViolet))
    } else {
        Brush.linearGradient(listOf(GlassBorderLight, GlassBorderLight))
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) FoxVioletContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = if (highlighted) FoxGoldContainer else FoxVioletContainer
            ) {
                Text(
                    text = plan.badgeAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (highlighted) FoxGoldBright else FoxLavender,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = plan.titleAr,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = "\$${plan.priceUsd}",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    color = if (highlighted) FoxGold else MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "لمدة ${plan.durationDays} يوم",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            features.forEach { feat ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = FoxEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = feat,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun RoadmapRow(icon: ImageVector, label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(ObsidianVoid.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "قادم",
            style = MaterialTheme.typography.labelSmall,
            color = FoxLavender
        )
    }
}
