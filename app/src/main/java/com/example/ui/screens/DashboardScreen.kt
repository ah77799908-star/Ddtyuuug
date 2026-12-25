package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.FarmSnapshot
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.components.AlertBannerCard
import com.example.ui.components.AnimatedAppear
import com.example.ui.components.FarmCard
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.HealthyGreenBg
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueBg
import com.example.ui.theme.UrgentRed
import com.example.ui.theme.UrgentRedBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.formatCurrency
import com.example.util.formatNumber

@Composable
fun DashboardScreen(
    snapshot: FarmSnapshot,
    userName: String,
    onNavigateTab: (Int) -> Unit,
    onQuickAddBirth: () -> Unit,
    onQuickAddSchedule: () -> Unit,
    onQuickAddSale: () -> Unit,
    onQuickAddClimate: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val alerts = snapshot.alerts
    val displayName = userName.ifBlank { "صاحب المزرعة" }
    val feedSubtitle = snapshot.minFeedDaysRemaining?.let {
        "يكفي ${formatNumber(it, 0)} يوم على الأقل"
    } ?: "أضف الاستهلاك اليومي"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            AnimatedAppear(index = 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_farm_hero),
                    contentDescription = "مزرعة الأرانب",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x880B241B),
                                    Color(0x440B241B),
                                    Color(0xDD0B241B)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pulseTransition = rememberInfiniteTransition(label = "alert_pulse")
                    val badgeScale by pulseTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = if (alerts.isNotEmpty()) 1.05f else 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "alert_badge_scale"
                    )
                    StatusBadge(
                        text = if (alerts.isEmpty()) "المزرعة مستقرة" else "${alerts.size} تنبيهات نشطة",
                        textColor = if (alerts.isEmpty()) HealthyGreen else UrgentRed,
                        backgroundColor = Color.White.copy(alpha = 0.94f),
                        icon = if (alerts.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                        modifier = Modifier.graphicsLayer {
                            scaleX = badgeScale
                            scaleY = badgeScale
                        }
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                                .testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "إعدادات أيام الدورة",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenAccount,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                                .testTag("open_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "الحساب والتنبيهات",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "أهلاً بك، $displayName",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ملخص القطيع والولادات والأعلاف والأرباح اليوم",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
            }
        }

        // KPI 2x2 Bento Grid
        item {
            AnimatedAppear(index = 1) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "إجمالي القطيع",
                        value = "${snapshot.activeRabbits.size}",
                        subtitle = "${snapshot.mothersCount} أم • ${snapshot.bucksCount} ذكر",
                        icon = Icons.Rounded.Pets,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(1) }
                    )
                    KpiCard(
                        title = "عشار ومرضعات",
                        value = "${snapshot.pregnantOrNursingCount}",
                        subtitle = "مواليد حية: ${snapshot.totalBornAlive}",
                        icon = Icons.Rounded.ChildFriendly,
                        iconTint = InfoBlue,
                        iconBg = InfoBlueBg,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(2) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "مخزون الأعلاف",
                        value = "${formatNumber(snapshot.totalFeedStockKg, 0)} كجم",
                        subtitle = feedSubtitle,
                        icon = Icons.Rounded.Grass,
                        iconTint = if (snapshot.lowStockFeedsCount > 0) UrgentRed else WarningAmber,
                        iconBg = if (snapshot.lowStockFeedsCount > 0) UrgentRedBg else WarningAmberBg,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(3) }
                    )
                    KpiCard(
                        title = "صافي الربح",
                        value = formatCurrency(snapshot.netProfit),
                        subtitle = "مبيعات: ${formatCurrency(snapshot.totalSales)}",
                        icon = Icons.Rounded.TrendingUp,
                        iconTint = if (snapshot.netProfit >= 0) HealthyGreen else UrgentRed,
                        iconBg = if (snapshot.netProfit >= 0) HealthyGreenBg else UrgentRedBg,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(4) }
                    )
                }
            }
            }
        }

        // Quick Actions
        item {
            AnimatedAppear(index = 2) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "إجراءات سريعة")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = "تلقيح / ولادة",
                        icon = Icons.Rounded.ChildFriendly,
                        tint = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onQuickAddBirth,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_birth")
                    )
                    QuickActionTile(
                        label = "تطعيم / دواء",
                        icon = Icons.Rounded.Vaccines,
                        tint = WarningAmber,
                        bg = WarningAmberBg,
                        onClick = onQuickAddSchedule,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_schedule")
                    )
                    QuickActionTile(
                        label = "تسجيل بيع",
                        icon = Icons.Rounded.Payments,
                        tint = HealthyGreen,
                        bg = HealthyGreenBg,
                        onClick = onQuickAddSale,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_sale")
                    )
                    QuickActionTile(
                        label = "فحص حرارة",
                        icon = Icons.Rounded.Thermostat,
                        tint = MaterialTheme.colorScheme.tertiary,
                        bg = MaterialTheme.colorScheme.tertiaryContainer,
                        onClick = onQuickAddClimate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_climate")
                    )
                }
            }
            }
        }

        // Alerts section
        item {
            SectionHeader(
                title = "تنبيهات ومهام اليوم (${alerts.size})",
                actionLabel = if (alerts.isNotEmpty()) "العناية" else null,
                onAction = if (alerts.isNotEmpty()) { { onNavigateTab(3) } } else null
            )
        }

        if (alerts.isEmpty()) {
            item {
                FarmCard(
                    containerColor = HealthyGreenBg.copy(alpha = 0.65f),
                    borderColor = HealthyGreen.copy(alpha = 0.2f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = HealthyGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "كل شيء على ما يرام اليوم",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HealthyGreen
                            )
                            Text(
                                text = "لا توجد تطعيمات متأخرة أو نقص أعلاف أو ولادات عاجلة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        } else {
            items(alerts.take(6), key = { it.id }) { alert ->
                AlertBannerCard(
                    alert = alert,
                    onClick = { onNavigateTab(alert.targetTab) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        // Extra owner insight card (Climate + Health + Mortality + Pending Payments)
        item {
            AnimatedAppear(index = 3) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "مؤشرات صحة العنبر")
                FarmCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val temp = snapshot.latestClimateLog?.temperatureC
                        val hum = snapshot.latestClimateLog?.humidityPct
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MiniStat(
                                label = "حرارة العنبر",
                                value = if (temp != null) "${formatNumber(temp, 1)}°م" else "غير مسجّل",
                                sub = if (hum != null) "رطوبة ${formatNumber(hum, 0)}%" else "سجّل قراءة",
                                modifier = Modifier.weight(1f),
                                highlightColor = if (temp != null && temp >= 28.0) UrgentRed else MaterialTheme.colorScheme.primary
                            )
                            MiniStat(
                                label = "حالات صحية",
                                value = "${snapshot.sickCount}",
                                sub = "مريضة / علاج",
                                modifier = Modifier.weight(1f),
                                highlightColor = if (snapshot.sickCount > 0) WarningAmber else HealthyGreen
                            )
                            MiniStat(
                                label = "النفوق المسجّل",
                                value = "${snapshot.totalMortalityCount}",
                                sub = "إجمالي الفاقد",
                                modifier = Modifier.weight(1f),
                                highlightColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (snapshot.pendingSalesAmount > 0.0) {
                            Surface(
                                color = WarningAmberBg,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateTab(4) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "مبيعات آجلة قيد التحصيل",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarningAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = formatCurrency(snapshot.pendingSalesAmount),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = WarningAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    sub: String,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = highlightColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
