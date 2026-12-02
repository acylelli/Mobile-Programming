package com.example.routealarm.presentation.subscription

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routealarm.R
import com.example.routealarm.core.designsystem.component.AppCard
import com.example.routealarm.core.designsystem.component.BackHeader
import com.example.routealarm.core.designsystem.component.PrimaryButton
import com.example.routealarm.core.designsystem.component.ProAccentBadge
import com.example.routealarm.core.designsystem.component.SecondaryButton
import com.example.routealarm.core.designsystem.component.SectionLabel
import com.example.routealarm.core.designsystem.component.SurfaceCard
import com.example.routealarm.core.designsystem.component.TextLink
import com.example.routealarm.core.designsystem.theme.Radius
import com.example.routealarm.core.designsystem.theme.RouteAlarmTheme
import com.example.routealarm.core.designsystem.theme.Spacing
import com.example.routealarm.domain.model.Entitlement
import com.example.routealarm.domain.model.PlanLimits
import com.example.routealarm.domain.model.PlanType
import com.example.routealarm.domain.model.SubscriptionProduct
import com.example.routealarm.presentation.common.TimeFormat
import com.example.routealarm.presentation.common.wonText
import com.example.routealarm.presentation.settings.planName

@Composable
fun SubscriptionRoute(
    onBack: () -> Unit,
    onShowPaywall: () -> Unit,
    onOpenGroupPass: () -> Unit,
    viewModel: SubscriptionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SubscriptionScreen(
        state = state,
        onBack = onBack,
        onShowPaywall = onShowPaywall,
        onOpenGroupPass = onOpenGroupPass,
        onResetToFree = viewModel::resetToFree,
    )
}

/**
 * 구독 관리 — UI-F-003.
 * 현재 플랜과 결제 내역을 보여준다. PRO 는 토스페이먼츠로 산 기간제 이용권이라 자동 갱신·해지 절차가 없고,
 * 이용 종료일이 지나면 무료 플랜으로 바뀐다(일정은 그대로 남는다).
 */
@Composable
fun SubscriptionScreen(
    state: SubscriptionUiState,
    onBack: () -> Unit,
    onShowPaywall: () -> Unit,
    onOpenGroupPass: () -> Unit,
    onResetToFree: () -> Unit,
) {
    val colors = RouteAlarmTheme.colors
    val entitlement = state.entitlement
    Column(Modifier.fillMaxSize().background(colors.background)) {
        BackHeader(onBack = onBack, title = stringResource(R.string.settings_subscription))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen),
        ) {
            Spacer(Modifier.height(8.dp))
            SectionLabel(stringResource(R.string.subscription_current_plan))
            Spacer(Modifier.height(10.dp))
            CurrentPlanCard(state)

            if (state.isPro) {
                Spacer(Modifier.height(Spacing.lg))
                SectionLabel(stringResource(R.string.subscription_details))
                Spacer(Modifier.height(10.dp))
                SurfaceCard(Modifier.fillMaxWidth(), shape = Radius.group) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        entitlement.organization?.let { DetailRow(stringResource(R.string.group_pass_organization), it) }
                        entitlement.startedAt?.let { DetailRow(stringResource(R.string.subscription_started), TimeFormat.dottedDate(it)) }
                        if (entitlement.isPersonalSubscription) {
                            entitlement.expiresAt?.let {
                                // 기간제 이용권은 결제한 기간이 끝나면 무료 플랜이 된다.
                                DetailRow(stringResource(R.string.subscription_valid_until), TimeFormat.dottedDate(it))
                            }
                            DetailRow(stringResource(R.string.subscription_price), priceText(entitlement))
                            DetailRow(
                                stringResource(R.string.subscription_auto_renew),
                                stringResource(R.string.subscription_auto_renew_none),
                            )
                        } else {
                            entitlement.expiresAt?.let {
                                // 이용 종료 시각은 마지막 날의 자정이므로 하루 전 날짜를 보여준다.
                                DetailRow(stringResource(R.string.subscription_valid_until), TimeFormat.dottedDate(it.minusSeconds(1)))
                            }
                        }
                    }
                }
            }

            // 결제 내역
            Spacer(Modifier.height(Spacing.lg))
            SectionLabel(stringResource(R.string.subscription_history))
            Spacer(Modifier.height(10.dp))
            PaymentHistory(state)

            Spacer(Modifier.height(Spacing.lg))
            if (!state.isPro) {
                SecondaryButton(stringResource(R.string.settings_group_pass), onClick = onOpenGroupPass, modifier = Modifier.fillMaxWidth())
            }
            if (state.isPro) {
                // 테스트 결제·테스트 이용권을 다시 해 볼 수 있도록 무료 플랜으로 되돌린다.
                Spacer(Modifier.height(8.dp))
                TextLink(stringResource(R.string.subscription_reset_test), onClick = onResetToFree, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            Spacer(Modifier.height(Spacing.lg))
        }
        if (!state.isPro) {
            PrimaryButton(
                text = stringResource(R.string.subscription_buy_pro),
                onClick = onShowPaywall,
                modifier = Modifier.fillMaxWidth().padding(start = Spacing.screen, end = Spacing.screen, top = 8.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun CurrentPlanCard(state: SubscriptionUiState) {
    val colors = RouteAlarmTheme.colors
    val entitlement = state.entitlement
    AppCard(Modifier.fillMaxWidth(), selected = state.isPro) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    planName(entitlement, state.isPro),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.width(10.dp))
                if (state.isPro) ProAccentBadge()
            }
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    !state.isPro -> stringResource(R.string.subscription_free_body, PlanLimits.FREE_SCHEDULE_LIMIT)
                    entitlement.plan == PlanType.GROUP_PASS -> stringResource(R.string.subscription_group_body, entitlement.organization.orEmpty())
                    else -> stringResource(R.string.subscription_pro_body)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun PaymentHistory(state: SubscriptionUiState) {
    val colors = RouteAlarmTheme.colors
    val entitlement = state.entitlement
    val startedAt = entitlement.startedAt
    if (!state.isPro || startedAt == null) {
        Text(stringResource(R.string.subscription_history_empty), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        return
    }
    SurfaceCard(Modifier.fillMaxWidth(), shape = Radius.group) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (entitlement.plan == PlanType.GROUP_PASS) {
                HistoryRow(TimeFormat.dottedDate(startedAt), stringResource(R.string.subscription_history_group), stringResource(R.string.subscription_history_paid_by_group))
            } else {
                val title = if (entitlement.plan == PlanType.PRO_YEARLY) R.string.subscription_history_yearly else R.string.subscription_history_monthly
                HistoryRow(TimeFormat.dottedDate(startedAt), stringResource(title), priceText(entitlement))
            }
        }
    }
}

@Composable
private fun HistoryRow(date: String, title: String, amount: String, muted: Boolean = false) {
    val colors = RouteAlarmTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (muted) colors.textSecondary else colors.textPrimary)
            Text(date, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
        }
        Text(amount, style = MaterialTheme.typography.titleSmall, color = if (muted) colors.textSecondary else colors.textPrimary)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val colors = RouteAlarmTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun priceText(entitlement: Entitlement): String = when (entitlement.plan) {
    PlanType.PRO_YEARLY -> stringResource(R.string.subscription_price_yearly, TimeFormat.amount(SubscriptionProduct.YEARLY.priceWon))
    PlanType.PRO_MONTHLY -> stringResource(R.string.subscription_price_monthly, TimeFormat.amount(SubscriptionProduct.MONTHLY.priceWon))
    else -> wonText(0)
}
