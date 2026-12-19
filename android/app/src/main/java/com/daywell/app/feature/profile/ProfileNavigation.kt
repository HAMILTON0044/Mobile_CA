package com.daywell.app.feature.profile

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.daywell.app.R
import com.daywell.app.feature.goals.GoalsApi

private const val PROFILE = "profile"

/** Temporary entry while the dashboard is under development. @author A */
@Composable
internal fun RowScope.ProfileEntry(nav: NavController) {
    NavigationBarItem(
        selected = false,
        onClick = { nav.navigate(PROFILE) { launchSingleTop = true } },
        icon = { Icon(painterResource(R.drawable.ic_profile), contentDescription = null) },
        label = { Text(stringResource(R.string.profile_title)) },
    )
}

/** @author A */
internal fun NavGraphBuilder.profileDestination(
    nav: NavController, profile: ProfileApi, goals: GoalsApi, onLogout: () -> Unit,
) {
    composable(PROFILE) {
        val model = viewModel { ProfileViewModel(profile, goals) }
        ProfileScreen(model, onBack = { nav.popBackStack() }, onLogout = onLogout)
    }
}
