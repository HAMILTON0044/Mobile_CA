package com.daywell.app.feature.exercise

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.daywell.app.R
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.recordToday
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.navigation.LocalRecordApi
import kotlinx.coroutines.CancellationException

/** @author C. Scoped to the signed-in user's graph, including the nested detail screens. */
@Composable
internal fun ExerciseNavigation(onBack: () -> Unit, goals: GoalsApi? = null) {
    val api = LocalRecordApi.current
    val nav = rememberNavController()
    val showList: () -> Unit = {
        nav.navigate("records") { popUpTo(nav.graph.id) { inclusive = false } }
    }
    NavHost(nav, startDestination = "new") {
        composable("new") {
            ExerciseScreen(
                onBack = { if (nav.previousBackStackEntry != null) nav.popBackStack() else onBack() },
                api = api, recordId = null, onSaved = showList, onHistory = showList
            )
        }
        composable("records") {
            ExerciseList(api, goals, onBack, { nav.navigate("new") }, { nav.navigate("detail/$it") })
        }
        composable("detail/{id}") { entry ->
            ExerciseScreen(
                onBack = { nav.popBackStack() }, api = api,
                recordId = requireNotNull(entry.arguments?.getString("id")).toLong(),
                onSaved = showList
            )
        }
    }
}

/** @author C. Exercise-only list; the shared history can also open ExerciseScreen by record ID. */
@Composable
private fun ExerciseList(api: RecordApi, goals: GoalsApi?, back: () -> Unit, add: () -> Unit, open: (Long) -> Unit) {
    var rows by remember { mutableStateOf<List<WellnessRecord>?>(null) }
    var error by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }

    var target by remember(refresh) { mutableStateOf<Int?>(null) }
    var goalLoaded by remember(refresh) { mutableStateOf(false) }
    // The signed-in graph owns the Retrofit proxy. Only reload on entry or explicit refresh.
    LaunchedEffect(refresh) {
        try {
            goals?.read()?.body()?.let {
                target = it.exerciseMin
                goalLoaded = true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: java.io.IOException) {
            // Keep the log usable when goals are unavailable.
        } catch (_: com.google.gson.JsonParseException) {
            // A malformed goal must not prevent viewing records.
        }
    }
    var cursor by remember(refresh) { mutableStateOf<String?>(null) }
    var pageRequest by remember(refresh) { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(refresh, pageRequest) {
        loading = true
        error = 0
        if (cursor == null) rows = null
        try {
            val response = api.listRecords(kind = RecordKind.EXERCISE, cursor = cursor, limit = 30)
            if (response.code() == 401) {
                error = R.string.ex_session
                return@LaunchedEffect
            }
            check(response.isSuccessful)
            val page = requireNotNull(response.body())
            check(page.nextCursor == null || page.nextCursor != cursor)
            rows = (rows.orEmpty() + page.items).distinctBy { it.id }
            cursor = page.nextCursor
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = R.string.ex_network
        } finally {
            loading = false
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = back) { Text(stringResource(R.string.back)) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { refresh++ }, enabled = !loading) { Text(stringResource(R.string.ex_reload)) }
        }
        Text(stringResource(R.string.ex_history), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        val listModifier = if (rows == null) Modifier else Modifier.testTag("recordsReady")
        val incompleteDay = rows?.lastOrNull()?.recordDay?.takeIf { cursor != null }
        val today = recordToday().toString()
        val groups = remember(rows) { rows.orEmpty().groupBy { it.recordDay } }
        LazyColumn(listModifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (rows != null && (incompleteDay == null || incompleteDay < today)) {
                item { ExerciseProgress(groups[today].orEmpty().sumOf { it.durationMin }, target, goalLoaded) }
            }
            when {
                rows == null -> Unit
                rows.isNullOrEmpty() -> item { Text(stringResource(R.string.ex_empty), Modifier.padding(vertical = 16.dp)) }
                else -> groups.forEach { (day, group) ->
                    item {
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                            Text(day, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (day != incompleteDay) Text(stringResource(R.string.ex_minutes, group.sumOf { it.durationMin }),
                                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    items(group, key = { it.id }) { record ->
                        FilledTonalButton(
                            onClick = { open(record.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(record.activity.orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.ex_minutes, record.durationMin))
                        }
                    }
                }
            }
            if (error != 0) item { Text(stringResource(error), color = MaterialTheme.colorScheme.error) }
            if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            else if (cursor != null) item {
                TextButton(onClick = { pageRequest++ }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (error == 0) R.string.ex_more else R.string.ex_reload))
                }
            }
        }
        Button(onClick = add, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 52.dp)) {
            Text(stringResource(R.string.ex_add))
        }
    }
}

@Composable
private fun ExerciseProgress(total: Int, target: Int?, goalLoaded: Boolean) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.ex_goal), style = MaterialTheme.typography.titleMedium)
            if (target != null && target > 0) {
                Text(stringResource(R.string.ex_progress, total, target), style = MaterialTheme.typography.headlineMedium)
                LinearProgressIndicator(progress = { (total.toFloat() / target).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp))
                Text(if (total >= target) stringResource(R.string.ex_reached)
                    else stringResource(R.string.ex_remaining, target - total))
            } else {
                Text(stringResource(R.string.ex_minutes, total), style = MaterialTheme.typography.headlineMedium)
                if (goalLoaded) Text(stringResource(R.string.ex_no_goal))
            }
        }
    }
}
