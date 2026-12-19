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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.feature.goals.DailyGoals
import com.daywell.app.feature.goals.GoalsEditor
import com.daywell.app.feature.goals.goalLabel

/** @author A */
@Composable
internal fun ProfileScreen(model: ProfileViewModel, onBack: () -> Unit, onLogout: () -> Unit) {
    val panel = model.panel
    val editing = panel == ProfilePanel.Details || panel == ProfilePanel.Goals
    val back = { if (editing) model.open(ProfilePanel.Overview) else onBack() }
    BackHandler(enabled = editing) { back() }
    val title = when (panel) {
        ProfilePanel.Details -> R.string.profile_edit
        ProfilePanel.Goals -> R.string.goals_title
        else -> R.string.profile_title
    }
    Column(
        Modifier.fillMaxSize().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back, enabled = !editing || !model.busy) {
                Icon(painterResource(R.drawable.ic_profile_back), stringResource(R.string.back))
            }
            Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            if (!editing && model.profile != null) {
                TextButton(onClick = { model.open(ProfilePanel.Details) }, enabled = !model.busy) {
                    Text(stringResource(R.string.profile_edit))
                }
            }
        }
        val profile = model.profile
        val goals = model.goals
        if (model.busy && !editing) LinearProgressIndicator(Modifier.fillMaxWidth())
        key(if (editing) panel else ProfilePanel.Overview) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when {
                    panel == ProfilePanel.Details && profile != null ->
                        ProfileEditor(profile.details, model.busy, model.error, model::save)
                    panel == ProfilePanel.Goals && goals != null ->
                        GoalsEditor(goals, model.busy, model.error, model::saveGoals)
                    else -> {
                        if (profile != null) ProfileSummary(profile)
                        if (goals != null) GoalSummary(goals) { model.open(ProfilePanel.Goals) }
                        if (model.error != null && panel == ProfilePanel.Overview) {
                            Text(stringResource(model.error!!), color = MaterialTheme.colorScheme.error)
                            OutlinedButton(onClick = model::reload) { Text(stringResource(R.string.auth_retry)) }
                        }
                        if (profile != null) {
                            HorizontalDivider()
                            Text(stringResource(R.string.profile_account), style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.profile_other_sessions), Modifier.weight(1f))
                                Text(profile.otherSessions.toString(), fontWeight = FontWeight.SemiBold)
                            }
                            if (profile.otherSessions > 0) {
                                TextButton(onClick = { model.open(ProfilePanel.OtherSessions) }) {
                                    Text(stringResource(R.string.profile_end_sessions))
                                }
                            }
                        }
                        if (!model.busy) {
                            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.profile_logout))
                            }
                        }
                    }
                }
            }
        }
    }
    if (panel == ProfilePanel.OtherSessions) {
        val cancel = { model.open(ProfilePanel.Overview) }
        AlertDialog(
            onDismissRequest = cancel,
            title = { Text(stringResource(R.string.profile_end_confirm)) },
            text = { Text(stringResource(model.error ?: R.string.profile_end_body)) },
            confirmButton = {
                TextButton(onClick = model::signOutOthers, enabled = !model.busy) {
                    Text(stringResource(R.string.profile_end_sessions))
                }
            },
            dismissButton = {
                TextButton(onClick = cancel, enabled = !model.busy) { Text(stringResource(R.string.profile_cancel)) }
            },
        )
    }
}

/** @author A */
@Composable
private fun ProfileSummary(profile: Profile) {
    val details = profile.details
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ProfileAvatar(details.avatar, Modifier.size(96.dp))
        Spacer(Modifier.height(10.dp))
        Text(
            details.displayName ?: profile.email.substringBefore('@'),
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold,
        )
        Text(profile.email, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth()) {
            Stat(R.string.profile_birth, details.birthYear?.toString())
            Stat(R.string.profile_height, details.heightCm?.let { stringResource(R.string.profile_height_unit, it) })
            Stat(R.string.profile_weight, details.weightKg?.let {
                stringResource(R.string.profile_weight_unit, it.toString().removeSuffix(".0"))
            })
        }
        Spacer(Modifier.height(20.dp))
        HorizontalDivider()
    }
}

/** @author A */
@Composable
private fun RowScope.Stat(label: Int, value: String?) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value ?: "—", style = MaterialTheme.typography.titleMedium)
    }
}

/** @author A */
@Composable
private fun GoalSummary(goals: DailyGoals, edit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.goals_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = edit) { Text(stringResource(R.string.goals_edit)) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GoalTile(R.string.sleep, goalLabel(goals.sleepMin, true), true, edit)
        GoalTile(R.string.exercise, goalLabel(goals.exerciseMin, false), false, edit)
    }
    Spacer(Modifier.height(2.dp))
}

/** @author A */
@Composable
private fun RowScope.GoalTile(label: Int, value: String, sleep: Boolean, edit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = edit, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.large,
        color = if (sleep) colors.primaryContainer else colors.tertiaryContainer,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
