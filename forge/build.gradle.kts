import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer, common/ source,
// Maven publishing, Neroland Core, Sentry, mods.toml tokens, runs, ecjCheck - is za.co.neroland.forge; this file holds
// what NeroNotes does differently.
plugins {
    id("za.co.neroland.forge")
}

val node = nerolandNode

// NeroEconomy - OPTIONAL. API on the compile classpath only (the Disk Exchanger pricing bridge in
// compat/neroeconomy, touched only behind isModLoaded("neroeconomy")). Never bundled, never required.
node.siblingCompileOnly("neroeconomy", node.prop("neroeconomy_version")!!)
