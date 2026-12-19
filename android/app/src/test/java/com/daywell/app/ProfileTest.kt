package com.daywell.app

import com.daywell.app.core.network.ApiClient
import com.daywell.app.feature.goals.DailyGoals
import com.daywell.app.feature.goals.GoalDraft
import com.daywell.app.feature.profile.ProfileFields
import com.daywell.app.feature.profile.validWeight
import com.google.gson.JsonParser
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue

/** @author A */
class ProfileTest {
    @Test
    fun clearingOneGoalDoesNotChangeTheOther() {
        val draft = GoalDraft("", "", "35")
        assertNull(draft.sleep)
        assertFalse(draft.badSleep)
        assertEquals(35, draft.activity)
        val sleepOnly = GoalDraft("7", "45", "")
        assertEquals(465, sleepOnly.sleep)
        assertNull(sleepOnly.activity)
        assertFalse(sleepOnly.badExercise)
    }

    @Test
    fun boundsMatchTheDailyMinuteContract() {
        assertEquals(1, GoalDraft("", "1", "").sleep)
        assertEquals(1440, GoalDraft("24", "", "").sleep)
        assertTrue(GoalDraft("24", "1", "").badSleep)
        assertTrue(GoalDraft("7", "60", "").badSleep)
        assertTrue(GoalDraft("", "0", "30").badSleep)
        assertTrue(GoalDraft("", "", "0").badExercise)
        assertTrue(GoalDraft("", "", "1441").badExercise)
        assertTrue(GoalDraft("999999999999", "0", "").badSleep)
    }

    @Test
    fun weightCanBeUnsetOrUseOneDecimalPlace() {
        assertTrue(validWeight(""))
        assertTrue(validWeight("65.1"))
        assertFalse(validWeight("60.35"))
        assertFalse(validWeight("0"))
        assertFalse(validWeight("1000"))
    }

    @Test
    fun authenticatedPutsExplicitlySendClearedFields() = runBlocking {
        val requests = LinkedBlockingQueue<Triple<String, String?, String>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/v1/") { exchange ->
            exchange.use {
                requests.add(Triple(it.requestURI.path, it.requestHeaders.getFirst("Authorization"),
                    it.requestBody.bufferedReader().readText()))
                it.sendResponseHeaders(204, -1)
            }
        }
        server.start()
        try {
            val api = ApiClient("http://127.0.0.1:${server.address.port}/api/v1/").signedIn("sample") {}
            api.goals.update(DailyGoals(null, 45))
            api.profile.update(ProfileFields(null, "moon", null, null, null))
            val goals = requests.poll()
            assertEquals("/api/v1/goals", goals.first)
            assertEquals("Bearer sample", goals.second)
            val json = JsonParser.parseString(goals.third).asJsonObject
            assertTrue(json["sleepMin"].isJsonNull)
            assertEquals(45, json["exerciseMin"].asInt)
            val profile = requests.poll()
            assertEquals("/api/v1/profile", profile.first)
            assertEquals("Bearer sample", profile.second)
            val fields = JsonParser.parseString(profile.third).asJsonObject
            assertTrue(fields["birthYear"].isJsonNull)
            assertFalse(fields.has("userId"))
        } finally {
            server.stop(0)
        }
    }
}
