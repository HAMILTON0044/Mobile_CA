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
import com.daywell.app.navigation.LocalRecordApi
import kotlinx.coroutines.CancellationException

/** @author C. Scoped to the signed-in user's graph, including the nested detail screens. */
@Composable
internal fun ExerciseNavigation(onBack: () -> Unit) {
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
            ExerciseList(api, onBack, { nav.navigate("new") }, { nav.navigate("detail/$it") })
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
private fun ExerciseList(api: RecordApi, back: () -> Unit, add: () -> Unit, open: (Long) -> Unit) {
    var rows by remember { mutableStateOf<List<WellnessRecord>?>(null) }
    var error by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }

    // The signed-in graph already owns this client's lifetime. Only explicit reloads repeat the query.
    LaunchedEffect(refresh) {
        error = 0
        rows = null
        try {
            val all = mutableListOf<WellnessRecord>()
            var cursor: String? = null
            val seen = mutableSetOf<String>()
            do {
                val response = api.listRecords(kind = RecordKind.EXERCISE, cursor = cursor, limit = 100)
                if (response.code() == 401) {
                    error = R.string.ex_session
                    return@LaunchedEffect
                }
                check(response.isSuccessful)
                val page = requireNotNull(response.body())
                all.addAll(page.items)
                cursor = page.nextCursor
                check(cursor == null || seen.add(cursor))
            } while (cursor != null)
            rows = all
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = R.string.ex_network
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = back) { Text(stringResource(R.string.back)) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { refresh++ }) { Text(stringResource(R.string.ex_reload)) }
        }
        Text(stringResource(R.string.ex_history), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        val listModifier = if (rows == null) Modifier else Modifier.testTag("recordsReady")
        LazyColumn(listModifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                error != 0 -> item { Text(stringResource(error), color = MaterialTheme.colorScheme.error) }
                rows == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                rows.isNullOrEmpty() -> item { Text(stringResource(R.string.ex_empty)) }
                else -> rows.orEmpty().groupBy { it.recordDay }.forEach { (day, group) ->
                    item {
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                            Text(day, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(stringResource(R.string.ex_minutes, group.sumOf { it.durationMin }),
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
        }
        Button(onClick = add, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 52.dp)) {
            Text(stringResource(R.string.ex_add))
        }
    }
}
