plugins {
    alias(sharedLibs.plugins.kotlin.multiplatform)
    alias(sharedLibs.plugins.kotlin.serialization)
}

kotlin {
    addJvmTarget {
        maxHeapSize = "8g"
        maxParallelForks = 1 // Share the Synapse fixtures across all test classes.
        systemProperty("junit.jupiter.execution.parallel.enabled", "true")
        systemProperty("junit.jupiter.execution.parallel.mode.default", "same_thread")
        systemProperty("junit.jupiter.execution.parallel.mode.classes.default", "concurrent")
        systemProperty("junit.jupiter.execution.parallel.config.strategy", "dynamic")
        systemProperty("junit.jupiter.execution.parallel.config.dynamic.factor", "0.5")
        jvmArgs(jolOpens)
        jvmArgs("-Djol.magicFieldOffset=true")
    }
    applyDefaultHierarchyTemplate()
    sourceSets {
        all {
            languageSettings.optIn("kotlin.RequiresOptIn")
            languageSettings.optIn("kotlin.time.ExperimentalTime")
        }
        commonMain {}
        commonTest {
            dependencies {
                implementation(projects.trixnityClient)
                implementation(projects.trixnityClient.trixnityClientRepositoryExposed)
                implementation(projects.trixnityClient.trixnityClientRepositoryRoom)
                implementation(projects.trixnityClient.trixnityClientCryptodriverVodozemac)
                implementation(sharedLibs.androidx.sqliteBundled)
                implementation(sharedLibs.kotlin.test)
                implementation(sharedLibs.kotest.assertions.core)
                implementation(sharedLibs.lognity.api)
                implementation(projects.trixnityTestUtils)
            }
        }
        jvmTest {
            dependencies {
                implementation(sharedLibs.ktor.client.java)
                implementation(sharedLibs.ktor.client.logging)
                implementation(libs.testcontainers)
                implementation(libs.testcontainers.postgresql)
                implementation(libs.r2dbc.h2)
                implementation(libs.r2dbc.postgresql)

                // If/When this is removed, also remove [jolOpens]
                implementation(libs.openjdk.jol)
            }
        }
    }
}

private val jolOpens = listOf(
    "--add-opens=java.base/java.io=ALL-UNNAMED",
    "--add-opens=java.base/java.lang=ALL-UNNAMED",
    "--add-opens=java.base/java.lang.invoke=ALL-UNNAMED",
    "--add-opens=java.base/java.lang.ref=ALL-UNNAMED",
    "--add-opens=java.base/java.lang.reflect=ALL-UNNAMED",
    "--add-opens=java.base/java.math=ALL-UNNAMED",
    "--add-opens=java.base/java.net=ALL-UNNAMED",
    "--add-opens=java.base/java.nio=ALL-UNNAMED",
    "--add-opens=java.base/java.nio.channels=ALL-UNNAMED",
    "--add-opens=java.base/java.nio.channels.spi=ALL-UNNAMED",
    "--add-opens=java.base/java.nio.charset=ALL-UNNAMED",
    "--add-opens=java.base/java.nio.file.attribute=ALL-UNNAMED",
    "--add-opens=java.base/java.security=ALL-UNNAMED",
    "--add-opens=java.base/java.security.cert=ALL-UNNAMED",
    "--add-opens=java.base/java.security.spec=ALL-UNNAMED",
    "--add-opens=java.base/java.text=ALL-UNNAMED",
    "--add-opens=java.base/java.time=ALL-UNNAMED",
    "--add-opens=java.base/java.time.format=ALL-UNNAMED",
    "--add-opens=java.base/java.time.temporal=ALL-UNNAMED",
    "--add-opens=java.base/java.time.zone=ALL-UNNAMED",
    "--add-opens=java.base/java.util=ALL-UNNAMED",
    "--add-opens=java.base/java.util.concurrent=ALL-UNNAMED",
    "--add-opens=java.base/java.util.concurrent.atomic=ALL-UNNAMED",
    "--add-opens=java.base/java.util.concurrent.locks=ALL-UNNAMED",
    "--add-opens=java.base/java.util.jar=ALL-UNNAMED",
    "--add-opens=java.base/java.util.zip=ALL-UNNAMED",
    "--add-opens=java.base/javax.net.ssl=ALL-UNNAMED",
    "--add-opens=java.base/sun.invoke.util=ALL-UNNAMED",
    "--add-opens=java.base/sun.nio.ch=ALL-UNNAMED",
    "--add-opens=java.base/sun.nio.cs=ALL-UNNAMED",
    "--add-opens=java.base/sun.nio.fs=ALL-UNNAMED",
    "--add-opens=java.base/sun.reflect.annotation=ALL-UNNAMED",
    "--add-opens=java.base/sun.reflect.generics.factory=ALL-UNNAMED",
    "--add-opens=java.base/sun.reflect.generics.reflectiveObjects=ALL-UNNAMED",
    "--add-opens=java.base/sun.reflect.generics.repository=ALL-UNNAMED",
    "--add-opens=java.base/sun.reflect.generics.scope=ALL-UNNAMED",
    "--add-opens=java.base/sun.reflect.generics.tree=ALL-UNNAMED",
    "--add-opens=java.base/sun.security.rsa=ALL-UNNAMED",
    "--add-opens=java.base/sun.security.ssl=ALL-UNNAMED",
    "--add-opens=java.base/sun.security.util=ALL-UNNAMED",
    "--add-opens=java.base/sun.security.x509=ALL-UNNAMED",
    "--add-opens=java.base/sun.util.calendar=ALL-UNNAMED",
    "--add-opens=java.base/sun.util.locale=ALL-UNNAMED",

    "--add-opens=java.logging/java.util.logging=ALL-UNNAMED",
    "--add-opens=java.sql/java.sql=ALL-UNNAMED",
    "--add-opens=java.xml/org.xml.sax.helpers=ALL-UNNAMED",
    "--add-opens=java.xml/com.sun.xml.internal.stream.util=ALL-UNNAMED",
    "--add-opens=jdk.crypto.ec/sun.security.ec=ALL-UNNAMED",
)
