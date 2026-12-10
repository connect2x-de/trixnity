package de.connect2x.trixnity.client.integrationtests

import de.connect2x.trixnity.test.utils.TrixnityBaseTest
import io.ktor.http.*
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.Network
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import org.testcontainers.utility.MountableFile
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.ConcurrentLinkedDeque
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.function.Executable

abstract class SynapseTest : TrixnityBaseTest() {
    private companion object {
        val nextTestId = AtomicLong()
    }

    private val testId = nextTestId.incrementAndGet()

    private val cleanup = ConcurrentLinkedDeque<Executable>()

    internal fun createTestScope() = CoroutineScope(Dispatchers.Default + SupervisorJob()).also { scope ->
        onCleanup { scope.coroutineContext.job.cancelAndJoin() }
    }

    internal fun onCleanup(action: suspend () -> Unit) {
        cleanup.addFirst(Executable { runBlocking { action() } })
    }

    @AfterTest
    fun closeTestResources() {
        assertAll(cleanup)
    }

    protected fun username(name: String) = "${name.lowercase()}-$testId"
}

internal object SynapseServers {
    private const val version = "v1.151.0" // TODO should be upgraded from time to time

    val standard by lazy { start("homeserver.yaml") }
    val shortAccessToken by lazy { start("homeserver-logout-access-token.yaml") }
    val shortRefreshToken by lazy { start("homeserver-logout-refresh-token.yaml") }
    val postgresql by lazy {
        val network = Network.newNetwork()
        PostgreSQLContainer("postgres:16").apply {
            withNetworkAliases("synapse-postgresql")
            withNetwork(network)
            withEnv("POSTGRES_INITDB_ARGS", "--encoding=UTF-8 --lc-collate=C --lc-ctype=C")
            start()
        }
        start("homeserver-postgresql.yaml", network)
    }

    // Testcontainers cleans up the suite's containers and network when the test JVM exits.
    private fun start(config: String, network: Network? = null): Url {
        val server = GenericContainer<Nothing>(DockerImageName.parse("docker.io/matrixdotorg/synapse:$version"))
        server.apply {
            withEnv("VIRTUAL_HOST", "localhost")
            withEnv("VIRTUAL_PORT", "8008")
            withEnv("UID", "1000")
            withEnv("GID", "1000")
            withEnv("SYNAPSE_CONFIG_PATH", "/data/$config")
            for (file in listOf(config, "localhost.log.config", "localhost.signing.key")) {
                withCopyFileToContainer(MountableFile.forClasspathResource("data/$file"), "/data/$file")
            }
            withExposedPorts(8008)
            waitingFor(Wait.forHealthcheck())
            if (network != null) withNetwork(network)
            start()
        }
        return URLBuilder(protocol = URLProtocol.HTTP, host = server.host, port = server.firstMappedPort).build()
    }
}
