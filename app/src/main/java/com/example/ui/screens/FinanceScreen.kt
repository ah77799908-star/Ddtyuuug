package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FarmTransaction
import com.example.data.PaymentStatus
import com.example.data.TxCategory
import com.example.data.TxType
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.example.ui.components.AnimatedAppear
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FarmCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.HealthyGreenBg
import com.example.ui.theme.UrgentRed
import com.example.ui.theme.UrgentRedBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.formatCurrency
import com.example.util.formatDateAr
import com.example.util.formatNumber

private enum class TxFilter(val label: String) {
    ALL("الكل"),
    SALES("مبيعات"),
    EXPENSES("مصروفات"),
    PENDING("آجل / متبقي")
}

@Composable
fun FinanceScreen(
    transactions: List<FarmTransaction>,
    onAddTransaction: () -> Unit,
    onEditTransaction: (FarmTransaction) -> Unit,
    onMarkPaid: (String) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    var filter by remember { mutableStateOf(TxFilter.ALL) }

    val totalSales = transactions.filter { it.txType == TxType.SALE.name }.sumOf { it.amount }
    val totalExpenses = transactions.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amount }
    val net = totalSales - totalExpenses
    val pendingTotal = transactions
        .filter { it.txType == TxType.SALE.name && it.paymentStatus != PaymentStatus.PAID.name }
        .sumOf { it.amount }

    val filtered = remember(transactions, filter) {
        transactions.filter { tx ->
            when (filter) {
                TxFilter.ALL -> true
                TxFilter.SALES -> tx.txType == TxType.SALE.name
                TxFilter.EXPENSES -> tx.txType == TxType.EXPENSE.name
                TxFilter.PENDING -> tx.paymentStatus != PaymentStatus.PAID.name
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "المبيعات والمصروفات",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Profit Summary Hero Card
        item {
            AnimatedAppear(index = 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text(
                            text = "صافي الربح الكلي",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = formatCurrency(net),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Visual Canvas comparison bar (animated)
                    val maxVal = maxOf(totalSales, totalExpenses, 1.0)
                    val targetSales = (totalSales / maxVal).toFloat().coerceIn(0.03f, 1f)
                    val targetExpense = (totalExpenses / maxVal).toFloat().coerceIn(0.03f, 1f)
                    val salesFraction by animateFloatAsState(
                        targetValue = targetSales,
                        animationSpec = tween(durationMillis = 600),
                        label = "sales_bar"
                    )
                    val expenseFraction by animateFloatAsState(
                        targetValue = targetExpense,
                        animationSpec = tween(durationMillis = 600),
                        label = "expense_bar"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        ) {
                            val trackColor = Color.White.copy(alpha = 0.18f)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, 8.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color(0xFF7BE4A7),
                                topLeft = Offset(size.width * (1f - salesFraction), 0f),
                                size = Size(size.width * salesFraction, 8.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx())
                            )
                            val secondTop = 14.dp.toPx()
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(0f, secondTop),
                                size = Size(size.width, 8.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color(0xFFFBBF77),
                                topLeft = Offset(size.width * (1f - expenseFraction), secondTop),
                                size = Size(size.width * expenseFraction, 8.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx())
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "المبيعات: ${formatCurrency(totalSales)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF9DF0BF),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "المصروفات: ${formatCurrency(totalExpenses)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFDD19C),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (pendingTotal > 0.0) {
                        StatusBadge(
                            text = "متبقي قيد التحصيل: ${formatCurrency(pendingTotal)}",
                            textColor = WarningAmber,
                            backgroundColor = Color.White.copy(alpha = 0.94f)
                        )
                    }
                }
            }
            }
        }

        // Filter row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TxFilter.entries) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Payments,
                    title = "لا توجد عمليات مالية مسجلة",
                    subtitle = "سجّل مبيعات أرانب اللحم والسلالة والسماد، بالإضافة إلى مصروفات الأعلاف والأدوية والكهرباء لمتابعة صافي الربح.",
                    actionLabel = "تسجيل بيع أو مصروف",
                    onAction = onAddTransaction
                )
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionCard(
                    tx = tx,
                    onClick = { onEditTransaction(tx) },
                    onMarkPaid = { onMarkPaid(tx.id) },
                    onDelete = { onDeleteTransaction(tx.id) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun TransactionCard(
    tx: FarmTransaction,
    onClick: () -> Unit,
    onMarkPaid: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSale = tx.txType == TxType.SALE.name
    val payStatus = PaymentStatus.fromRaw(tx.paymentStatus)
    val category = TxCategory.fromRaw(tx.category)

    FarmCard(onClick = onClick, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isSale) HealthyGreenBg else UrgentRedBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSale) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = if (isSale) HealthyGreen else UrgentRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = category.labelAr +
                            (if (tx.partyName.isNotBlank()) " • ${tx.partyName}" else "") +
                            " • ${formatDateAr(tx.txDateMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = (if (isSale) "+" else "-") + formatCurrency(tx.amount),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isSale) HealthyGreen else UrgentRed,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (sFg, sBg) = when (payStatus) {
                    PaymentStatus.PAID -> HealthyGreen to HealthyGreenBg
                    PaymentStatus.PARTIAL -> WarningAmber to WarningAmberBg
                    PaymentStatus.PENDING -> UrgentRed to UrgentRedBg
                }
                StatusBadge(text = payStatus.labelAr, textColor = sFg, backgroundColor = sBg)

                if (tx.quantity > 0) {
                    Text(
                        text = "${tx.quantity} رأس",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (tx.weightKg > 0.0) {
                    Text(
                        text = "• ${formatNumber(tx.weightKg, 1)} كجم",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (isSale && payStatus != PaymentStatus.PAID) {
                    Button(
                        onClick = onMarkPaid,
                        colors = ButtonDefaults.buttonColors(containerColor = HealthyGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("تحصيل", style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
