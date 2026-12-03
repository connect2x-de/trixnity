package de.connect2x.trixnity.client.integrationtests

import de.connect2x.lognity.api.logger.Logger
import de.connect2x.trixnity.client.CryptoDriverModule
import de.connect2x.trixnity.client.MatrixClient
import de.connect2x.trixnity.client.MatrixClientConfiguration
import de.connect2x.trixnity.client.MediaStoreModule
import de.connect2x.trixnity.client.RepositoriesModule
import de.connect2x.trixnity.client.create
import de.connect2x.trixnity.client.cryptodriver.vodozemac.vodozemac
import de.connect2x.trixnity.client.flatten
import de.connect2x.trixnity.client.media.inMemory
import de.connect2x.trixnity.client.room.RoomService
import de.connect2x.trixnity.clientserverapi.client.ClassicMatrixClientAuthProviderData
import de.connect2x.trixnity.clientserverapi.client.MatrixClientAuthProviderData
import de.connect2x.trixnity.clientserverapi.client.MatrixClientServerApiClient
import de.connect2x.trixnity.clientserverapi.client.SyncState
import de.connect2x.trixnity.clientserverapi.client.UIA
import de.connect2x.trixnity.clientserverapi.client.classicLogin
import de.connect2x.trixnity.clientserverapi.client.classicLoginWith
import de.connect2x.trixnity.clientserverapi.model.authentication.AccountType
import de.connect2x.trixnity.clientserverapi.model.authentication.IdentifierType
import de.connect2x.trixnity.clientserverapi.model.authentication.Register
import de.connect2x.trixnity.clientserverapi.model.uia.AuthenticationRequest
import de.connect2x.trixnity.utils.nextString
import io.kotest.assertions.withClue
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.java.*
import io.ktor.http.*
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val javaHttpClientEngine = Java.create() // reuse engine in all tests
private const val defaultPassword = "user$1passw0rd"

suspend fun MatrixClientServerApiClient.register(
    username: String? = null,
    password: String = defaultPassword,
    deviceId: String? = null
): ClassicMatrixClientAuthProviderData {
    val registerStep = authentication.register(
        password = password,
        username = username,
        deviceId = deviceId,
        accountType = AccountType.USER,
        refreshToken = true,
    ).getOrThrow()
    registerStep.shouldBeInstanceOf<UIA.Step<Register.Response>>()
    val registerResult = registerStep.authenticate(AuthenticationRequest.Dummy).getOrThrow()
        .shouldBeInstanceOf<UIA.Success<Register.Response>>()
    val (_, _, accessToken, expiresIn, refreshToken) = registerResult.value
    requireNotNull(accessToken)
    return ClassicMatrixClientAuthProviderData(baseUrl, accessToken, expiresIn, refreshToken)
}

fun SynapseTest.newDatabase(url: String = "r2dbc:h2:mem:///${Random.nextString(22)}"): R2dbcDatabase {
    val database = R2dbcDatabase.connect("$url;DB_CLOSE_DELAY=-1;")
    onCleanup { suspendTransaction(database) { exec("SET DB_CLOSE_DELAY 0") } }
    return database
}

data class StartedClient(
    val client: MatrixClient,
    val password: String
)

internal suspend fun SynapseTest.createTestClient(
    repositoriesModule: RepositoriesModule,
    mediaStoreModule: MediaStoreModule,
    cryptoDriverModule: CryptoDriverModule,
    authProviderData: MatrixClientAuthProviderData? = null,
    configuration: MatrixClientConfiguration.() -> Unit = {},
): Result<MatrixClient> = MatrixClient.create(
    repositoriesModule = repositoriesModule,
    mediaStoreModule = mediaStoreModule,
    cryptoDriverModule = cryptoDriverModule,
    authProviderData = authProviderData,
    coroutineContext = createTestScope().coroutineContext,
    configuration = configuration,
).onSuccess { client -> onCleanup { client.closeSuspending() } }

suspend fun SynapseTest.registerAndStartClient(
    name: String,
    username: String,
    baseUrl: Url,
    repositoriesModule: RepositoriesModule,
    configuration: MatrixClientConfiguration.() -> Unit = {}
): StartedClient {
    val client = createTestClient(
        repositoriesModule = repositoriesModule,
        mediaStoreModule = MediaStoreModule.inMemory(),
        cryptoDriverModule = CryptoDriverModule.vodozemac(),
        authProviderData = MatrixClientAuthProviderData.classicLoginWith(baseUrl) {
            it.register(username, defaultPassword, name)
        }.getOrThrow(),
        configuration = {
            this.name = name
            httpClientEngine = javaHttpClientEngine
            configuration()
        },
    ).getOrThrow()
    client.startSync()
    client.syncState.firstWithTimeout { it == SyncState.RUNNING }
    return StartedClient(client, defaultPassword)
}

suspend fun SynapseTest.startClient(
    name: String,
    username: String,
    baseUrl: Url,
    repositoriesModule: RepositoriesModule,
    configuration: MatrixClientConfiguration.() -> Unit = {}
): StartedClient {
    val client = createTestClient(
        repositoriesModule = repositoriesModule,
        mediaStoreModule = MediaStoreModule.inMemory(),
        cryptoDriverModule = CryptoDriverModule.vodozemac(),
        authProviderData = MatrixClientAuthProviderData.classicLogin(
            baseUrl = baseUrl,
            identifier = IdentifierType.User(username),
            password = defaultPassword,
            deviceId = name,
        ).getOrThrow(),
        configuration = {
            this.name = name
            httpClientEngine = javaHttpClientEngine
            configuration()
        },
    ).getOrThrow()
    client.startSync()
    client.syncState.firstWithTimeout { it == SyncState.RUNNING }
    return StartedClient(client, defaultPassword)
}

suspend fun RoomService.waitForOutboxSent() =
    getOutbox().flatten().firstWithTimeout { outbox -> outbox.all { it.sentAt != null } }

@OptIn(FlowPreview::class)
suspend fun <T> Flow<T>.firstWithTimeout(
    timeout: Duration = 5.seconds,
    predicate: suspend (T) -> Boolean = { true }
): T = coroutineScope {
    var currentValue: T? = null
    val timeoutJob = launch {
        delay(timeout)
        throw AssertionError("timed out after $timeout with last value $currentValue", null)
    }
    val result = onEach { currentValue = it }.first(predicate)
    timeoutJob.cancel()
    result
}

@OptIn(FlowPreview::class)
suspend fun <T> Flow<T>.firstWithTimeout(
    expected: T,
    timeout: Duration = 5.seconds,
): T = coroutineScope {
    var currentValue: T? = null
    val timeoutJob = launch {
        delay(timeout)
        throw AssertionError("timed out after $timeout with last value $currentValue expected to be $expected", null)
    }
    val result = onEach { currentValue = it }.first { it == expected }
    timeoutJob.cancel()
    result
}

val clueLog = Logger("de.connect2x.trixnity.client.integrationtests.clues")
inline fun <R> withCluePrintln(clue: Any?, thunk: () -> R): R {
    clueLog.info { ">>> $clue" }
    val result = withClue(clue, thunk)
    clueLog.info { "<<< $clue" }
    return result
}
