package de.connect2x.trixnity.client.integrationtests

import de.connect2x.trixnity.client.MatrixClient.LoginState
import de.connect2x.trixnity.client.MatrixClient.LoginState.LOGGED_IN
import de.connect2x.trixnity.client.RepositoriesModule
import de.connect2x.trixnity.client.store.repository.exposed.exposed
import de.connect2x.trixnity.clientserverapi.client.SyncState
import de.connect2x.trixnity.clientserverapi.client.UIA
import de.connect2x.trixnity.clientserverapi.model.authentication.IdentifierType.User
import de.connect2x.trixnity.clientserverapi.model.uia.AuthenticationRequest.Password
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

class LogoutIT : SynapseTest() {

    @Test
    fun shouldLogoutOnDeviceDeletion(): Unit = runBlocking(Dispatchers.Default) {
        withTimeout(30.seconds) {
            val baseUrl = SynapseServers.standard

            val startedClient1 = registerAndStartClient(
                "client1", username("user1"), baseUrl,
                RepositoriesModule.exposed(newDatabase())
            )
            val startedClient2 =
                startClient("client2", username("user1"), baseUrl, RepositoriesModule.exposed(newDatabase()))

            withCluePrintln("check client2 is logged in and sync is running") {
                withTimeout(30.seconds) {
                    startedClient2.client.syncState.firstWithTimeout { it == SyncState.RUNNING }
                    startedClient2.client.loginState.firstWithTimeout { it == LOGGED_IN }
                }
            }

            val deleteStep = startedClient1.client.api.device.deleteDevice("client2").getOrThrow()
            deleteStep.shouldBeInstanceOf<UIA.Step<Unit>>()
                .authenticate(Password(User(username("user1")), startedClient1.password)).getOrThrow()
                .shouldBeInstanceOf<UIA.Success<Unit>>()

            withCluePrintln("check client2 is logged out and sync is stopped") {
                startedClient2.client.syncState.firstWithTimeout { it == SyncState.STOPPED }
                startedClient2.client.loginState.firstWithTimeout { it == LoginState.LOGGED_OUT }
            }

            startedClient1.client.closeSuspending()
            startedClient2.client.closeSuspending()
        }
    }

    @Test
    fun shouldNotLogoutOnDMassiveRequests(): Unit = runBlocking(Dispatchers.Default) {
        withTimeout(60.seconds) {
            val baseUrl = SynapseServers.shortAccessToken
            val startedClient = registerAndStartClient(
                "client1", username("user1"), baseUrl,
                RepositoriesModule.exposed(newDatabase())
            )
            startedClient.client.syncState.firstWithTimeout { it == SyncState.RUNNING }
            startedClient.client.loginState.value shouldBe LOGGED_IN

            val room = startedClient.client.api.room.createRoom().getOrThrow()
            repeat(100) { i ->
                coroutineScope {
                    repeat(20) {
                        launch {
                            startedClient.client.api.room.getMembers(room).getOrThrow()
                        }
                    }
                    repeat(20) {
                        launch {
                            startedClient.client.api.user.getPresence(startedClient.client.userId).getOrThrow()
                        }
                    }
                    repeat(10) {
                        launch {
                            startedClient.client.api.room.sendMessageEvent(
                                room,
                                RoomMessageEventContent.TextBased.Text(i.toString())
                            ).getOrThrow()
                        }
                    }
                }
            }
            startedClient.client.loginState.value shouldBe LOGGED_IN
            startedClient.client.closeSuspending()
        }
    }

    @Test
    fun shouldLogoutOnExpiredRefreshToken(): Unit = runBlocking(Dispatchers.Default) {
        withTimeout(60.seconds) {
            val baseUrl = SynapseServers.shortRefreshToken
            val startedClient = registerAndStartClient(
                "client1", username("user1"), baseUrl,
                RepositoriesModule.exposed(newDatabase())
            )
            startedClient.client.syncState.firstWithTimeout { it == SyncState.RUNNING }
            startedClient.client.loginState.value shouldBe LOGGED_IN
            startedClient.client.stopSync()

            delay(8.seconds)

            startedClient.client.startSync()
            startedClient.client.loginState.firstWithTimeout { it == LoginState.LOGGED_OUT }
            startedClient.client.closeSuspending()
        }
    }
}
