package com.majek.hazmny.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.majek.hazmny.R
import com.majek.hazmny.BuildConfig
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyElevation
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.ui.style.BrandLockups
import com.majek.hazmny.ui.style.HazmnyStyle

/**
 * The three addresses the screen opens. Two are his and were checked to resolve; the
 * project link is blank because the repository is still private, and a blank link is
 * drawn as text rather than as a button that goes nowhere. Swapping it in is one line.
 */
object AboutLinks {
    const val GitHub = "https://github.com/MajekAhmed"
    const val WhatsApp = "https://wa.me/201122296862"

    /** للتطوير: the project's own page, now that the repository is public. */
    const val Project = "https://github.com/MajekAhmed/hazmny"
}

/**
 * عن التطبيق: who wrote it, that it is free and open source, the two ways to reach him,
 * where the project lives, and a closing line that ends the page instead of trailing off.
 */
@Composable
fun AboutScreen(
    onOpenGithub: () -> Unit = {},
    onOpenWhatsApp: () -> Unit = {},
    onOpenProject: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HazmnySpacing.lg)
            .padding(top = HazmnySpacing.lg, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppMark()
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.about_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = HazmnyColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        // رقم الإصدار ظاهر على الشاشة: ماجيك كان مش عارف هو على أنهي نسخة، وسأل.
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(
                R.string.about_version,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE
            ),
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.TextSecondary,
            modifier = Modifier.testTag("about-version")
        )

        Spacer(Modifier.height(22.dp))
        Surface {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_developer_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.TextSecondary
                    )
                    Text(
                        text = stringResource(R.string.about_developer_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HazmnyColors.TextPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            AboutAction(
                label = stringResource(R.string.about_github),
                lockup = BrandLockups.GitHub,
                onClick = onOpenGithub,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            AboutAction(
                label = stringResource(R.string.about_whatsapp),
                lockup = BrandLockups.WhatsApp,
                onClick = onOpenWhatsApp,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))
        Surface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = AboutLinks.Project.isNotBlank(), onClick = onOpenProject)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = stringResource(R.string.about_development),
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.TextSecondary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    // The project's name stays the label even now that it links somewhere: a
                    // raw URL in a card reads like a debug value, and the card itself is the
                    // link.
                    text = stringResource(R.string.about_project_name),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
            }
        }

        Spacer(Modifier.height(26.dp))
        ClosingLine()
    }
}

/**
 * The app's own logo, the same artwork the splash screen shows. It replaces the letter that
 * used to stand in for a logo here: the app has one, so a monogram in its place was a
 * placeholder he did not want to see.
 */
@Composable
private fun AppMark() {
    Image(
        painter = painterResource(R.drawable.logo_mascot_hd),
        contentDescription = stringResource(R.string.app_name),
        modifier = Modifier.size(92.dp)
    )
}

/**
 * One of the two ways to reach him: the brand's own lockup on a white card, the way both
 * brands present themselves. The lockup is the label, so there is no text beside it; the
 * Arabic name stays as the content description for anyone using a screen reader.
 */
@Composable
private fun AboutAction(
    label: String,
    lockup: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            imageVector = lockup,
            contentDescription = label,
            modifier = Modifier.height(24.dp)
        )
    }
}

/**
 * The closing line. It is a deliberate ending, not a footer: its own card, a navy ornament
 * above it, room around it, and a touch of letter spacing so it reads slower than the rest.
 */
@Composable
private fun ClosingLine() {
    val shape = RoundedCornerShape(HazmnyRadii.sheet)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(HazmnyColors.SurfaceWhite, HazmnyColors.OnlineLight)
                )
            )
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Ornament()
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.about_dua),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 19.sp,
                letterSpacing = 0.4.sp,
                lineHeight = 32.sp
            ),
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.NavyDeep,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        Ornament()
    }
}

/** A thin navy rule either side of a small dot: the decoration, made of the app's own navy. */
@Composable
private fun Ornament() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(1.dp)
                .background(HazmnyColors.NavyDeep.copy(alpha = 0.25f))
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(HazmnyColors.NavyDeep.copy(alpha = 0.55f))
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(1.dp)
                .background(HazmnyColors.NavyDeep.copy(alpha = 0.25f))
        )
    }
}

/** A white card, the shape every block on this screen uses. */
@Composable
private fun Surface(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(HazmnyRadii.card)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, shape)
            .clip(shape)
            .background(HazmnyColors.SurfaceWhite)
    ) {
        content()
    }
}
