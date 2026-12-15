package com.majek.hazmny.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.monthsetup.PAYDAY_OPTIONS

/**
 * The four onboarding steps of the approved design: a navy header with the step counter, «تخطي
 * الكل» and a four-segment bar, one card per step, and a footer with the primary action and the
 * step's own skip wording.
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    startStep: Int = 1,
    onFinished: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(startStep) { viewModel.load(startStep) }
    LaunchedEffect(state.finished) { if (state.finished) onFinished() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
            .testTag("onboarding")
    ) {
        OnboardingHeader(
            step = state.step,
            onSkipAll = viewModel::skipAll
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // A little more room at the bottom so the last envelope is never flush
                // against the «التالي» bar when the list is scrolled to its end.
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (state.step) {
                1 -> SalaryStep(
                    state = state,
                    onSalaryChange = viewModel::onSalaryChange,
                    onPaydayChange = viewModel::onPaydayChange
                )
                2 -> EnvelopeStep(
                    state = state,
                    onAmount = viewModel::onEnvelopeAmount,
                    onSuggest = viewModel::suggestSplit
                )
                3 -> ObligationStep(
                    state = state,
                    onName = viewModel::onObligationName,
                    onAmount = viewModel::onObligationAmount,
                    onAdd = viewModel::addObligation,
                    onRemove = viewModel::removeObligation
                )
                else -> InstallmentStep(
                    state = state,
                    onName = viewModel::onInstallmentName,
                    onAmount = viewModel::onInstallmentAmount,
                    onMonths = viewModel::onInstallmentMonths,
                    onAdd = viewModel::addInstallment,
                    onRemove = viewModel::removeInstallment
                )
            }

            state.error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = HazmnyColors.ExpenseOrange
                )
            }
        }

        OnboardingFooter(state = state, onNext = viewModel::next, onSkip = viewModel::skipStep)
    }
}

@Composable
private fun OnboardingHeader(step: Int, onSkipAll: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(
                Brush.horizontalGradient(listOf(HazmnyColors.NavyPrimary, HazmnyColors.NavyDeep))
            )
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClickLabel = "تخطي الكل") { onSkipAll() }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .testTag("onboarding-skip-all")
            ) {
                Text(
                    text = "تخطي الكل",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "خطوة $step من $ONBOARDING_STEPS",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = stepTitle(step),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stepSubtitle(step),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(ONBOARDING_STEPS) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (index < step) Color.White else Color.White.copy(alpha = 0.28f)
                        )
                )
            }
        }
    }
}

private fun stepTitle(step: Int): String = when (step) {
    1 -> "الراتب ويوم القبض"
    2 -> "وزّع الأظرف"
    3 -> "الالتزامات الشهرية"
    else -> "الأقساط"
}

private fun stepSubtitle(step: Int): String = when (step) {
    1 -> "من هنا يبدأ الشهر: بتقبض كام، وبيجي يوم كام."
    2 -> "كل ظرف بياخد كام من الراتب؟ الأرقام دي اقتراح — عدّلها زي ما تحب."
    3 -> "الحاجات الثابتة اللي بتتدفع كل شهر: نت، موبايل، كهربا، تأمين."
    else -> "لو بتدفع قسط على كارت المشتريات، سجّله هنا — هيفضل محسوب كل شهر لحد ما يخلص."
}

@Composable
private fun OnboardingFooter(
    state: OnboardingUiState,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(HazmnyColors.AppBackground)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        val enabled = !state.isSaving && (state.step != 1 || state.canSaveSalary)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (enabled) HazmnyColors.NavyPrimary else HazmnyColors.Disabled)
                .clickable(enabled = enabled, onClickLabel = primaryLabel(state.step)) { onNext() }
                .testTag("onboarding-next"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = primaryLabel(state.step),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClickLabel = skipLabel(state.step)) { onSkip() }
                .testTag("onboarding-skip-step"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = skipLabel(state.step),
                style = MaterialTheme.typography.labelLarge,
                color = HazmnyColors.BlueAccent
            )
        }
    }
}

private fun primaryLabel(step: Int): String =
    if (step >= ONBOARDING_STEPS) "يلا نشوف التطبيق" else "التالي"

private fun skipLabel(step: Int): String = when (step) {
    1 -> "تخطي الخطوة"
    2 -> "وزّعها بعدين"
    3 -> "مش دلوقتي"
    else -> "معنديش أقساط"
}

// ==================== Step 1 ====================

@Composable
private fun SalaryStep(
    state: OnboardingUiState,
    onSalaryChange: (String) -> Unit,
    onPaydayChange: (Int) -> Unit
) {
    SurfaceCard {
        Text(
            text = "الراتب (ج.م)",
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(HazmnyColors.AppBackground)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AmountField(
                value = state.salaryText,
                onValueChange = onSalaryChange,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = HazmnyColors.TextPrimary
                ),
                modifier = Modifier.weight(1f).testTag("onboarding-salary")
            )
            Text(
                text = "ج.م",
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "يوم القبض",
            style = MaterialTheme.typography.titleMedium,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(10.dp))
        // Twelve choices (21..31 and 1), six to a row.
        PAYDAY_OPTIONS.chunked(6).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { day ->
                    val selected = day == state.payday
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) HazmnyColors.NavyPrimary else HazmnyColors.AppBackground
                            )
                            .clickable(onClickLabel = "يوم $day") { onPaydayChange(day) }
                            .testTag("onboarding-payday-$day"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) Color.White else HazmnyColors.TextPrimary
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "بتقبض بين 21 و1 في الشهر — اختار يومك، والشهر بيتفتح ويتقفل لوحده.",
            style = MaterialTheme.typography.bodySmall,
            color = HazmnyColors.TextSecondary,
            textAlign = TextAlign.Start
        )
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Text(
            text = "البيانات دي بتتخزن على تليفونك بس.",
            style = MaterialTheme.typography.bodySmall,
            color = HazmnyColors.TextSecondary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Text(
            text = "مفيش حساب، ومفيش إيميل، ومفيش حاجة بتطلع بره الجهاز.",
            style = MaterialTheme.typography.bodySmall,
            color = HazmnyColors.TextSecondary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

// ==================== Step 2 ====================

@Composable
private fun EnvelopeStep(
    state: OnboardingUiState,
    onAmount: (Long, String) -> Unit,
    onSuggest: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "${state.envelopes.size} أظرف",
            style = MaterialTheme.typography.titleMedium,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(HazmnyColors.OnlineLight)
                .clickable(onClickLabel = "اقترح توزيع") { onSuggest() }
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("onboarding-suggest"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "اقترح توزيع",
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.BlueAccent
            )
        }
    }

    SurfaceCard {
        state.envelopes.forEachIndexed { index, row ->
            if (index > 0) Hairline()
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EnvelopeMark(index = index, iconKey = row.icon)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                AmountPill(
                    value = row.amountText,
                    onValueChange = { onAmount(row.envelopeId, it) },
                    modifier = Modifier.width(118.dp).testTag("onboarding-envelope-${row.envelopeId}")
                )
            }
        }

        Hairline()
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (state.splitBalanced) "✓ كله موزّع" else "فاضل ${formatPiastres(state.salaryPiastres - state.allocatedPiastres)} ج.م",
                style = MaterialTheme.typography.labelMedium,
                color = if (state.splitBalanced) HazmnyColors.IncomeGreen else HazmnyColors.ExpenseOrange
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "المخصص ${formatPiastres(state.allocatedPiastres)} من ${formatPiastres(state.salaryPiastres)} ج.م",
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
        }
    }
}

@Composable
private fun EnvelopeMark(index: Int, iconKey: String? = null) {
    val marks: List<Pair<ImageVector, Color>> = listOf(
        Icons.Filled.Home to HazmnyColors.OnlineLight,
        Icons.Filled.DirectionsCar to HazmnyColors.EnvelopeLight,
        Icons.Filled.Restaurant to HazmnyColors.UnpaidLight,
        Icons.Filled.Bolt to HazmnyColors.OnlineLight,
        Icons.Filled.School to HazmnyColors.InstallmentLight,
        Icons.Filled.Shield to HazmnyColors.RemainingLight,
        Icons.Filled.Person to HazmnyColors.UnpaidLight
    )
    // The envelope's own icon wins; the position marks are only the fallback for a row that
    // was saved before envelopes carried one.
    val chosen = com.majek.hazmny.ui.style.EnvelopeIconChoices.firstOrNull { it.first == iconKey }?.second
    val (icon, tint) = marks[index % marks.size]
    val drawn = chosen ?: icon
    Box(
        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(tint),
        contentAlignment = Alignment.Center
    ) {
        Icon(drawn, contentDescription = null, tint = HazmnyColors.NavyPrimary, modifier = Modifier.size(20.dp))
    }
}

// ==================== Step 3 ====================

@Composable
private fun ObligationStep(
    state: OnboardingUiState,
    onName: (Int, String) -> Unit,
    onAmount: (Int, String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (Int) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "${state.obligations.size} التزامات",
            style = MaterialTheme.typography.titleMedium,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(HazmnyColors.OnlineLight)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = "إجمالي ${formatPiastres(state.obligationsTotalPiastres)} ج.م",
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.BlueAccent
            )
        }
    }

    SurfaceCard {
        state.obligations.forEachIndexed { index, row ->
            if (index > 0) Hairline()
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { }
                ) {
                    AmountField(
                        value = row.name,
                        onValueChange = { onName(index, it) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = HazmnyColors.TextPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("onboarding-obligation-name-$index")
                    )
                }
                Spacer(Modifier.width(8.dp))
                AmountPill(
                    value = row.amountText,
                    onValueChange = { onAmount(index, it) },
                    modifier = Modifier.width(104.dp).testTag("onboarding-obligation-amount-$index")
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HazmnyColors.AppBackground)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "لسه",
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "احذف الالتزام") { onRemove(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = null,
                        tint = HazmnyColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (state.obligations.isNotEmpty()) Hairline()
        DashedAddRow(text = "ضيف التزام", onClick = { onAdd("") }, modifier = Modifier.testTag("onboarding-add-obligation"))

        Spacer(Modifier.height(10.dp))
        Text(
            text = "الالتزام يظهر في «الأون لاين» كل شهر، وتعلّم عليه مدفوع أول ما تدفعه.",
            style = MaterialTheme.typography.bodySmall,
            color = HazmnyColors.TextSecondary
        )
    }

    Text(
        text = "أفكار سريعة",
        style = MaterialTheme.typography.labelLarge,
        color = HazmnyColors.TextSecondary
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OBLIGATION_SUGGESTIONS.take(5).forEach { name ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(HazmnyColors.SurfaceWhite)
                    .border(1.dp, HazmnyColors.BarEdge, RoundedCornerShape(50))
                    .clickable(onClickLabel = "ضيف $name") { onAdd(name) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.TextPrimary
                )
            }
        }
    }
}

// ==================== Step 4 ====================

@Composable
private fun InstallmentStep(
    state: OnboardingUiState,
    onName: (Int, String) -> Unit,
    onAmount: (Int, String) -> Unit,
    onMonths: (Int, String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = if (state.installments.size == 1) "قسط واحد" else "${state.installments.size} أقساط",
            style = MaterialTheme.typography.titleMedium,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(HazmnyColors.OnlineLight)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = "${formatPiastres(state.installmentsTotalPiastres)} ج.م شهريًا",
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.BlueAccent
            )
        }
    }

    SurfaceCard {
        state.installments.forEachIndexed { index, row ->
            if (index > 0) Hairline()
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AmountField(
                        value = row.name,
                        onValueChange = { onName(index, it) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = HazmnyColors.TextPrimary),
                        modifier = Modifier.weight(1f).testTag("onboarding-installment-name-$index")
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClickLabel = "احذف القسط") { onRemove(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = null,
                            tint = HazmnyColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AmountPill(
                        value = row.amountText,
                        onValueChange = { onAmount(index, it) },
                        modifier = Modifier.width(104.dp).testTag("onboarding-installment-amount-$index")
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "لمدة",
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.TextSecondary
                    )
                    Spacer(Modifier.width(6.dp))
                    AmountPill(
                        value = row.monthsText,
                        onValueChange = { onMonths(index, it) },
                        suffix = "شهور",
                        modifier = Modifier.width(96.dp).testTag("onboarding-installment-months-$index")
                    )
                }
            }
        }

        if (state.installments.isNotEmpty()) Hairline()
        DashedAddRow(text = "ضيف قسط", onClick = { onAdd() }, modifier = Modifier.testTag("onboarding-add-installment"))
    }

    SurfaceCard {
        InstallmentNote(HazmnyColors.BlueAccent, "بيتخصم لوحده", "من مرتب كل شهر، من غير ما تفتكره.")
        Spacer(Modifier.height(8.dp))
        InstallmentNote(HazmnyColors.IncomeGreen, "بيقف في آخره", "بعد آخر شهر، ومش بيرجع الشهر اللي بعده.")
        Spacer(Modifier.height(8.dp))
        InstallmentNote(HazmnyColors.Amber, "بيان في الأون لاين كمان", "عشان تعرف المتبقي من مرتبك.")
    }
}

@Composable
private fun InstallmentNote(dot: Color, bold: String, rest: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.padding(top = 5.dp).size(8.dp).clip(CircleShape).background(dot)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = buildAnnotated(bold, rest),
            style = MaterialTheme.typography.bodySmall,
            color = HazmnyColors.TextSecondary
        )
    }
}

@Composable
private fun buildAnnotated(bold: String, rest: String) = androidx.compose.ui.text.buildAnnotatedString {
    withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = HazmnyColors.TextPrimary)) {
        append(bold)
    }
    append(" ")
    append(rest)
}

// ==================== Shared pieces ====================

@Composable
private fun SurfaceCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(HazmnyColors.SurfaceWhite)
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun Hairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(HazmnyColors.BarEdge.copy(alpha = 0.6f))
    )
}

@Composable
private fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    textStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(HazmnyColors.NavyPrimary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun AmountPill(
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String = "ج.م",
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(HazmnyColors.AppBackground)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AmountField(
            value = value,
            onValueChange = onValueChange,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = HazmnyColors.TextPrimary,
                textAlign = TextAlign.End
            ),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = suffix,
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.TextSecondary
        )
    }
}

@Composable
private fun DashedAddRow(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, HazmnyColors.BarEdge, RoundedCornerShape(14.dp))
            .clickable(onClickLabel = text) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Add,
                contentDescription = null,
                tint = HazmnyColors.BlueAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = HazmnyColors.BlueAccent
            )
        }
    }
}
