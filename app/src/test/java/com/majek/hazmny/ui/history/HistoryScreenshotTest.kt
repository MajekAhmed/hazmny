package com.majek.hazmny.ui.history

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex

/** Screen 8 — السجل, list and read-only month detail. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class HistoryScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    // One set of numbers per month, used by both the list and the detail, so the same
    // words cannot carry two different figures a tap apart.
    private val novemberEnvelopes = listOf(
        HistoryEnvelopeRow(11, "مصروف البيت", 300_000L, 268_000L),
        HistoryEnvelopeRow(12, "التعليم", 155_000L, 155_000L),
        HistoryEnvelopeRow(13, "المواصلات", 50_000L, 32_000L),
        HistoryEnvelopeRow(14, "المرافق", 30_000L, 41_000L),
        HistoryEnvelopeRow(15, "الطوارئ", 20_000L, 0L),
        HistoryEnvelopeRow(16, "الخروج", 40_000L, 37_000L),
        HistoryEnvelopeRow(17, "العمارة", 70_000L, 63_000L),
        HistoryEnvelopeRow(18, "مصاريف شخصية", 105_000L, 98_000L),
        HistoryEnvelopeRow(19, "هدايا", 88_000L, 44_000L)
    )

    private val octoberEnvelopes = listOf(
        HistoryEnvelopeRow(1, "مصروف البيت", 300_000L, 268_000L),
        HistoryEnvelopeRow(2, "التعليم", 155_000L, 155_000L),
        HistoryEnvelopeRow(3, "المواصلات", 50_000L, 32_000L),
        HistoryEnvelopeRow(4, "المرافق", 30_000L, 41_000L),
        HistoryEnvelopeRow(5, "الطوارئ", 20_000L, 0L),
        HistoryEnvelopeRow(6, "الخروج", 40_000L, 37_000L),
        HistoryEnvelopeRow(7, "العمارة", 70_000L, 63_000L),
        HistoryEnvelopeRow(8, "مصاريف شخصية", 105_000L, 98_000L)
    )

    /** The list row and the detail card answer to the same arithmetic. */
    private fun rowFor(
        monthId: Long,
        month: Int,
        year: Int,
        salary: Long,
        onlineDue: Long,
        envelopes: List<HistoryEnvelopeRow>,
        extra: Long,
        paid: Int,
        total: Int,
        closed: Boolean,
        current: Boolean
    ): HistoryMonthRow {
        val detail = MonthDetailUiState(
            salaryPiastres = salary,
            onlineDuePiastres = onlineDue,
            extraSpentPiastres = extra,
            envelopes = envelopes
        )
        return HistoryMonthRow(
            monthId = monthId,
            month = month,
            year = year,
            salaryPiastres = salary,
            remainingPiastres = detail.remainingPiastres,
            onlinePaidCount = paid,
            onlineTotalCount = total,
            isClosed = closed,
            isCurrent = current
        )
    }

    private val november = rowFor(
        monthId = 3, month = 11, year = 2026,
        salary = 1_250_000L, onlineDue = 156_000L,
        envelopes = novemberEnvelopes, extra = 137_000L,
        paid = 5, total = 9, closed = false, current = true
    )

    private val october = rowFor(
        monthId = 2, month = 10, year = 2026,
        salary = 1_250_000L, onlineDue = 156_000L,
        envelopes = octoberEnvelopes, extra = 22_000L,
        paid = 9, total = 9, closed = true, current = false
    )

    private val list = HistoryUiState(
        isLoading = false,
        rows = listOf(
            november,
            october,
            rowFor(
                monthId = 1, month = 9, year = 2026,
                salary = 1_200_000L, onlineDue = 156_000L,
                envelopes = octoberEnvelopes, extra = 24_000L,
                paid = 8, total = 9, closed = true, current = false
            )
        )
    )

    private val detail = MonthDetailUiState(
        isLoading = false,
        month = 10,
        year = 2026,
        salaryPiastres = 1_250_000L,
        onlineDuePiastres = 156_000L,
        onlinePaidPiastres = 156_000L,
        onlinePaidCount = 9,
        onlineTotalCount = 9,
        extraSpentPiastres = 22_000L,
        isClosed = true,
        // His own sheet: eight envelopes, one of them stopped but still carrying money.
        envelopes = octoberEnvelopes
    )

    @Test
    fun historyArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.History,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    HistoryScreen(
                        state = list,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/history-ar.png")
    }

    @Test
    fun monthDetailArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.monthDetail(2),
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    MonthDetailScreen(
                        state = detail,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/month-detail-ar.png")
    }

    @Test
    fun monthDetailScrolledToTheEnd() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.monthDetail(2),
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    MonthDetailScreen(
                        state = detail,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onNodeWithTag("month-detail-list").performScrollToIndex(11)
        composeRule.onRoot().captureRoboImage("build/screenshots/month-detail-end-ar.png")
    }
}
