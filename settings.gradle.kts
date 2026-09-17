plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "aadd"

val aaddDirectory = providers
    .gradleProperty("aaddDirectory")
    .orNull

if (aaddDirectory != null) {
    println("Found configured aadd project")
    includeBuild(aaddDirectory)
}