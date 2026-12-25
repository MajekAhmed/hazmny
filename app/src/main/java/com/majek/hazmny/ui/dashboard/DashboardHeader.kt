package com.majek.hazmny.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.style.HazmnyStyle

/**
 * The dashboard's own header: the app's own mark, its name and a welcome line, with the way
 * into الإعدادات.
 *
 * There is no account in this app and no name stored for its owner, so nothing here pretends
 * to know who he is: the circle carries the app's own mark, the real artwork, and the line
 * says welcome, not his name. A bell is deliberately absent - there are no notifications to
 * open, and a button that does nothing is worse than no button.
 */
@Composable
fun DashboardHeader(onSettings: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val name = com.majek.hazmny.data.prefs.ProfilePrefs.readName(context)
    val avatar = com.majek.hazmny.data.prefs.ProfilePrefs.readAvatarPath(context)
    val photo = remember(avatar) {
        avatar?.let { path ->
            android.graphics.BitmapFactory.decodeFile(path)?.asImageBitmap()
        }
    }
    // The header keeps running past its content and ends in a rounded edge, so the navy
    // reaches down towards the hero card instead of stopping in a hard line.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                HazmnyStyle.HeaderGradient,
                androidx.compose.foundation.shape.RoundedCornerShape(
                    bottomStart = HazmnyRadii.sheet,
                    bottomEnd = HazmnyRadii.sheet
                )
            )
            .padding(bottom = HazmnySpacing.md)
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = HazmnySpacing.screen, vertical = HazmnySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // الدايرة البيضا بتتلف ورا حرف أو صورة بس. من غير اسم ولا صورة كانت بتفضل
        // مستطيل أبيض فاضي فوق العنوان، فالخلفية بتبقى شفافة.
        val monogram = if (photo == null) {
            com.majek.hazmny.data.prefs.ProfilePrefs.monogram(context)
        } else {
            ""
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (photo != null || monogram.isEmpty()) {
                        SurfaceWhite.copy(alpha = 0.16f)
                    } else {
                        SurfaceWhite
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (photo != null) {
                androidx.compose.foundation.Image(
                    bitmap = photo,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // No photo: his own first letter, and a quiet disc when he has not given a
                // name either. Nothing here stands in for him with the app's own mark.
                if (monogram.isNotEmpty()) {
                    Text(
                        text = monogram,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = com.majek.hazmny.theme.NavyPrimary
                    )
                }
            }
        }
        Spacer(Modifier.width(HazmnySpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name.ifBlank { stringResource(R.string.app_name) },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SurfaceWhite
            )
            Text(
                text = if (name.isBlank()) {
                    stringResource(R.string.dashboard_welcome)
                } else {
                    stringResource(R.string.dashboard_welcome)
                },
                style = MaterialTheme.typography.labelSmall,
                color = SurfaceWhite.copy(alpha = 0.8f)
            )
        }
        IconButton(onClick = onSettings) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.settings),
                tint = SurfaceWhite
            )
        }
    }
    }
}

