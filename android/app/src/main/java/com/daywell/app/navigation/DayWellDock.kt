package com.daywell.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.feature.goals.GOALS
import com.daywell.app.feature.profile.PROFILE

/** The centre action opens an existing flow without changing the selected tab. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayWellDock(route: String?, select: (String) -> Unit, record: (String) -> Unit) {
    if (route !in listOf(Routes.HOME, Routes.HISTORY, GOALS, PROFILE)) return
    var adding by rememberSaveable { mutableStateOf(false) }
    @Composable
    fun RowScope.DockTab(destination: String, icon: Int, label: Int) {
        NavigationBarItem(
            selected = destination == route,
            onClick = { select(destination) },
            icon = { Icon(painterResource(icon), null) },
            label = { Text(stringResource(label)) },
        )
    }
    NavigationBar {
        DockTab(Routes.HOME, R.drawable.ic_home, R.string.home)
        DockTab(Routes.HISTORY, R.drawable.ic_history, R.string.history)
        FloatingActionButton(
            onClick = { adding = true }, shape = CircleShape,
            modifier = Modifier.align(Alignment.CenterVertically).offset(y = (-12).dp),
            containerColor = MaterialTheme.colorScheme.primary,
        ) {
            Icon(painterResource(R.drawable.ic_dock_add), stringResource(R.string.dock_add), Modifier.size(30.dp))
        }
        DockTab(GOALS, R.drawable.ic_goals, R.string.goals_tab)
        DockTab(PROFILE, R.drawable.ic_profile, R.string.profile_title)
    }
    if (adding) {
        ModalBottomSheet(onDismissRequest = { adding = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.dock_question), style = MaterialTheme.typography.headlineSmall)
                RecordChoice(true) { adding = false; record(Routes.SLEEP) }
                RecordChoice(false) { adding = false; record(Routes.EXERCISE) }
                TextButton(onClick = { adding = false }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.profile_cancel))
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun RecordChoice(sleep: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large,
        color = if (sleep) colors.primaryContainer else colors.tertiaryContainer) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(painterResource(if (sleep) R.drawable.ic_dock_moon else R.drawable.ic_dock_run), null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(if (sleep) R.string.sleep else R.string.exercise),
                    style = MaterialTheme.typography.titleMedium)
                Text(stringResource(if (sleep) R.string.dock_sleep else R.string.dock_exercise),
                    style = MaterialTheme.typography.bodyMedium)
            }
            Icon(painterResource(R.drawable.ic_dock_next), null)
        }
    }
}
