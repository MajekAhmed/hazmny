package com.majek.hazmny.ui.importer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.majek.hazmny.R
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyElevation
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing

/**
 * The import from his old app: pick the file he exported, see what it would do, then agree.
 *
 * Nothing is written until he taps استيراد on the preview, and a file that cannot be read
 * stops at the reading step with the reason rather than half-importing.
 */
@Composable
fun LegacyImportRoute(
    onDone: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: LegacyImportViewModel = viewModel(factory = LegacyImportViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onFileChosen(context.contentResolver, uri)
    }

    val preview = state.preview
    Box(modifier = modifier.fillMaxSize().background(HazmnyColors.AppBackground)) {
        when {
            state.isLoading -> Message(
                title = stringResource(R.string.legacy_import_working),
                body = null
            )

            state.message != null -> Message(
                title = state.message.orEmpty(),
                body = null,
                onClick = onDone,
                action = stringResource(R.string.legacy_import_close)
            )

            state.error != null -> Message(
                title = stringResource(R.string.legacy_import_failed),
                body = state.error,
                onClick = viewModel::dismiss,
                action = stringResource(R.string.legacy_import_try_again)
            )

            preview != null -> LegacyImportContent(
                preview = preview,
                onConfirm = viewModel::confirm,
                onCancel = viewModel::dismiss
            )

            else -> Message(
                title = stringResource(R.string.legacy_import_pick),
                body = stringResource(R.string.legacy_import_pick_hint),
                onClick = { picker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                action = stringResource(R.string.legacy_import_pick_action)
            )
        }
    }
}

@Composable
internal fun Message(
    title: String,
    body: String?,
    onClick: (() -> Unit)? = null,
    action: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = HazmnySpacing.lg, vertical = HazmnySpacing.lg),
        verticalArrangement = Arrangement.Center
    ) {
        val shape = RoundedCornerShape(HazmnyRadii.card)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(HazmnyElevation.card, shape)
                .clip(shape)
                .background(HazmnyColors.SurfaceWhite)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            if (body != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
            if (onClick != null && action != null) {
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HazmnyRadii.card))
                        .background(HazmnyColors.NavyDeep)
                        .clickable(onClick = onClick)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = action,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
