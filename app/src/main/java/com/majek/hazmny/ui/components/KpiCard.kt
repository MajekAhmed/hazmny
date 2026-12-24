package com.majek.hazmny.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import com.majek.hazmny.ui.motion.HazmnyMotion
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyElevation
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.ui.style.IconTile
import com.majek.hazmny.ui.style.MoneyText

/**
 * One figure that matters, on its own tinted card.
 *
 * The tint says which figure this is, and the accent dot repeats it. Colour that carries a
 * meaning (the month's remaining) is passed in by the caller, so this card never decides
 * what a colour means.
 */
@Composable
fun KpiCard(
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
    accent: Color = HazmnyColors.TextPrimary,
    tint: Color = HazmnyColors.SurfaceWhite,
    caption: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    showChevron: Boolean = true,
    /** How full this figure is, 0..1; null draws no line. */
    progress: Float? = null,
    onClick: (() -> Unit)? = null
) {
    // الكارت كله هو هدف الضغط، وبيتقلّص شوية وهو مضغوط زي كروت الظرف، عشان يبان
    // إنه بيتفتح مش زينة. مفيش زرار منفصل.
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 1f else 0f,
        animationSpec = HazmnyMotion.pressSpring(),
        label = "kpiPress"
    )
    val scale = 1f + (HazmnyMotion.PressScale - 1f) * press

    // شبكة واحدة للأربعة: نفس الحشو ونفس الإيقاع الرأسي ونفس الشريط في نفس المكان من
    // تحت، فالارتفاع ما بيعتمدش على طول النص. الأرقام كلها من سلّم ٨ نقط (٤ / ٨ / ١٢).
    val labelStyle = MaterialTheme.typography.labelSmall
    val valueStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold
    )
    val density = LocalDensity.current
    fun lineHeight(style: androidx.compose.ui.text.TextStyle): Dp {
        val height = style.lineHeight
        val px = if (height.isSp) {
            with(density) { height.toPx() }
        } else {
            with(density) { style.fontSize.toPx() * 1.25f }
        }
        return with(density) { px.toDp() }
    }
    val topRow = 16.dp
    // الخانة أطول من سطر النص شوية: الحروف العربية بتنزل تحت السطر (ج، ع، ي)، وخانة
    // بارتفاع السطر بالظبط كانت بتقصّ «على الكروت» و«متبقي أقساط» من تحت.
    val labelSlot = lineHeight(labelStyle) * 1.35f
    val valueSlot = lineHeight(valueStyle) * 1.2f
    val captionSlot = lineHeight(labelStyle) * KpiGrid.captionLines * 1.2f
    val cardHeight = KpiGrid.padding * 2 + topRow + KpiGrid.gap + labelSlot + KpiGrid.gap +
        valueSlot + KpiGrid.gap + captionSlot + KpiGrid.gapBeforeBar + KpiGrid.barHeight

    Column(
        modifier = modifier
            .height(cardHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(KpiGrid.elevation, RoundedCornerShape(KpiGrid.radius))
            .clip(RoundedCornerShape(KpiGrid.radius))
            .background(tint)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = KpiGrid.padding, vertical = KpiGrid.padding)
    ) {
        // السطر العلوي محجوز بنفس الارتفاع في الأربعة، فالسهم بيلاقي مكانه في كل كارت.
        Row(
            modifier = Modifier.height(topRow),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                IconTile(icon = icon, color = accent, size = 26.dp, radius = 9.dp)
            }
            Spacer(Modifier.weight(1f))
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = HazmnyColors.TextSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(Modifier.height(KpiGrid.gap))
        Box(modifier = Modifier.height(labelSlot), contentAlignment = Alignment.CenterStart) {
            Text(
                text = label,
                style = labelStyle,
                color = HazmnyColors.TextSecondary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(KpiGrid.gap))
        Box(modifier = Modifier.height(valueSlot), contentAlignment = Alignment.CenterStart) {
            MoneyText(
                text = amount,
                style = valueStyle,
                color = accent
            )
        }
        Spacer(Modifier.height(KpiGrid.gap))
        // خانة التعليق محجوزة لسطرين دايماً، حتى لو النص سطر واحد، عشان الشريط مايتحركش.
        Box(modifier = Modifier.height(captionSlot), contentAlignment = Alignment.TopStart) {
            if (caption != null) {
                Text(
                    text = caption,
                    style = labelStyle,
                    color = HazmnyColors.TextSecondary,
                    maxLines = KpiGrid.captionLines,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(KpiGrid.gapBeforeBar))
        // الشريط على مسافة واحدة من تحت في كل الأربعة، موجود حتى لو مفيش نسبة.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(KpiGrid.barHeight)
                .clip(RoundedCornerShape(50))
                .background(HazmnyColors.AppBackground)
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth((progress ?: 0f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
        }
    }
}

/**
 * مقاسات شبكة الكروت، في مكان واحد. سلّم ٨ نقط: ٤ للحشو الداخلي بين العناصر، ٨ للفراغ
 * بين الكروت وقبل الشريط، ١٢ حشو الكارت. نصف قطر واحد وظل واحد للأربعة.
 */
object KpiGrid {
    val gutter = HazmnySpacing.xs      // 8
    val padding = HazmnySpacing.sm     // 12
    val gap = HazmnySpacing.xxs        // 4
    val gapBeforeBar = HazmnySpacing.xs // 8
    val barHeight = 6.dp
    val captionLines = 2
    val radius = HazmnyRadii.card
    val elevation = HazmnyElevation.card
}

