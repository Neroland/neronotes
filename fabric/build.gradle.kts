import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom (remap on obfuscated lines), the jar name, common/ source,
// Maven publishing, Neroland Core, Fabric API, Sentry, fabric.mod.json tokens, the access widener, runs, ecjCheck - is
// za.co.neroland.fabric; this file holds what NeroNotes does differently.
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode

// NeroEconomy - OPTIONAL. API on the compile classpath only (the Disk Exchanger pricing bridge in
// compat/neroeconomy, touched only behind isModLoaded("neroeconomy")). Never bundled, never required.
// On obfuscated 1.21.x, Loom remaps the API jar (modCompileOnly).
node.siblingCompileOnly("neroeconomy", node.prop("neroeconomy_version")!!)
