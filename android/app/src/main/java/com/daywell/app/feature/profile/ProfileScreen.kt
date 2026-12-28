package com.daywell.app.feature.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.ui.components.*
import com.daywell.app.ui.theme.DayWellSpacing

/** @author A */
@Composable
internal fun ProfileScreen(model: ProfileViewModel, onLogout: () -> Unit) {
    val panel = model.panel
    val editing = panel == ProfilePanel.Details
    val back = { model.open(ProfilePanel.Overview) }
    BackHandler(enabled = editing) { back() }
    val title = when (panel) {
        ProfilePanel.Details -> R.string.profile_edit
        else -> R.string.profile_title
    }
    Column(
        Modifier.fillMaxSize().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DayWellTopBar(
            title, onBack = if (editing) back else null, enabled = !model.busy,
            modifier = Modifier.widthIn(max = DayWellSpacing.maxContentWidth).padding(horizontal = DayWellSpacing.screenHorizontal)
                .padding(top = if (editing) 0.dp else DayWellSpacing.screenTop),
        ) {
            if (!editing && model.profile != null) {
                DayWellTextButton(stringResource(R.string.profile_edit),
                    onClick = { model.open(ProfilePanel.Details) }, enabled = !model.busy)
            }
        }
        val profile = model.profile
        if (model.busy && !editing) LinearProgressIndicator(Modifier.fillMaxWidth())
        key(if (editing) panel else ProfilePanel.Overview) {
            Column(
                Modifier.widthIn(max = DayWellSpacing.maxContentWidth).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = DayWellSpacing.screenHorizontal)
                    .padding(top = DayWellSpacing.fieldGap, bottom = DayWellSpacing.screenBottom),
                verticalArrangement = Arrangement.spacedBy(DayWellSpacing.fieldGap),
            ) {
                when {
                    panel == ProfilePanel.Details && profile != null ->
                        ProfileEditor(profile.details, model.busy, model.error, model::save)
                    else -> {
                        if (profile != null) DayWellPanel { ProfileSummary(profile) }
                        if (model.error != null && panel == ProfilePanel.Overview) {
                            DayWellRetry(stringResource(model.error!!), model::reload)
                        }
                        if (profile != null) DayWellPanel {
                            Text(stringResource(R.string.profile_account), style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DayWellSpacing.iconGap)) {
                                Text(stringResource(R.string.profile_other_sessions), Modifier.weight(1f))
                                Text(profile.otherSessions.toString(), fontWeight = FontWeight.SemiBold)
                            }
                            if (profile.otherSessions > 0) {
                                DayWellTextButton(stringResource(R.string.profile_end_sessions),
                                    onClick = { model.open(ProfilePanel.OtherSessions) })
                            }
                        }
                        if (!model.busy) {
                            DayWellOutlinedButton(stringResource(R.string.profile_logout), onLogout)
                        }
                    }
                }
            }
        }
    }
    if (panel == ProfilePanel.OtherSessions) {
        val cancel = { model.open(ProfilePanel.Overview) }
        DayWellDialog(
            title = R.string.profile_end_confirm, confirm = R.string.profile_end_sessions,
            cancel = R.string.profile_cancel, onDismiss = cancel, onConfirm = model::signOutOthers,
            canConfirm = !model.busy, canDismiss = !model.busy, destructive = true,
        ) { Text(stringResource(model.error ?: R.string.profile_end_body)) }
    }
}

/** @author A */
@Composable
private fun ProfileSummary(profile: Profile) {
    val details = profile.details
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ProfileAvatar(details.avatar, Modifier.size(96.dp))
        Spacer(Modifier.height(DayWellSpacing.cardGap))
        Text(
            details.displayName ?: profile.email.substringBefore('@'),
            style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
        )
        Text(profile.email, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center)
        HorizontalDivider(Modifier.padding(vertical = DayWellSpacing.cardPadding))
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(DayWellSpacing.cardGap)) {
            Stat(R.string.profile_birth, details.birthYear?.toString())
            Stat(R.string.profile_height, details.heightCm?.let { stringResource(R.string.profile_height_unit, it) })
            Stat(R.string.profile_weight, details.weightKg?.let {
                stringResource(R.string.profile_weight_unit, it.toString().removeSuffix(".0"))
            })
        }
    }
}

/** @author A */
@Composable
private fun Stat(label: Int, value: String?) {
    Column(Modifier.widthIn(min = 80.dp).padding(horizontal = DayWellSpacing.compact),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value ?: stringResource(R.string.profile_empty), style = MaterialTheme.typography.titleMedium,
            color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
    }
}
