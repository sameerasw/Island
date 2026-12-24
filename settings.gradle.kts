import java.util.Properties

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Island"
include(":app")
include(":island-core")

val localProps = Properties().apply {
    val file = file("local.properties")
    if (file.isFile) file.inputStream().use(::load)
}

val configuredEssentialsPath =
    providers.gradleProperty("essentialsDir").orNull?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty("essentials.dir")?.takeIf { it.isNotBlank() }

val essentialsDir: File = file(configuredEssentialsPath ?: "../essentials")

val missingModules = listOf("island-sdk", "island-bridge")
    .filterNot { File(essentialsDir, "$it/build.gradle.kts").isFile }
if (missingModules.isNotEmpty()) {
    throw GradleException(
        "Essentials directory '${essentialsDir.absolutePath}' is missing required module(s): " +
            "${missingModules.joinToString(", ")}. " +
            "Make sure your Essentials repo (or fork) is up to date with upstream 'develop', " +
            "or set 'essentials.dir=/path/to/essentials' in local.properties (or -PessentialsDir=...)."
    )
}

include(":island-sdk")
project(":island-sdk").projectDir = File(essentialsDir, "island-sdk")
include(":island-bridge")
project(":island-bridge").projectDir = File(essentialsDir, "island-bridge")
