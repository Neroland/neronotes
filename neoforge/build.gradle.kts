import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, the jar name, common/ source, Maven publishing,
// Neroland Core, Sentry JarJar, unit tests, neoforge.mods.toml tokens, runs, ecjCheck - is za.co.neroland.neoforge;
// this file holds what NeroNotes does differently.
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x branch
// (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to the version it prints.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode

// NeroEconomy - OPTIONAL. API on the compile classpath only (the Disk Exchanger pricing bridge in
// compat/neroeconomy, touched only behind isModLoaded("neroeconomy")). Never bundled, never required.
node.siblingCompileOnly("neroeconomy", node.prop("neroeconomy_version")!!)

tasks.named<Test>("test") {
    // Minecraft 1.20.2's registries refuse to initialise without a game bootstrap, which these plain-JVM tests
    // do not run. The suites that build registry keys run on every other cell.
    if (node.mc == "1.20.2") {
        filter {
            excludeTestsMatching("za.co.neroland.neronotes.soundforge.SoundforgeResourcesTest")
        }
    }
    testLogging {
        events("passed", "skipped", "failed")
    }
}
