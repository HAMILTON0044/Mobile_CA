package com.daywell.app.feature.profile

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

internal const val PROFILE = "profile"

/** @author A */
internal fun NavGraphBuilder.profileDestination(
    profile: ProfileApi, onLogout: () -> Unit,
) {
    composable(PROFILE) {
        val model = viewModel { ProfileViewModel(profile) }
        ProfileScreen(model, onLogout)
    }
}
