package de.connect2x.trixnity.client

import de.connect2x.lognity.api.logger.Logger
import de.connect2x.trixnity.client.MatrixClient.LoginState.LOCKED
import de.connect2x.trixnity.client.MatrixClient.LoginState.LOGGED_IN
import de.connect2x.trixnity.client.MatrixClient.LoginState.LOGGED_OUT
import de.connect2x.trixnity.client.MatrixClient.LoginState.LOGGED_OUT_SOFT
import de.connect2x.trixnity.client.MatrixClientImpl.Companion.filterHash
import de.connect2x.trixnity.client.media.inMemory
import de.connect2x.trixnity.client.store.Account
import de.connect2x.trixnity.client.store.AccountStore
import de.connect2x.trixnity.client.store.Authentication
import de.connect2x.trixnity.client.store.AuthenticationStore
import de.connect2x.trixnity.client.store.repository.AccountRepository
import de.connect2x.trixnity.client.store.repository.AuthenticationRepository
import de.connect2x.trixnity.client.store.repository.InMemoryAccountRepository
import de.connect2x.trixnity.client.store.repository.InMemoryAuthenticationRepository
import de.connect2x.trixnity.client.store.repository.InMemoryOlmAccountRepository
import de.connect2x.trixnity.client.store.repository.NoOpStoreTransactionManager
import de.connect2x.trixnity.client.store.repository.OlmAccountRepository
import de.connect2x.trixnity.client.store.repository.inMemory
import de.connect2x.trixnity.clientserverapi.client.ClassicMatrixClientAuthProviderData
import de.connect2x.trixnity.clientserverapi.client.LogoutInfo
import de.connect2x.trixnity.clientserverapi.client.MatrixClientAuthProviderData
import de.connect2x.trixnity.clientserverapi.client.classic
import de.connect2x.trixnity.clientserverapi.model.authentication.Logout
import de.connect2x.trixnity.clientserverapi.model.sync.Sync
import de.connect2x.trixnity.clientserverapi.model.sync.Sync.Response.Rooms.RoomMap.Companion.roomMapOf
import de.connect2x.trixnity.clientserverapi.model.sync.SyncResponseSerializer
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.Profile
import de.connect2x.trixnity.core.model.ProfileField
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.events.ClientEvent.GlobalAccountDataEvent
import de.connect2x.trixnity.core.model.events.ClientEvent.RoomEvent.StateEvent
import de.connect2x.trixnity.core.model.events.m.DirectEventContent
import de.connect2x.trixnity.core.model.events.m.room.CreateEventContent
import de.connect2x.trixnity.core.model.events.m.room.MemberEventContent
import de.connect2x.trixnity.core.model.events.m.room.Membership.JOIN
import de.connect2x.trixnity.core.serialization.createMatrixEventJson
import de.connect2x.trixnity.core.serialization.events.EventContentSerializerMappings
import de.connect2x.trixnity.core.serialization.events.default
import de.connect2x.trixnity.crypto.driver.CryptoDriver
import de.connect2x.trixnity.crypto.driver.olm.Account as OlmAccount
import de.connect2x.trixnity.crypto.driver.vodozemac.VodozemacCryptoDriver
import de.connect2x.trixnity.test.utils.TrixnityBaseTest
import de.connect2x.trixnity.test.utils.runTest
import de.connect2x.trixnity.testutils.matrixJsonEndpoint
import de.connect2x.trixnity.testutils.scopedMockEngine
import de.connect2x.trixnity.testutils.scopedMockEngineWithEndpoints
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

class MatrixClientTest : TrixnityBaseTest() {
    private val tm = NoOpStoreTransactionManager
    private val driver: CryptoDriver = VodozemacCryptoDriver

    private val json = createMatrixEventJson()
    private val mappings = EventContentSerializerMappings.default
    private val syncResponseSerializer = SyncResponseSerializer(json, mappings)

    private val serverResponse =
        Sync.Response(
            nextBatch = "nextBatch",
            accountData =
                Sync.Response.GlobalAccountData(
                    listOf(GlobalAccountDataEvent(DirectEventContent(mappings = emptyMap())))
                ),
            deviceLists = Sync.Response.DeviceLists(emptySet(), emptySet()),
            oneTimeKeysCount = emptyMap(),
            presence = Sync.Response.Presence(emptyList()),
            room = Sync.Response.Rooms(roomMapOf(), roomMapOf(), roomMapOf()),
            toDevice = Sync.Response.ToDevice(emptyList()),
        )
    private val userId = UserId("user", "localhost")

    private val accountPickle = driver.olm.account().use(OlmAccount::pickle)

    private val cryptoDriverModule = CryptoDriverModule { module { single<CryptoDriver> { driver } } }

    @Test
    fun `displayName » get the display name and avatar URL from the profile API when initially logging in`() = runTest {
        val repositoriesModule = RepositoriesModule.inMemory()
        val cut =
            MatrixClient.create(
                    authProviderData = MatrixClientAuthProviderData.classic(Url("http://matrix.home"), "abcdef"),
                    repositoriesModule = repositoriesModule,
                    mediaStoreModule = MediaStoreModule.inMemory(),
                    cryptoDriverModule = cryptoDriverModule,
                    coroutineContext = backgroundScope.coroutineContext,
                    configuration = {
                        httpClientEngine =
                            scopedMockEngine(false) {
                                addHandler { request ->
                                    when (request.url.fullPath) {
                                        "/_matrix/client/v3/account/whoami" -> {
                                            respond(
                                                """{"user_id":"${userId.full}","device_id":"deviceId"}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        "/_matrix/client/v3/profile/${userId.full}" -> {
                                            respond(
                                                """{"displayname":"bob","avatar_url":"mxc://localhost/123456"}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        "/_matrix/client/v3/keys/upload" -> {
                                            assertEquals(HttpMethod.Post, request.method)
                                            respond(
                                                """{"one_time_key_counts":{"ed25519":1}}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        "/_matrix/client/v3/user/${userId.full}/filter" -> {
                                            assertEquals(HttpMethod.Post, request.method)
                                            respond(
                                                """{"filter_id":"someFilter"}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        "/_matrix/client/versions" -> {
                                            respond(
                                                """{}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        "/_matrix/client/v3/capabilities" -> {
                                            respond(
                                                """{"capabilities":{}}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        "/_matrix/media/v3/config" -> {
                                            respond(
                                                """{"m.upload.size":24}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        else -> {
                                            respond("unknown ${request.url.fullPath}", HttpStatusCode.BadRequest)
                                        }
                                    }
                                }
                            }
                    },
                )
                .onSuccess { matrixClient ->
                    delay(100.milliseconds)
                    matrixClient.profile.value shouldBe
                        Profile(ProfileField.DisplayName("bob"), ProfileField.AvatarUrl("mxc://localhost/123456"))
                }
                .onFailure { fail(it.message, it) }

        cut.getOrNull()?.close()
    }

    @Test
    fun `displayName » use the display name and avatar URL from the store when matrixClient is retrieved from the store and update when room user updates`() =
        runTest {
            val accountRepository =
                InMemoryAccountRepository().apply {
                    tm.writeTransaction {
                        save(
                            1,
                            Account(
                                olmPickleKey = null,
                                accessToken = "abcdef",
                                refreshToken = "ghijk",
                                userId = userId,
                                deviceId = "deviceId",
                                baseUrl = "http://localhost",
                                filter =
                                    Account.Filter(
                                        syncFilterId = "someFilter",
                                        syncOnceFilterId = "someFilter",
                                        eventTypesHash = with(mappings) { filterHash() },
                                    ),
                                profile =
                                    Profile(
                                        ProfileField.DisplayName("bob"),
                                        ProfileField.AvatarUrl("mxc://localhost/123456"),
                                    ),
                                syncBatchToken = null,
                            ),
                        )
                    }
                }
            val authenticationRepository =
                InMemoryAuthenticationRepository().apply {
                    tm.writeTransaction {
                        save(
                            1,
                            Authentication(
                                providerId = "classic",
                                providerData =
                                    Json.encodeToString(
                                        ClassicMatrixClientAuthProviderData(
                                            baseUrl = Url("http://localhost"),
                                            accessToken = "abcdef",
                                            accessTokenExpiresInMs = null,
                                            refreshToken = "ghijk",
                                        )
                                    ),
                                logoutInfo = null,
                            ),
                        )
                    }
                }
            val olmAccountRepository =
                InMemoryOlmAccountRepository().apply { tm.writeTransaction { save(1, accountPickle) } }
            val repositoriesModule = RepositoriesModule {
                val delegate = RepositoriesModule.inMemory().create()
                module {
                    includes(
                        delegate,
                        module {
                            single<AccountRepository> { accountRepository }
                            single<AuthenticationRepository> { authenticationRepository }
                            single<OlmAccountRepository> { olmAccountRepository }
                        },
                    )
                }
            }
            val log = Logger("MatrixClientImplTest")
            val cut =
                MatrixClient.create(
                        repositoriesModule = repositoriesModule,
                        mediaStoreModule = MediaStoreModule.inMemory(),
                        cryptoDriverModule = cryptoDriverModule,
                        coroutineContext = backgroundScope.coroutineContext,
                        configuration = {
                            httpClientEngine =
                                backgroundScope.scopedMockEngine(false) {
                                    addHandler { request ->
                                        val path = request.url.fullPath
                                        log.debug { "path: $path" }
                                        when {
                                            path.startsWith(
                                                "/_matrix/client/v3/sync?filter=someFilter&use_state_after=true"
                                            ) -> {
                                                assertEquals(HttpMethod.Get, request.method)
                                                val roomId = RoomId("!room1:localhost")
                                                respond(
                                                    json.encodeToString(
                                                        syncResponseSerializer,
                                                        serverResponse.copy(
                                                            room =
                                                                Sync.Response.Rooms(
                                                                    join =
                                                                        roomMapOf(
                                                                            roomId to
                                                                                Sync.Response.Rooms.JoinedRoom(
                                                                                    timeline =
                                                                                        Sync.Response.Rooms.Timeline(
                                                                                            events =
                                                                                                listOf(
                                                                                                    StateEvent(
                                                                                                        CreateEventContent(),
                                                                                                        sender = userId,
                                                                                                        id =
                                                                                                            EventId(
                                                                                                                "event1"
                                                                                                            ),
                                                                                                        roomId = roomId,
                                                                                                        originTimestamp =
                                                                                                            1L,
                                                                                                        stateKey = "",
                                                                                                    ),
                                                                                                    StateEvent(
                                                                                                        MemberEventContent(
                                                                                                            membership =
                                                                                                                JOIN,
                                                                                                            displayName =
                                                                                                                "bob", // display name in the room != global display name
                                                                                                            avatarUrl =
                                                                                                                "mxc://localhost/123456",
                                                                                                        ),
                                                                                                        sender = userId,
                                                                                                        id =
                                                                                                            EventId(
                                                                                                                "event2"
                                                                                                            ),
                                                                                                        roomId = roomId,
                                                                                                        originTimestamp =
                                                                                                            1L,
                                                                                                        stateKey =
                                                                                                            userId.full,
                                                                                                    ),
                                                                                                )
                                                                                        )
                                                                                )
                                                                        )
                                                                )
                                                        ),
                                                    ),
                                                    HttpStatusCode.OK,
                                                    headersOf(
                                                        HttpHeaders.ContentType,
                                                        ContentType.Application.Json.toString(),
                                                    ),
                                                )
                                            }

                                            path == "/_matrix/client/v3/profile/${userId.full}" -> {
                                                respond(
                                                    """{"displayname":"bobby","avatar_url":"mxc://localhost/abcdef"}""",
                                                    HttpStatusCode.OK,
                                                    headersOf(
                                                        HttpHeaders.ContentType,
                                                        ContentType.Application.Json.toString(),
                                                    ),
                                                )
                                            }

                                            path == "/_matrix/client/v3/keys/upload" -> {
                                                assertEquals(HttpMethod.Post, request.method)
                                                respond(
                                                    """{"one_time_key_counts":{"ed25519":1}}""",
                                                    HttpStatusCode.OK,
                                                    headersOf(
                                                        HttpHeaders.ContentType,
                                                        ContentType.Application.Json.toString(),
                                                    ),
                                                )
                                            }

                                            path == "/_matrix/client/versions" -> {
                                                respond(
                                                    """{}""",
                                                    HttpStatusCode.OK,
                                                    headersOf(
                                                        HttpHeaders.ContentType,
                                                        ContentType.Application.Json.toString(),
                                                    ),
                                                )
                                            }

                                            path == "/_matrix/client/v3/capabilities" -> {
                                                respond(
                                                    """{"capabilities":{}}""",
                                                    HttpStatusCode.OK,
                                                    headersOf(
                                                        HttpHeaders.ContentType,
                                                        ContentType.Application.Json.toString(),
                                                    ),
                                                )
                                            }

                                            path == "/_matrix/media/v3/config" -> {
                                                respond(
                                                    """{"m.upload.size":24}""",
                                                    HttpStatusCode.OK,
                                                    headersOf(
                                                        HttpHeaders.ContentType,
                                                        ContentType.Application.Json.toString(),
                                                    ),
                                                )
                                            }

                                            else -> {
                                                throw IllegalStateException(path)
                                            }
                                        }
                                    }
                                }
                        },
                    )
                    .getOrThrow()
                    .shouldNotBeNull()

            cut.profile.filterNotNull().first() shouldBe
                Profile(ProfileField.DisplayName("bob"), ProfileField.AvatarUrl("mxc://localhost/123456"))

            cut.syncOnce().getOrThrow()

            cut.profile.first {
                it == Profile(ProfileField.DisplayName("bobby"), ProfileField.AvatarUrl("mxc://localhost/abcdef"))
            }
            cut.close()
        }

    private suspend fun TestScope.deleteProfileFieldTestSetup(
        profile: Profile,
        hasCapability: Boolean,
        spec: String? = null,
    ): MatrixClient {
        val accountRepository =
            InMemoryAccountRepository().apply {
                tm.writeTransaction {
                    save(
                        1,
                        Account(
                            olmPickleKey = null,
                            accessToken = "abcdef",
                            refreshToken = "ghijk",
                            userId = userId,
                            deviceId = "deviceId",
                            baseUrl = "http://localhost",
                            filter =
                                Account.Filter(
                                    syncFilterId = "someFilter",
                                    syncOnceFilterId = "someFilter",
                                    eventTypesHash = with(mappings) { filterHash() },
                                ),
                            profile = profile,
                            syncBatchToken = null,
                        ),
                    )
                }
            }
        val authenticationRepository =
            InMemoryAuthenticationRepository().apply {
                tm.writeTransaction {
                    save(
                        1,
                        Authentication(
                            providerId = "classic",
                            providerData =
                                Json.encodeToString(
                                    ClassicMatrixClientAuthProviderData(
                                        baseUrl = Url("http://localhost"),
                                        accessToken = "abcdef",
                                        accessTokenExpiresInMs = null,
                                        refreshToken = "ghijk",
                                    )
                                ),
                            logoutInfo = null,
                        ),
                    )
                }
            }
        val olmAccountRepository =
            InMemoryOlmAccountRepository().apply { tm.writeTransaction { save(1, accountPickle) } }
        val repositoriesModule = RepositoriesModule {
            val delegate = RepositoriesModule.inMemory().create()
            module {
                includes(
                    delegate,
                    module {
                        single<AccountRepository> { accountRepository }
                        single<AuthenticationRepository> { authenticationRepository }
                        single<OlmAccountRepository> { olmAccountRepository }
                    },
                )
            }
        }
        val log = Logger("MatrixClientImplTest")
        val cut =
            MatrixClient.create(
                    repositoriesModule = repositoriesModule,
                    mediaStoreModule = MediaStoreModule.inMemory(),
                    cryptoDriverModule = cryptoDriverModule,
                    coroutineContext = backgroundScope.coroutineContext,
                    configuration = {
                        httpClientEngine =
                            backgroundScope.scopedMockEngine(false) {
                                addHandler { request ->
                                    val path = request.url.fullPath
                                    log.debug { "path: $path" }
                                    when {
                                        path.startsWith(
                                            "/_matrix/client/v3/sync?filter=someFilter&use_state_after=true"
                                        ) -> {
                                            assertEquals(HttpMethod.Get, request.method)
                                            respond(
                                                json.encodeToString(syncResponseSerializer, serverResponse),
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        path == "/_matrix/client/v3/profile/${userId.full}/available" -> {
                                            if (!hasCapability && spec != "v1.16") fail("not supported")
                                            assertEquals(HttpMethod.Delete, request.method)
                                            respond(
                                                """{}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        path == "/_matrix/client/v3/profile/${userId.full}/displayname" -> {
                                            if (hasCapability || spec == "v1.16") fail("not supported")
                                            assertEquals(
                                                """{"displayname":""}""",
                                                request.body.toByteArray().decodeToString(),
                                            )
                                            assertEquals(HttpMethod.Put, request.method)
                                            respond(
                                                """{}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        path == "/_matrix/client/v3/profile/${userId.full}/avatar_url" -> {
                                            if (hasCapability || spec == "v1.16") fail("not supported")
                                            assertEquals(
                                                """{"avatar_url":""}""",
                                                request.body.toByteArray().decodeToString(),
                                            )
                                            assertEquals(HttpMethod.Put, request.method)
                                            respond(
                                                """{}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        path == "/_matrix/client/v3/keys/upload" -> {
                                            assertEquals(HttpMethod.Post, request.method)
                                            respond(
                                                """{"one_time_key_counts":{"ed25519":1}}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        path == "/_matrix/client/versions" -> {
                                            respond(
                                                """{"versions":[${spec?.let { """ "$it" """ }?:""}]}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        path == "/_matrix/client/v3/capabilities" -> {
                                            respond(
                                                if (hasCapability)
                                                    """{"capabilities":{"m.profile_fields":{"enabled":true}}}"""
                                                else """{"capabilities":{}}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        path == "/_matrix/media/v3/config" -> {
                                            respond(
                                                """{"m.upload.size":24}""",
                                                HttpStatusCode.OK,
                                                headersOf(
                                                    HttpHeaders.ContentType,
                                                    ContentType.Application.Json.toString(),
                                                ),
                                            )
                                        }

                                        else -> {
                                            throw IllegalStateException(path)
                                        }
                                    }
                                }
                            }
                    },
                )
                .getOrThrow()
                .shouldNotBeNull()

        cut.profile.filterNotNull().first() shouldBe profile
        return cut
    }

    @Test
    fun `deleteProfileField » server has capability » delete and update profile field`() = runTest {
        val availableProfileField =
            ProfileField.Unknown(
                "available",
                JsonObject(
                    buildMap {
                        set("from", JsonPrimitive("monday"))
                        set("to", JsonPrimitive("friday"))
                    }
                ),
            )

        val cut =
            deleteProfileFieldTestSetup(
                profile =
                    Profile(
                        ProfileField.DisplayName("bob"),
                        ProfileField.AvatarUrl("mxc://localhost/123456"),
                        availableProfileField,
                    ),
                hasCapability = true,
            )

        cut.deleteProfileField(availableProfileField.key).getOrThrow()

        cut.syncOnce().getOrThrow()
        delay(1.seconds)
        cut.profile.value shouldBe
            Profile(ProfileField.DisplayName("bob"), ProfileField.AvatarUrl("mxc://localhost/123456"))

        cut.close()
    }

    @Test
    fun `deleteProfileField » server has no capability but high spec version`() = runTest {
        val availableProfileField =
            ProfileField.Unknown(
                "available",
                JsonObject(
                    buildMap {
                        set("from", JsonPrimitive("monday"))
                        set("to", JsonPrimitive("friday"))
                    }
                ),
            )

        val cut =
            deleteProfileFieldTestSetup(
                profile =
                    Profile(
                        ProfileField.DisplayName("bob"),
                        ProfileField.AvatarUrl("mxc://localhost/123456"),
                        availableProfileField,
                    ),
                hasCapability = false,
                spec = "v1.16",
            )

        cut.deleteProfileField(availableProfileField.key).getOrThrow()

        cut.close()
    }

    @Test
    fun `deleteProfileField » server has no capability » make displayname empty`() = runTest {
        val cut =
            deleteProfileFieldTestSetup(
                profile = Profile(ProfileField.DisplayName("bob"), ProfileField.AvatarUrl("mxc://localhost/123456")),
                hasCapability = false,
            )

        cut.deleteProfileField(ProfileField.DisplayName).getOrThrow()

        cut.syncOnce().getOrThrow()
        delay(1.seconds)
        cut.profile.value shouldBe Profile(ProfileField.AvatarUrl("mxc://localhost/123456"))

        cut.close()
    }

    @Test
    fun `deleteProfileField » server has no capability » make avatar_url empty`() = runTest {
        val cut =
            deleteProfileFieldTestSetup(
                profile = Profile(ProfileField.DisplayName("bob"), ProfileField.AvatarUrl("mxc://localhost/123456")),
                hasCapability = false,
            )

        cut.deleteProfileField(ProfileField.AvatarUrl).getOrThrow()

        cut.syncOnce().getOrThrow()
        delay(1.seconds)
        cut.profile.value shouldBe Profile(ProfileField.DisplayName("bob"))

        cut.close()
    }

    @Test
    fun `close releases all registered HTTP clients and leaves their shared engine usable`() = runTest {
        val search = named("search")
        val notifications = named("notifications")
        val engine = scopedMockEngine(withDefaultResponse = false) { addHandler { respondOk() } }
        val cut =
            MatrixClient.create(
                    repositoriesModule = repositoriesModule(),
                    mediaStoreModule = MediaStoreModule.inMemory(),
                    cryptoDriverModule = cryptoDriverModule,
                    coroutineContext = backgroundScope.coroutineContext,
                    configuration = {
                        httpClientEngine = engine
                        modulesFactories += {
                            module {
                                single(search) { HttpClient(engine) }.apply { bind<AutoCloseable>() }
                                single(notifications) { HttpClient(engine) }.apply { bind<AutoCloseable>() }
                            }
                        }
                    },
                )
                .getOrThrow()
        val searchClient = cut.di.get<HttpClient>(search)
        val notificationClient = cut.di.get<HttpClient>(notifications)
        val clients = listOf(searchClient, notificationClient, cut.api.baseClient.baseClient)
        clients.forEach { it.coroutineContext.job.isActive shouldBe true }
        cut.close()
        clients.forEach { it.coroutineContext.job.isActive shouldBe false }
        engine.coroutineContext.job.isActive shouldBe true
        HttpClient(engine).use { it.get("https://example.test/").status shouldBe HttpStatusCode.OK }
    }

    @Test
    fun `loginState » be LOGGED_IN when access token is not null`() = runTest {
        loginStateSetup().use { cut -> cut.loginState.first { it == LOGGED_IN } }
    }

    @Test
    fun `loginState » be LOGGED_OUT_SOFT when logoutInfo is locked`() = runTest {
        loginStateSetup().use { cut ->
            val authenticationStore = cut.di.get<AuthenticationStore>()
            tm.writeTransaction {
                authenticationStore.updateAuthentication {
                    it?.copy(logoutInfo = LogoutInfo(isSoft = true, isLocked = false))
                }
            }
            cut.loginState.first { it == LOGGED_OUT_SOFT }
        }
    }

    @Test
    fun `loginState » be LOGGED_OUT when logoutInfo not null`() = runTest {
        loginStateSetup().use { cut ->
            val authenticationStore = cut.di.get<AuthenticationStore>()
            tm.writeTransaction {
                authenticationStore.updateAuthentication {
                    it?.copy(logoutInfo = LogoutInfo(isSoft = false, isLocked = false))
                }
            }
            cut.loginState.first { it == LOGGED_OUT }
        }
    }

    @Test
    fun `loginState » be LOCKED when locked`() = runTest {
        loginStateSetup().use { cut ->
            val authenticationStore = cut.di.get<AuthenticationStore>()
            tm.writeTransaction {
                authenticationStore.updateAuthentication {
                    it?.copy(logoutInfo = LogoutInfo(isSoft = false, isLocked = true))
                }
            }
            cut.loginState.first { it == LOCKED }
        }
    }

    @Test
    fun `loginState » be LOGGED_IN when not locked anymore`() = runTest {
        loginStateSetup().use { cut ->
            val authenticationStore = cut.di.get<AuthenticationStore>()
            tm.writeTransaction {
                authenticationStore.updateAuthentication {
                    it?.copy(logoutInfo = LogoutInfo(isSoft = false, isLocked = true))
                }
            }
            cut.loginState.first { it == LOCKED }
            delay(200.milliseconds) // give it a moment to listen to sync
            cut.syncOnce().getOrThrow()
            delay(200.milliseconds) // give it a moment to listen to sync
            cut.loginState.first { it == LOGGED_IN }
        }
    }

    @Test
    fun `logout » delete all when LOGGED_OUT_SOFT`() = runTest {
        var logoutCalled = false
        val cut =
            MatrixClient.create(
                    repositoriesModule = repositoriesModule(),
                    mediaStoreModule = MediaStoreModule.inMemory(),
                    cryptoDriverModule = cryptoDriverModule,
                    coroutineContext = backgroundScope.coroutineContext,
                    configuration = {
                        httpClientEngine =
                            scopedMockEngineWithEndpoints(json, mappings) {
                                matrixJsonEndpoint(Logout) { logoutCalled = true }
                            }
                    },
                )
                .getOrThrow()
                .shouldNotBeNull()

        cut.use {
            val authenticationStore = cut.di.get<AuthenticationStore>()
            tm.writeTransaction {
                authenticationStore.updateAuthentication {
                    it?.copy(logoutInfo = LogoutInfo(isSoft = true, isLocked = false))
                }
            }
            cut.loginState.first { it == LOGGED_OUT_SOFT }
            cut.logout().getOrThrow()

            logoutCalled shouldBe false
            cut.di.get<AccountStore>().getAccount() shouldBe null
            authenticationStore.getAuthentication() shouldBe null
        }
    }

    @Test
    fun `logout » call api and delete all`() = runTest {
        var logoutCalled = false
        val cut =
            MatrixClient.create(
                    repositoriesModule = repositoriesModule(),
                    mediaStoreModule = MediaStoreModule.inMemory(),
                    cryptoDriverModule = cryptoDriverModule,
                    coroutineContext = backgroundScope.coroutineContext,
                    configuration = {
                        httpClientEngine =
                            scopedMockEngineWithEndpoints(json, mappings) {
                                matrixJsonEndpoint(Logout) { logoutCalled = true }
                            }
                    },
                )
                .getOrThrow()
                .shouldNotBeNull()

        cut.use {
            cut.loginState.first { it == LOGGED_IN }
            cut.logout().getOrThrow()

            logoutCalled shouldBe true
            val accountStore = cut.di.get<AccountStore>()
            accountStore.getAccount()?.userId shouldBe null
        }
    }

    @Test
    fun `do not swallow exceptions`() = runTest {
        val failure = IllegalStateException("internal failure")
        val parentJob = Job()
        val callerCoroutineContext = backgroundScope.coroutineContext + parentJob

        val cut =
            MatrixClient.create(
                    repositoriesModule = repositoriesModule(),
                    mediaStoreModule = MediaStoreModule.inMemory(),
                    cryptoDriverModule = cryptoDriverModule,
                    coroutineContext = callerCoroutineContext,
                    configuration = { httpClientEngine = scopedMockEngineWithEndpoints(json, mappings) {} },
                )
                .getOrThrow()
                .shouldNotBeNull()

        cut.use {
            cut.di.get<CoroutineScope>().launch { throw failure }
            delay(10.milliseconds)
        }
        parentJob.isCancelled shouldBe true
        @OptIn(InternalCoroutinesApi::class)
        parentJob.getCancellationException().cause shouldBe failure
    }

    private suspend fun TestScope.loginStateSetup(): MatrixClient {
        val accountRepository =
            InMemoryAccountRepository().apply {
                tm.writeTransaction {
                    save(
                        1,
                        Account(
                            olmPickleKey = null,
                            userId = userId,
                            deviceId = "deviceId",
                            baseUrl = "http://localhost",
                            filter =
                                Account.Filter(
                                    syncFilterId = "someFilter",
                                    syncOnceFilterId = "backgroundFilter",
                                    eventTypesHash = with(mappings) { filterHash() },
                                ),
                            profile =
                                Profile(
                                    ProfileField.DisplayName("bob"),
                                    ProfileField.AvatarUrl("mxc://localhost/123456"),
                                ),
                            syncBatchToken = "sync",
                        ),
                    )
                }
            }
        val authenticationRepository =
            InMemoryAuthenticationRepository().apply {
                tm.writeTransaction {
                    save(
                        1,
                        Authentication(
                            providerId = "classic",
                            providerData =
                                Json.encodeToString(
                                    ClassicMatrixClientAuthProviderData(
                                        baseUrl = Url("http://localhost"),
                                        accessToken = "abcdef",
                                        accessTokenExpiresInMs = null,
                                        refreshToken = "ghijk",
                                    )
                                ),
                            logoutInfo = null,
                        ),
                    )
                }
            }
        val olmAccountRepository =
            InMemoryOlmAccountRepository().apply { tm.writeTransaction { save(1, accountPickle) } }
        val repositoriesModule = RepositoriesModule {
            val delegate = RepositoriesModule.inMemory().create()
            module {
                includes(
                    delegate,
                    module {
                        single<AccountRepository> { accountRepository }
                        single<AuthenticationRepository> { authenticationRepository }
                        single<OlmAccountRepository> { olmAccountRepository }
                    },
                )
            }
        }
        return MatrixClient.create(
                repositoriesModule = repositoriesModule,
                mediaStoreModule = MediaStoreModule.inMemory(),
                cryptoDriverModule = cryptoDriverModule,
                coroutineContext = backgroundScope.coroutineContext,
                configuration = {
                    httpClientEngine =
                        backgroundScope.scopedMockEngine(false) {
                            addHandler { request ->
                                val path = request.url.fullPath
                                when {
                                    path.startsWith(
                                        "/_matrix/client/v3/sync?filter=backgroundFilter&use_state_after=true&set_presence=offline"
                                    ) -> {
                                        assertEquals(HttpMethod.Get, request.method)
                                        respond(
                                            json.encodeToString(syncResponseSerializer, serverResponse),
                                            HttpStatusCode.OK,
                                            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                        )
                                    }

                                    path == "/_matrix/client/v3/profile/${userId.full}" -> {
                                        respond(
                                            """{"displayname":"bobby","avatar_url":"mxc://localhost/abcdef"}""",
                                            HttpStatusCode.OK,
                                            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                        )
                                    }

                                    path == "/_matrix/client/v3/keys/upload" -> {
                                        assertEquals(HttpMethod.Post, request.method)
                                        respond(
                                            """{"one_time_key_counts":{"ed25519":1}}""",
                                            HttpStatusCode.OK,
                                            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                        )
                                    }

                                    path == "/_matrix/client/versions" -> {
                                        respond(
                                            """{}""",
                                            HttpStatusCode.OK,
                                            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                        )
                                    }

                                    path == "/_matrix/client/v3/capabilities" -> {
                                        respond(
                                            """{"capabilities":{}}""",
                                            HttpStatusCode.OK,
                                            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                        )
                                    }

                                    path == "/_matrix/media/v3/config" -> {
                                        respond(
                                            """{"m.upload.size":24}""",
                                            HttpStatusCode.OK,
                                            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                        )
                                    }

                                    else -> {
                                        respond(
                                            """{"errcode":"M_NOT_FOUND","error":"not found url ${request.url}"}""",
                                            HttpStatusCode.BadRequest,
                                        )
                                    }
                                }
                            }
                        }
                },
            )
            .getOrThrow()
            .shouldNotBeNull()
    }

    private suspend fun repositoriesModule(): RepositoriesModule {
        val accountRepository =
            InMemoryAccountRepository().apply {
                tm.writeTransaction {
                    save(
                        1,
                        Account(
                            olmPickleKey = null,
                            userId = userId,
                            deviceId = "deviceId",
                            baseUrl = "http://localhost",
                            filter =
                                Account.Filter(
                                    syncFilterId = "someFilter",
                                    syncOnceFilterId = "backgroundFilter",
                                    eventTypesHash = with(mappings) { filterHash() },
                                ),
                            profile =
                                Profile(
                                    ProfileField.DisplayName("bob"),
                                    ProfileField.AvatarUrl("mxc://localhost/123456"),
                                ),
                            syncBatchToken = null,
                        ),
                    )
                }
            }
        val authenticationRepository =
            InMemoryAuthenticationRepository().apply {
                tm.writeTransaction {
                    save(
                        1,
                        Authentication(
                            providerId = "classic",
                            providerData =
                                Json.encodeToString(
                                    ClassicMatrixClientAuthProviderData(
                                        baseUrl = Url("http://localhost"),
                                        accessToken = "abcdef",
                                        accessTokenExpiresInMs = null,
                                        refreshToken = "ghijk",
                                    )
                                ),
                            logoutInfo = null,
                        ),
                    )
                }
            }
        val olmAccountRepository =
            InMemoryOlmAccountRepository().apply { tm.writeTransaction { save(1, accountPickle) } }
        return RepositoriesModule {
            val delegate = RepositoriesModule.inMemory().create()
            module {
                includes(
                    delegate,
                    module {
                        single<AccountRepository> { accountRepository }
                        single<AuthenticationRepository> { authenticationRepository }
                        single<OlmAccountRepository> { olmAccountRepository }
                    },
                )
            }
        }
    }
}
