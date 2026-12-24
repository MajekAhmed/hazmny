package com.majek.hazmny.ui.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing

/** The published page, in one place so the app and the repository cannot drift apart. */
object LegalLinks {
    const val PrivacyPolicy = "https://majekahmed.github.io/hazmny/privacy-policy.html"
}

/** One block of a legal page: a heading and the text under it. */
private data class LegalBlock(val titleRes: Int, val bodyRes: Int)

/**
 * الخصوصية: the short in-app version of the published policy, written from that same page so
 * the two never say different things. Short on purpose: it is read on a phone, and the full
 * page is one tap away for anyone who wants it.
 */
private val privacyBlocks = listOf(
    LegalBlock(R.string.legal_privacy_stored_title, R.string.legal_privacy_stored_body),
    LegalBlock(R.string.legal_privacy_pin_title, R.string.legal_privacy_pin_body),
    LegalBlock(R.string.legal_privacy_notdone_title, R.string.legal_privacy_notdone_body),
    LegalBlock(R.string.legal_privacy_permissions_title, R.string.legal_privacy_permissions_body),
    LegalBlock(R.string.legal_privacy_backup_title, R.string.legal_privacy_backup_body),
    LegalBlock(R.string.legal_privacy_delete_title, R.string.legal_privacy_delete_body),
    LegalBlock(R.string.legal_privacy_contact_title, R.string.legal_privacy_contact_body)
)

/** الشروط والأحكام: what the app is, what it is not, and what stays his job. */
private val termsBlocks = listOf(
    LegalBlock(R.string.legal_terms_numbers_title, R.string.legal_terms_numbers_body),
    LegalBlock(R.string.legal_terms_backup_title, R.string.legal_terms_backup_body),
    LegalBlock(R.string.legal_terms_usage_title, R.string.legal_terms_usage_body),
    LegalBlock(R.string.legal_terms_updates_title, R.string.legal_terms_updates_body),
    LegalBlock(R.string.legal_terms_disclaimer_title, R.string.legal_terms_disclaimer_body)
)

/**
 * سياسة الخصوصية inside the app. The button at the foot opens the published page in the
 * browser; the app itself still asks for no internet permission, so nothing is loaded here.
 */
@Composable
fun PrivacyScreen(
    onOpenFullPolicy: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LegalPage(
        introRes = R.string.legal_privacy_intro,
        blocks = privacyBlocks,
        tag = "legal_privacy",
        footer = {
            TextButton(
                onClick = onOpenFullPolicy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("legal_privacy_full")
            ) {
                Text(
                    text = stringResource(R.string.legal_privacy_full_policy),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.BlueAccent
                )
            }
        },
        modifier = modifier
    )
}

/** الشروط والأحكام inside the app. */
@Composable
fun TermsScreen(modifier: Modifier = Modifier) {
    LegalPage(
        introRes = R.string.legal_terms_intro,
        blocks = termsBlocks,
        tag = "legal_terms",
        footer = {},
        modifier = modifier
    )
}

/**
 * Both pages share one shape: the opening line, then one white card per block. The blocks are
 * cards rather than a wall of text so a paragraph can be found by scrolling, not by reading.
 */
@Composable
private fun LegalPage(
    introRes: Int,
    blocks: List<LegalBlock>,
    tag: String,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HazmnySpacing.lg)
            .padding(top = HazmnySpacing.lg, bottom = 40.dp)
            .testTag(tag)
    ) {
        Text(
            text = stringResource(introRes),
            style = MaterialTheme.typography.titleMedium.copy(lineHeight = 26.sp),
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.NavyDeep
        )
        blocks.forEach { block ->
            Spacer(Modifier.height(HazmnySpacing.sm))
            LegalCard(title = stringResource(block.titleRes), body = stringResource(block.bodyRes))
        }
        Spacer(Modifier.height(HazmnySpacing.xs))
        footer()
    }
}

@Composable
private fun LegalCard(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(HazmnyColors.SurfaceWhite)
            .padding(horizontal = HazmnySpacing.md, vertical = 14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.NavyDeep
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
            color = HazmnyColors.TextPrimary
        )
    }
}
