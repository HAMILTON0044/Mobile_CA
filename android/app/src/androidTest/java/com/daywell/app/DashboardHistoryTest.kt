package com.daywell.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.RecordPage
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.AuthApi
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.network.SessionApis
import com.daywell.app.core.recordToday
import com.daywell.app.feature.exercise.ExerciseForm
import com.daywell.app.feature.exercise.ExerciseSummary
import com.daywell.app.feature.goals.GOALS
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.feature.profile.ProfileApi
import com.daywell.app.navigation.LocalRecordApi
import com.daywell.app.navigation.Routes
import com.daywell.app.navigation.SignedInNavigation
import com.daywell.app.navigation.selectTab
import com.daywell.app.ui.theme.DayWellTheme
import com.google.gson.Gson
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** All requests terminate in the fixture. No account or network is needed. @author D */
class DashboardHistoryTest {
    @get:Rule val ui = createComposeRule()
    @Volatile private var savedChat = false
    private val duration = AtomicInteger(30)
    private val goalReads = AtomicInteger()
    private val dayReads = AtomicInteger()
    @Volatile private var failDayRead = false

    private fun fixture(): SessionApis {
        val gson = Gson()
        val day = recordToday()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val run = WellnessRecord(3, 1, RecordKind.EXERCISE, day.toString(), duration.get(), "Running", "Park")
            val walk = run.copy(id = 2, activity = "Walking", durationMin = 45)
            val sleep = run.copy(id = 1, kind = RecordKind.SLEEP, activity = null, durationMin = 390)
            val body = when (request.url.encodedPath) {
                "/chat/messages" -> {
                    savedChat = true
                    """{"reply":"Fixture answer","sessionId":"sample","id":1}"""
                }
                "/chat/sessions" -> if (savedChat)
                    """[{"sessionId":"sample","title":"My test question","lastId":1}]""" else "[]"
                "/chat/sessions/sample" -> if (request.method == "DELETE") {
                    savedChat = false
                    ""
                } else """[{"id":1,"question":"My test question","answer":"Fixture answer"}]"""
                "/profile" -> """{"email":"user@example.com","details":{"displayName":"Alex","avatar":"dawn"},"otherSessions":0}"""
                "/goals" -> {
                    goalReads.incrementAndGet()
                    """{"sleepMin":480,"exerciseMin":90}"""
                }
                "/records/3" -> gson.toJson(run)
                "/records" -> {
                    if (request.url.queryParameter("from") != null) {
                        dayReads.incrementAndGet()
                        if (failDayRead) throw java.io.IOException("Offline")
                    }
                    val page = when {
                        request.url.queryParameter("cursor") == "more" -> RecordPage(listOf(walk, sleep), null)
                        request.url.queryParameter("limit") == "20" -> RecordPage(listOf(run, walk), "more")
                        else -> RecordPage(listOf(run, walk, sleep), null)
                    }
                    gson.toJson(page)
                }
                else -> error("Unexpected request")
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(body.toResponseBody("application/json".toMediaType())).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://daywell.invalid/").client(client)
            .addConverterFactory(GsonConverterFactory.create()).build()
        return SessionApis(api.create(AuthApi::class.java), api.create(RecordApi::class.java),
            api.create(ProfileApi::class.java), api.create(GoalsApi::class.java),
            api.create(com.daywell.app.feature.chat.ChatApi::class.java))
    }

    private fun awaitText(text: String) {
        ui.waitUntil(10_000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Exercise the signed-in layout without changing the Pixel's density or theme. @author D */
    @Test fun narrowDashboardStacksCardsAndKeepsChatActionsReachable() {
        val apis = fixture()
        ui.setContent {
            CompositionLocalProvider(
                LocalRecordApi provides apis.records,
                LocalDensity provides Density(LocalDensity.current.density, 1.3f),
            ) {
                DayWellTheme(darkTheme = true) {
                    Box(Modifier.width(320.dp)) { SignedInNavigation(apis) {} }
                }
            }
        }
        awaitText("75 min")
        val sleep = ui.onNodeWithContentDescription("Log sleep").fetchSemanticsNode().positionInRoot
        val exercise = ui.onNodeWithContentDescription("Add exercise").fetchSemanticsNode().positionInRoot
        org.junit.Assert.assertTrue(exercise.y > sleep.y)
        ui.onNodeWithText("DayWell AI").performScrollTo().performClick()
        awaitText("How can I help?")
        ui.onNodeWithContentDescription("New chat").assertIsDisplayed().assertHasClickAction()
        ui.onNodeWithContentDescription("Chat history").assertIsDisplayed().assertHasClickAction()
        ui.onNodeWithTag("chat_input").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        awaitText("75 min")
    }

    /** @author lycalyc */
    @Test fun chatRestoresAndKeepsNewChatSeparate() {
        val apis = fixture()
        ui.setContent {
            DayWellTheme {
                CompositionLocalProvider(LocalRecordApi provides apis.records) { SignedInNavigation(apis) {} }
            }
        }
        awaitText("75 min")
        ui.onNodeWithText("DayWell AI").performScrollTo().performClick()
        awaitText("How can I help?")
        val send = ui.onNodeWithContentDescription("Send message")
        send.assertIsNotEnabled()
        ui.onNodeWithText("How do I set a realistic goal?").performScrollTo().performClick()
        val input = ui.onNodeWithTag("chat_input")
        input.assertTextContains("How do I set a realistic goal?")
        input.performTextReplacement("   ")
        send.assertIsNotEnabled()
        input.performTextReplacement("My test question")
        send.performClick()
        awaitText("Fixture answer")
        ui.onNodeWithText("My test question").assertExists()
        send.assertIsNotEnabled()
        ui.onNodeWithContentDescription("Back").performClick()
        awaitText("75 min")
        ui.onNodeWithText("DayWell AI").performScrollTo().performClick()
        awaitText("Fixture answer")
        ui.onNodeWithText("New chat").performClick()
        awaitText("How can I help?")
        ui.onNodeWithText("My test question").assertDoesNotExist()
        ui.onNodeWithContentDescription("Chat history").performClick()
        ui.onNodeWithText("My test question").performClick()
        awaitText("Fixture answer")
        ui.onNodeWithContentDescription("Chat history").performClick()
        ui.onNodeWithText("Delete current chat").performClick()
        ui.onNodeWithText("Cancel").performClick()
        ui.onNodeWithText("Fixture answer").assertExists()
        ui.onNodeWithContentDescription("Chat history").performClick()
        ui.onNodeWithText("Delete current chat").performClick()
        ui.onNodeWithText("Delete").performClick()
        awaitText("How can I help?")
        ui.onNodeWithContentDescription("Chat history").performClick()
        awaitText("No saved conversations yet.")
    }

    @Test fun homeReturnsToDashboardAfterGoalsAndTabSwitches() {
        lateinit var nav: NavHostController
        ui.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = Routes.HOME) {
                composable(Routes.HOME) {}
                composable(Routes.EXERCISE) {}
                composable(Routes.SLEEP) {}
                composable(GOALS) {}
                composable(Routes.HISTORY) {}
            }
        }
        ui.runOnIdle {
            nav.navigate(Routes.EXERCISE)
            nav.navigate(GOALS)
            nav.selectTab(Routes.HOME)
            assertEquals(Routes.HOME, nav.currentDestination?.route)

            nav.navigate(Routes.SLEEP)
            nav.navigate(GOALS)
            nav.selectTab(Routes.HISTORY)
            assertEquals(Routes.HISTORY, nav.currentDestination?.route)
            nav.selectTab(Routes.HOME)
            assertEquals(Routes.HOME, nav.currentDestination?.route)
        }
    }

    /** @author D. Use real Retrofit proxies so an unstable effect key triggers the regression. */
    @Test fun exercisePreviewOnlyReloadsOnDateChangeOrExplicitRetry() {
        val apis = fixture()
        val form = mutableStateOf(ExerciseForm())
        ui.setContent {
            DayWellTheme {
                ExerciseSummary(form.value, null, apis.records, apis.goals, true, null)
            }
        }
        awaitText("Day total · 75 / 90 min")
        ui.runOnIdle { form.value = form.value.copy(activity = "Running", minutes = "15") }
        awaitText("Day total · 90 / 90 min")
        ui.runOnIdle { form.value = form.value.copy(minutes = "30", note = "Park") }
        awaitText("Day total · 105 / 90 min")
        assertEquals(1, goalReads.get())
        assertEquals(1, dayReads.get())

        failDayRead = true
        ui.runOnIdle { form.value = form.value.copy(day = form.value.day.minusDays(1)) }
        awaitText("Try again")
        assertEquals(2, goalReads.get())
        assertEquals(2, dayReads.get())

        failDayRead = false
        ui.onNodeWithText("Try again").performClick()
        awaitText("Day total · 30 / 90 min")
        assertEquals(3, goalReads.get())
        assertEquals(3, dayReads.get())
    }

    @Test fun exerciseEntryShowsTheSharedToolbarAndPreviewsTheDayWithoutSaving() {
        val apis = fixture()
        ui.setContent {
            DayWellTheme {
                CompositionLocalProvider(LocalRecordApi provides apis.records) { SignedInNavigation(apis) {} }
            }
        }
        awaitText("75 min")
        ui.onNodeWithContentDescription("Add exercise").performClick()
        awaitText("Log exercise")
        ui.onNodeWithContentDescription("Back").assertHasClickAction()
        ui.onNodeWithText("History").assertHasClickAction()
        ui.onNodeWithText("Save exercise").assertIsNotEnabled()
        ui.onNodeWithTag("activity").performTextInput("Walking")
        ui.onNodeWithTag("minutes").performTextInput("15")
        awaitText("Day total · 90 / 90 min")
        ui.onNodeWithText("Save exercise").assertIsEnabled()
        ui.onNodeWithText("History").performClick()
        ui.onNodeWithText("Keep editing").performClick()
        ui.onNodeWithTag("minutes").assertTextContains("15")
    }

    @Test fun overviewOpensHistoryAndRefreshesOnReturnFromExercise() {
        val apis = fixture()
        ui.setContent {
            DayWellTheme {
                CompositionLocalProvider(LocalRecordApi provides apis.records) { SignedInNavigation(apis) {} }
            }
        }

        awaitText("75 min")
        ui.onAllNodesWithText("6 h 30 min")[0].assertIsDisplayed()
        ui.onNodeWithText("View all").performClick()
        awaitText("Load more")
        ui.onNodeWithText("Load more").performClick()
        awaitText("6 h 30 min")
        ui.onAllNodesWithText("Walking").assertCountEquals(1)
        ui.onNodeWithText("Running").performClick()
        awaitText("Delete")
        ui.onNodeWithText("Exercise details").assertIsDisplayed()
        duration.set(35)
        ui.onNodeWithContentDescription("Back").performClick()
        awaitText("35 min")
        ui.onNodeWithText("Running").assertIsDisplayed()
        ui.onNodeWithText("30 min").assertDoesNotExist()
    }
}
