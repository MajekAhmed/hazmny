package com.majek.hazmny.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.majek.hazmny.theme.HazmnyColors

/**
 * The setup card under the salary card: what is left before the month is complete, and one tap to
 * any step that is not. When the last box is ticked it shrinks to a single green line.
 */
@Composable
fun SetupChecklistCard(
    setup: SetupChecklistUi,
    onOpenStep: (Int) -> Unit,
    onRecordExpense: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!setup.visible) return

    if (setup.allDone) {
        DoneLine(onDismiss = onDismiss, modifier = modifier)
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(HazmnyColors.SurfaceWhite)
            .padding(16.dp)
            .testTag("setup-checklist")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "إخفاء الإعداد") { onDismiss() }
                    .testTag("setup-dismiss"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = null,
                    tint = HazmnyColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(HazmnyColors.OnlineLight)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${setup.doneCount} من ${setup.total}",
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.BlueAccent
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "خلّص إعداد الشهر",
                style = MaterialTheme.typography.titleMedium,
                color = HazmnyColors.TextPrimary
            )
        }

        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(HazmnyColors.AppBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(setup.doneCount.toFloat() / setup.total.toFloat())
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(HazmnyColors.BlueAccent)
            )
        }

        Spacer(Modifier.height(6.dp))
        CheckRow(
            label = "الراتب ويوم القبض",
            done = setup.salaryDone,
            onClick = { onOpenStep(1) },
            tag = "setup-row-salary"
        )
        CheckRow(
            label = "وزّع الأظرف",
            done = setup.envelopesDone,
            onClick = { onOpenStep(2) },
            tag = "setup-row-envelopes"
        )
        CheckRow(
            label = "الالتزامات الشهرية",
            done = setup.obligationsDone,
            onClick = { onOpenStep(3) },
            tag = "setup-row-obligations"
        )
        CheckRow(
            label = "الأقساط",
            done = setup.installmentsDone,
            onClick = { onOpenStep(4) },
            tag = "setup-row-installments"
        )
        CheckRow(
            label = "سجّل أول مصروف",
            done = setup.firstExpenseDone,
            onClick = onRecordExpense,
            tag = "setup-row-expense"
        )
    }
}

@Composable
private fun CheckRow(label: String, done: Boolean, onClick: () -> Unit, tag: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = label) { onClick() }
            .padding(vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = HazmnyColors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (done) HazmnyColors.IncomeGreen else Color.Transparent)
                .then(
                    if (done) Modifier else Modifier.background(HazmnyColors.AppBackground, CircleShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/** The finished state: one green line instead of five rows. */
@Composable
private fun DoneLine(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(HazmnyColors.EnvelopeLight)
            .padding(16.dp)
            .testTag("setup-done"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "إخفاء",
            style = MaterialTheme.typography.labelLarge,
            color = HazmnyColors.TextSecondary,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClickLabel = "إخفاء") { onDismiss() }
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(2f)) {
            Text(
                text = "إعداد الشهر كامل",
                style = MaterialTheme.typography.titleMedium,
                color = HazmnyColors.IncomeGreen
            )
            Text(
                text = "الراتب والأظرف والالتزامات كلها متظبطة.",
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(HazmnyColors.IncomeGreen),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
