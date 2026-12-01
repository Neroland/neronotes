import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.artifacts.repositories.ArtifactRepository
import org.gradle.api.artifacts.repositories.AuthenticationSupported
import org.gradle.api.artifacts.repositories.UrlArtifactRepository
import org.gradle.authentication.http.BasicAuthentication
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.EclipseModel
import org.gradle.plugins.ide.eclipse.model.SourceFolder
import java.io.File
import java.util.Properties
import java.util.regex.Pattern

// =====================================================================
// Stonecutter controller — this IS the root project's build script.
// (Stonecutter repoints rootProject.buildFileName here, so the root
// build config lives in this file.)
//
// Holds: (a) the active version checked out in the IDE, (b) the shared
// config applied to every loader node, (c) the shared-common source roots.
// =====================================================================
plugins {
    id("dev.kikugie.stonecutter")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the
// generated `stonecutterSwitchTo26_1_2` / `...26_2` tasks (or the IDE button).
// A string LITERAL — Stonecutter rewrites it in place on switch.
stonecutter active "26.2"

allprojects {
    group = rootProject.property("mod_group_id")!!
    version = rootProject.property("mod_version")!!
}

// Mechanical renames for Minecraft lines older than the source state (the source is written for 26.x).
// Applied, in order, to the shared common/ Java source of every node whose version is below `below`,
// AFTER Stonecutter's own //? processing. Only for pure renames Mojang made with no behaviour change;
// anything else uses //? if blocks in the source. Loader src/ trees do NOT get these (use //? there).
// `from` is a Java regex and `to` a Java replacement string (`$1` = group 1), exactly as
// String.replaceAll reads them.
data class LegacyRename(val below: String, val from: String, val to: String)

val legacyRenames = listOf(
    LegacyRename("1.20.5", """UUIDUtil\.STREAM_CODEC\.decode\(buf\)""", "buf.readUUID()"),
    LegacyRename("1.20.5", """UUIDUtil\.STREAM_CODEC\.encode\(buf,\s*payload\.owner\(\)\)""", "buf.writeUUID(payload.owner())"),
    LegacyRename("1.20.2", """NbtAccounter\.create\(""", "new NbtAccounter("),
    LegacyRename("1.20.5", """due\.dueNotes\(\)\.getFirst\(\)""", "due.dueNotes().get(0)"),
    LegacyRename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)"),
    LegacyRename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)"),
    LegacyRename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)"),
    LegacyRename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)"),
    LegacyRename("1.20.5", """(ValueInput|ValueOutput)\.of\((\w+), registries\)""", "\$1.of(\$2, null)"),
    LegacyRename("1.20.5", """CompoundTag getUpdateTag\(HolderLookup\.Provider registries\)""", "CompoundTag getUpdateTag()"),
    LegacyRename("1.20.5", """super\.getUpdateTag\(registries\)""", "super.getUpdateTag()"),
    LegacyRename("1.20.5", """saveCustomOnly\(registries\)""", "saveWithoutMetadata()"),
    LegacyRename("1.20.5", """\bItemStack\.OPTIONAL_CODEC\b""", "ItemStack.CODEC"),
    LegacyRename("1.20.5", """import net\.minecraft\.network\.codec\.ByteBufCodecs;""", "import za.co.neroland.neronotes.network.LegacyNotesCodecs;"),
    LegacyRename("1.20.5", """\bByteBufCodecs\.""", "LegacyNotesCodecs."),
    LegacyRename("1.20.5", """(?<=<)ByteBuf(?=,)""", "net.minecraft.network.FriendlyByteBuf"),
    LegacyRename("1.20.5", """\bItem\.TooltipContext context\b""", "net.minecraft.world.level.Level context"),
    LegacyRename("1.20.5", """\bprotected (void tick|void neighborChanged|void onRemove|BlockState rotate|BlockState mirror|RenderShape getRenderShape|VoxelShape getShape|boolean isSignalSource|int getSignal|int getDirectSignal)\(""", "public \$1("),
    LegacyRename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()"),
    LegacyRename("1.20.5", """import net\.minecraft\.network\.RegistryFriendlyByteBuf;""", "import net.minecraft.network.FriendlyByteBuf;"),
    LegacyRename("1.20.5", """\bRegistryFriendlyByteBuf\b""", "FriendlyByteBuf"),
    LegacyRename("1.20.5", """import net\.minecraft\.network\.codec\.StreamCodec;""", "import za.co.neroland.nerolandcore.network.legacy.LegacyStreamCodec;"),
    LegacyRename("1.20.5", """\bStreamCodec\b""", "LegacyStreamCodec"),
    LegacyRename("1.20.5", """import net\.minecraft\.network\.protocol\.common\.custom\.CustomPacketPayload;""", "import za.co.neroland.nerolandcore.network.legacy.LegacyPayload;"),
    LegacyRename("1.20.5", """(?<![.\w])CustomPacketPayload\b""", "LegacyPayload"),
    // 1.21.11 renamed ResourceLocation -> Identifier and ResourceKey.location() -> identifier().
    LegacyRename("1.21.11", """\bIdentifier\b""", "ResourceLocation"),
    LegacyRename("1.21.11", """\.identifier\(\)""", ".location()"),
    LegacyRename("1.21", """\b((?:net\.minecraft\.resources\.)?ResourceLocation)\s*\.(?:fromNamespaceAndPath|parse|withDefaultNamespace)\(""", "new \$1("),
    // 26.1 renamed GuiGraphics -> GuiGraphicsExtractor and its drawString(..) -> text(..). The text()
    // rename is keyed on the receiver names this codebase uses for the graphics object (g / graphics).
    LegacyRename("26.1", """\bGuiGraphicsExtractor\b""", "GuiGraphics"),
    // 1.21.1-1.21.4 have no SavedDataType and an abstract NBT SavedData.save(..). Core ships look-alikes
    // in data.compat; stores are declared through data.SavedDataCompat, so only these two lines differ.
    LegacyRename("1.21.5", """import net\.minecraft\.world\.level\.saveddata\.SavedDataType;""", "import za.co.neroland.nerolandcore.data.compat.SavedDataType;"),
    LegacyRename("1.21.5", """(\bclass\s+\w+\s+)extends\s+SavedData\b""", "\$1extends za.co.neroland.nerolandcore.data.compat.CodecSavedData"),
    LegacyRename("26.1", """\b(g|graphics|guiGraphics)\.text\(""", "\$1.drawString("),
    // 1.21.2 renamed Registry.get(ResourceLocation|ResourceKey) -> getValue(..) (same arguments, same result).
    // Keyed on BuiltInRegistries receivers so Map.Entry/BlockState getValue(..) calls are left alone.
    LegacyRename("1.21.2", """\b(BuiltInRegistries\.[A-Z_]+)\.getValue\(""", "\$1.get("),
    // 1.21.1-1.21.5 have no ValueInput/ValueOutput (block entities load/save a CompoundTag + registry
    // lookup). Core ships look-alikes in data.compat; the save/load overrides themselves are //? blocks.
    LegacyRename("1.21.6", """import net\.minecraft\.world\.level\.storage\.ValueInput;""", "import za.co.neroland.nerolandcore.data.compat.ValueInput;"),
    LegacyRename("1.21.6", """import net\.minecraft\.world\.level\.storage\.ValueOutput;""", "import za.co.neroland.nerolandcore.data.compat.ValueOutput;"),
    // Loader APIs renamed for 26.1: Fabric Transfer's ContainerStorage was InventoryStorage, the payload
    // registries were playS2C/playC2S; Forge's ModList was an instance (ModList.get()).
    LegacyRename("26.1", """\bContainerStorage\b""", "InventoryStorage"),
    LegacyRename("26.1", """PayloadTypeRegistry\.clientboundPlay\(\)""", "PayloadTypeRegistry.playS2C()"),
    LegacyRename("26.1", """PayloadTypeRegistry\.serverboundPlay\(\)""", "PayloadTypeRegistry.playC2S()"),
    LegacyRename("26.1", """\bModList\.(getMods|isLoaded|getModContainerById)\(""", "ModList.get().\$1("),
    // --- NeroNotes additions ---
    // 1.21.2 made blocks/items carry their registry key in their Properties (mandatory .setId(key)); before
    // it the method does not exist and the id comes from registration alone.
    LegacyRename("1.21.2", """\.setId\(key\)""", ""),
    // 1.21.2 added Item.Properties.useBlockDescriptionPrefix(); before it a BlockItem already takes its
    // name from the block's description id, so the call is simply dropped.
    LegacyRename("1.21.2", """\.useBlockDescriptionPrefix\(\)""", ""),
    // 26.1 renamed GuiGraphics.drawCenteredString(..) -> centeredText(..) (same arguments), keyed on the
    // receiver names this codebase uses for the graphics object.
    LegacyRename("26.1", """\b(g|graphics|guiGraphics|extractor)\.centeredText\(""", "\$1.drawCenteredString("),
)

fun applyRenames(text: String, renames: List<LegacyRename>): String =
    renames.fold(text) { t, r -> Pattern.compile(r.from).matcher(t).replaceAll(r.to) }

fun renamesKey(renames: List<LegacyRename>): String = renames.joinToString("|") { "${it.from}->${it.to}" }

// Shared common source — pulled into every loader node (single copy -> no drift).
// Dynamic, machine-independent paths (resolved from rootProject.projectDir). The loader scripts read
// them as rootProject.extra["commonJava"] / rootProject.extra["commonResources"].
val commonJava = "${rootProject.projectDir}/common/src/main/java"
val commonResources = "${rootProject.projectDir}/common/src/main/resources"
extra["commonJava"] = commonJava
extra["commonResources"] = commonResources

// ---------------------------------------------------------------------------
// JSON helpers for the build-time datapack rewrites below. JsonSlurper/JsonOutput are Groovy's, which
// Gradle always ships, so the generated files are byte-identical to the Groovy build's.
// ---------------------------------------------------------------------------

/** Groovy truth: null, false, 0, "" and empty collections/maps are false. Mirrors the old `?:` fallbacks. */
fun truthy(v: Any?): Boolean = when (v) {
    null -> false
    is Boolean -> v
    is Number -> v.toDouble() != 0.0
    is CharSequence -> v.isNotEmpty()
    is Collection<*> -> v.isNotEmpty()
    is Map<*, *> -> v.isNotEmpty()
    else -> true
}

/** Groovy's `a ?: b`. */
fun orElse(a: Any?, b: Any?): Any? = if (truthy(a)) a else b

@Suppress("UNCHECKED_CAST")
fun jsonMap(v: Any?): MutableMap<String, Any?> = v as MutableMap<String, Any?>

@Suppress("UNCHECKED_CAST")
fun jsonMapOrNull(v: Any?): MutableMap<String, Any?>? = v as? MutableMap<String, Any?>

fun relPath(root: File, f: File): String = root.toPath().relativize(f.toPath()).toString().replace('\\', '/')

fun writePrettyJson(dst: File, value: Any?) {
    dst.parentFile.mkdirs()
    dst.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(value)), Charsets.UTF_8)
}

/**
 * Rewrites the 26.x dimension types and worldgen into an older Minecraft line's format (see the comment at the
 * registration of legacyWorldgen below). `below(v)` answers "is this node's Minecraft older than v".
 */
fun writeLegacyWorldgen(base: File, outDir: File, below: (String) -> Boolean) {
    val slurper = JsonSlurper()
    val files = LinkedHashMap<String, MutableMap<String, Any?>>() // "data/<ns>/<kind>/<path>.json" -> parsed json
    val worldgenPath = Regex("""data/[^/]+/(dimension_type|dimension|worldgen/(biome|noise_settings|configured_feature))/.+\.json""")
    base.walkTopDown().filter { it.isFile }.forEach { f ->
        val rel = relPath(base, f)
        if (worldgenPath.matches(rel)) {
            files[rel] = jsonMap(slurper.parse(f))
        }
    }
    fun kind(rel: String): String {
        val p = rel.split('/')
        return if (p[2] == "worldgen") p[3] else p[2]
    }
    fun idOf(rel: String): String { // data/ns/<kind dirs>/name.json -> ns:name
        val p = rel.split('/')
        return p[1] + ":" + p.subList(if (p[2] == "worldgen") 4 else 3, p.size).joinToString("/").replace(Regex("""\.json$"""), "")
    }
    // Attributes that only exist from 26.1 (1.21.11 rejects the unknown id); older lines have no equivalent.
    val only26 = listOf("minecraft:visual/ambient_light_color", "minecraft:visual/block_light_tint",
            "minecraft:visual/night_vision_color")
    // Fields 26.1 added to dimension_type; 1.21.11 has neither (the dragon fight is tied to the End there).
    val only26Fields = listOf("default_clock", "has_ender_dragon_fight")
    // 26.x `skybox` -> pre-1.21.11 `effects`.
    val skyEffects = mapOf("overworld" to "minecraft:overworld", "end" to "minecraft:the_end", "none" to "minecraft:the_nether")
    val legacy = below("1.21.11") // no environment attributes at all: the pre-1.21.11 field set
    fun rgb(v: Any?): Any? = if (v is String) (v.substring(1).toLong(16) and 0xFFFFFFL).toInt() else v
    fun alpha(v: Any?): Int = if (v is String && v.length == 9) v.substring(1, 3).toInt(16) else 255
    // A fixed sun angle (0 = noon, degrees) as the fixed day time old lines take, inverting their
    // celestial angle curve f(d) = (2d + 0.5 - cos(pi d) / 2) / 3 with d = frac(time / 24000 - 0.25).
    fun fixedTime(deg: Number): Long {
        val f = ((deg.toDouble() % 360) + 360) % 360 / 360.0
        var lo = 0.0
        var hi = 1.0
        for (i in 0 until 50) {
            val mid = (lo + hi) / 2
            if ((mid * 2 + 0.5 - Math.cos(mid * Math.PI) / 2) / 3 < f) {
                lo = mid
            } else {
                hi = mid
            }
        }
        return Math.round(((lo + 0.25) % 1.0) * 24000) % 24000
    }
    fun attributesOf(j: Map<String, Any?>): Map<String, Any?> =
            (jsonMapOrNull(orElse(j["attributes"], null)) ?: emptyMap<String, Any?>()).filterKeys { it !in only26 }
    val types = LinkedHashMap<String, MutableMap<String, Any?>>()
    files.filter { kind(it.key) == "dimension_type" }.forEach { (rel, j) -> types[idOf(rel)] = j }
    // Which dimension type's attributes a biome sits under: a level stem listing it, else the type whose
    // name prefixes the biome's (e.g. terraformed_mars_* -> mars). Unmatched biomes get vanilla defaults.
    val typeOfBiome = LinkedHashMap<String, Any?>()
    fun ids(o: Any?): List<String> = when (o) {
        is Map<*, *> -> o.values.flatMap { ids(it) }
        is List<*> -> o.flatMap { ids(it) }
        is String -> if (o.contains(':')) listOf(o) else emptyList()
        else -> emptyList()
    }
    files.filter { kind(it.key) == "dimension" }.forEach { (_, j) ->
        val generator = jsonMapOrNull(j["generator"])
        val settings = generator?.get("settings")
        ids(listOf(generator?.get("biome_source"), if (settings is Map<*, *>) settings["biome"] else null)).forEach {
            typeOfBiome.putIfAbsent(it, j["type"])
        }
    }
    fun typeFor(biome: String): String? {
        val known = typeOfBiome[biome]
        if (truthy(known)) {
            return known.toString()
        }
        return types.keys.find { t ->
            val ns = t.split(':')[0]
            val n = t.split(':')[1]
            val b = biome.split(':')
            b[0] == ns && (b[1] == n || b[1].startsWith(n + "_") || b[1].startsWith("terraformed_" + n + "_"))
        }
    }
    val out = LinkedHashMap<String, Any?>()
    files.forEach { (rel, j) ->
        when (kind(rel)) {
            "dimension_type" -> {
                val a = attributesOf(j)
                if (!legacy) {
                    val t = LinkedHashMap(j.filterKeys { it !in only26Fields })
                    if (j["attributes"] != null) {
                        t["attributes"] = a
                    }
                    out[rel] = t
                } else {
                    val bed = jsonMap(orElse(a["minecraft:gameplay/bed_rule"],
                            linkedMapOf<String, Any?>("can_sleep" to "when_dark", "can_set_spawn" to "always")))
                    val t = LinkedHashMap<String, Any?>()
                    listOf("ambient_light", "coordinate_scale", "has_ceiling", "has_skylight", "height", "infiniburn",
                            "logical_height", "min_y", "monster_spawn_block_light_limit", "monster_spawn_light_level").forEach {
                        if (j.containsKey(it)) {
                            t[it] = j[it]
                        }
                    }
                    t["bed_works"] = bed["explodes"] != true
                    t["effects"] = skyEffects[orElse(j["skybox"], "overworld").toString()]
                    if (j["has_fixed_time"] == true) {
                        t["fixed_time"] = fixedTime(orElse(a["minecraft:visual/sun_angle"], 0) as Number)
                    }
                    t["has_raids"] = a["minecraft:gameplay/can_start_raid"] != false
                    // `natural` gated sleeping/spawn-setting, portal piglins and working clocks/compasses.
                    t["natural"] = a["minecraft:gameplay/nether_portal_spawns_piglin"] == true || bed["can_sleep"] != "never"
                    t["piglin_safe"] = a["minecraft:gameplay/piglins_zombify"] == false
                    t["respawn_anchor_works"] = a["minecraft:gameplay/respawn_anchor_works"] == true
                    t["ultrawarm"] = a["minecraft:gameplay/water_evaporates"] == true
                    val cloud = orElse(a["minecraft:visual/cloud_color"], "#00000000")
                    if (!below("1.21.6") && alpha(cloud) > 0 && rgb(cloud) != 0) {
                        t["cloud_height"] = Math.round((orElse(a["minecraft:visual/cloud_height"], 192.33) as Number).toDouble()).toInt()
                    }
                    out[rel] = LinkedHashMap(t.toSortedMap())
                }
            }
            "biome" -> {
                val a = attributesOf(j)
                if (!legacy) {
                    val b = LinkedHashMap(j)
                    if (j["attributes"] != null) {
                        b["attributes"] = a
                    }
                    out[rel] = b
                } else {
                    // A biome no planet claims (generic terraformed ones) keeps vanilla overworld's sky and fog.
                    val dim = jsonMapOrNull(orElse(typeFor(idOf(rel))?.let { types[it] }?.get("attributes"), null))
                            ?: mapOf<String, Any?>("minecraft:visual/sky_color" to 7907327, "minecraft:visual/fog_color" to 12638463)
                    fun attr(k: String): Any? = if (a.containsKey(k)) a[k] else dim[k] // biome layer overrides the dimension
                    val e = LinkedHashMap<String, Any?>()
                    (jsonMapOrNull(orElse(j["effects"], null)) ?: emptyMap<String, Any?>()).forEach { (k, v) ->
                        if (k != "dry_foliage_color" || !below("1.21.5")) {
                            e[k] = if (k.endsWith("_color")) rgb(v) else v
                        }
                    }
                    e["sky_color"] = rgb(orElse(attr("minecraft:visual/sky_color"), 0))
                    e["fog_color"] = rgb(orElse(attr("minecraft:visual/fog_color"), 0))
                    e["water_fog_color"] = rgb(orElse(attr("minecraft:visual/water_fog_color"), 329011))
                    e.putIfAbsent("water_color", 4159204)
                    val sounds = jsonMapOrNull(orElse(attr("minecraft:audio/ambient_sounds"), null)) ?: emptyMap<String, Any?>()
                    if (truthy(sounds["loop"])) {
                        e["ambient_sound"] = sounds["loop"]
                    }
                    if (truthy(sounds["mood"])) {
                        e["mood_sound"] = sounds["mood"]
                    }
                    val additions = sounds["additions"]
                    val adds = if (additions is List<*>) additions.firstOrNull() else additions
                    if (truthy(adds)) {
                        e["additions_sound"] = adds
                    }
                    val music = jsonMapOrNull(attr("minecraft:audio/background_music"))?.get("default")
                    if (truthy(music)) {
                        val m = LinkedHashMap<String, Any?>()
                        m["replace_current_music"] = false // required before 26.1
                        m.putAll(jsonMap(music))
                        e["music"] = if (below("1.21.4")) m else listOf(linkedMapOf<String, Any?>("data" to m, "weight" to 1))
                    }
                    val b = LinkedHashMap(j.filterKeys { it != "attributes" })
                    b["effects"] = LinkedHashMap(e.toSortedMap())
                    if (below("1.21.2") && b["carvers"] is List<*>) {
                        b["carvers"] = linkedMapOf("air" to b["carvers"])
                    }
                    out[rel] = b
                }
            }
            "noise_settings" -> {
                val router = jsonMapOrNull(j["noise_router"])
                val p = router?.get("preliminary_surface_level")
                if (below("1.21.9") && p != null) {
                    // find_top_surface(density - 0.390625) is the old initial_density_without_jaggedness.
                    val d = if (p is Map<*, *> && p["type"] == "minecraft:find_top_surface") p["density"] else p
                    val init = if (d is Map<*, *> && d["type"] == "minecraft:add" && (d["argument1"] as? Number)?.toDouble() == -0.390625) {
                        d["argument2"]
                    } else {
                        linkedMapOf<String, Any?>("type" to "minecraft:add", "argument1" to 0.390625, "argument2" to d)
                    }
                    val r = LinkedHashMap(router!!.filterKeys { it != "preliminary_surface_level" })
                    r["initial_density_without_jaggedness"] = init
                    out[rel] = LinkedHashMap(j).apply { put("noise_router", LinkedHashMap(r.toSortedMap())) }
                }
            }
            "configured_feature" -> {
                // 26.1 made the lake's block checks configurable; older lines hard-code the same defaults.
                if (j["type"] == "minecraft:lake") {
                    val config = jsonMap(j["config"]).filterKeys {
                        it !in listOf("can_place_feature", "can_replace_with_air_or_fluid", "can_replace_with_barrier")
                    }
                    out[rel] = LinkedHashMap(j).apply { put("config", LinkedHashMap(config)) }
                }
            }
        }
    }
    out.forEach { (rel, j) -> writePrettyJson(File(outDir, rel), j) }
}

// ---------------------------------------------------------------------------
// Python helpers for the on-demand asset tasks at the bottom (syncModels, genAssets).
// Python is auto-detected (python/py/python3 + pyenv shims); override with -PpythonCmd=<path>.
// ---------------------------------------------------------------------------
val isWindows = System.getProperty("os.name").lowercase().contains("win")

fun pyenvRoot(): String? {
    var root = System.getenv("PYENV_ROOT") ?: System.getenv("PYENV")
    if (root.isNullOrEmpty() && !System.getenv("USERPROFILE").isNullOrEmpty()) {
        root = System.getenv("USERPROFILE") + "\\.pyenv\\pyenv-win"
    }
    if (root.isNullOrEmpty() && !System.getenv("HOME").isNullOrEmpty()) {
        root = System.getenv("HOME") + "/.pyenv"
    }
    return root
}

data class ProcResult(val exit: Int, val out: String, val err: String)

/** Runs a command in `dir`, draining stdout/stderr (so a chatty child never blocks), and waits for it. */
fun runCommand(command: List<String>, dir: File): ProcResult {
    val full = if (isWindows) listOf("cmd", "/c") + command else command
    val proc = ProcessBuilder(full).directory(dir).start()
    var err = ""
    val errReader = Thread { err = proc.errorStream.bufferedReader().readText() }
    errReader.start()
    val out = proc.inputStream.bufferedReader().readText()
    errReader.join()
    return ProcResult(proc.waitFor(), out, err)
}

/** The Python commands tried, in order: -PpythonCmd, python/py/python3, then the pyenv shim and binary. */
fun pythonCandidates(pythonOverride: String?, pyenv: String?): List<List<String>> {
    val candidates = mutableListOf<List<String>>()
    if (!pythonOverride.isNullOrEmpty()) {
        candidates += listOf(pythonOverride)
    }
    candidates += listOf(listOf("python"), listOf("py"), listOf("python3"))
    if (!pyenv.isNullOrEmpty()) {
        val r = pyenv.replace(Regex("""[\\/]+$"""), "")
        candidates += listOf(r + (if (isWindows) "\\shims\\python.bat" else "/shims/python"))
        candidates += listOf(r + (if (isWindows) "\\bin\\python.exe" else "/bin/python"))
    }
    return candidates
}

fun findPython(repoRoot: File, candidates: List<List<String>>): List<String>? {
    for (c in candidates) {
        try {
            if (runCommand(c + "--version", repoRoot).exit == 0) {
                return c
            }
        } catch (ignored: Exception) {
        }
    }
    return null
}

/** Runs one repo Python tool, echoing its stdout and failing the build (with its stderr) on a non-zero exit. */
fun runPythonTool(python: List<String>, args: List<String>, repoRoot: File, label: String) {
    val proc = runCommand(python + args, repoRoot)
    if (proc.out.isNotEmpty()) {
        println(proc.out.trim())
    }
    if (proc.exit != 0) {
        throw GradleException("$label failed (exit ${proc.exit}):\n${proc.err}")
    }
}

// GitHub Packages repository settings shared by the maven and ivy flavours below.
fun <T> configurePackage(repo: T, repoName: String, repoSlug: String, packageGroup: String, gprUser: String, gprKey: String)
        where T : ArtifactRepository, T : UrlArtifactRepository, T : AuthenticationSupported {
    repo.name = repoName
    repo.url = uri("https://maven.pkg.github.com/Neroland/$repoSlug")
    repo.credentials {
        username = gprUser
        password = gprKey
    }
    repo.authentication { create<BasicAuthentication>("basic") }
    repo.content { includeGroup(packageGroup) }
}

subprojects {
    apply(plugin = "java")

    // Minecraft 1.21.x runs on Java 21, so its cells must emit Java 21 bytecode (and may not use
    // Java 22+ language features). 26.x cells stay on Java 25. A node's project name IS its MC version.
    val java17Versions = listOf("1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4")
    val javaRelease = if (name in java17Versions) 17 else (if (name.startsWith("1.")) 21 else 25)
    extra["javaRelease"] = javaRelease

    if (name == "1.20" || name.startsWith("1.20.")) {
        val packFormats = mapOf(
                "1.20" to listOf(15, 15), "1.20.1" to listOf(15, 15), "1.20.2" to listOf(18, 18),
                "1.20.3" to listOf(22, 26), "1.20.4" to listOf(22, 26), "1.20.5" to listOf(32, 41), "1.20.6" to listOf(32, 41)
        )[name]
        tasks.named<ProcessResources>("processResources") {
            val pr = this
            inputs.property("packFormats", packFormats)
            eachFile {
                path = path.replaceFirst(Regex("""^(data/[^/]+/)(advancement|loot_table|recipe|structure)/"""), "\$1\$2s/")
                        .replaceFirst(Regex("""^(data/[^/]+/tags/)(block|entity_type|fluid|item)/"""), "\$1\$2s/")
            }
            includeEmptyDirs = false
            if (javaRelease == 17) {
                filesMatching("**/*.mixins.json") {
                    filter { line: String -> line.replace("JAVA_21", "JAVA_17") }

                }
            }
            doLast {
                if (javaRelease == 17) {
                    val jsonReader = JsonSlurper()
                    project.fileTree(pr.destinationDir).matching {
                        include("data/neronotes/advancements/recipes/**/*.json")
                    }.forEach { file ->
                        val advancement = jsonMap(jsonReader.parse(file))
                        jsonMap(advancement["criteria"]).values.forEach { c ->
                            val criterion = jsonMap(c)
                            if (criterion["trigger"] == "minecraft:inventory_changed") {
                                (jsonMap(criterion["conditions"])["items"] as List<*>?)?.forEach { p ->
                                    val predicate = jsonMap(p)
                                    if (predicate["items"] is String) {
                                        val item = predicate.remove("items") as String
                                        if (item.startsWith("#")) {
                                            predicate["tag"] = item.substring(1)
                                        } else {
                                            predicate["items"] = listOf(item)
                                        }
                                    }
                                }
                            }
                        }
                        file.writeText(JsonOutput.toJson(advancement), Charsets.UTF_8)
                    }
                }
                val metadata = File(pr.destinationDir, "pack.mcmeta")
                val pack = jsonMap(jsonMap(JsonSlurper().parse(metadata))["pack"])
                metadata.writeText(JsonOutput.toJson(mapOf(
                        "pack" to mapOf("description" to pack["description"], "pack_format" to packFormats!![0], "supported_formats" to packFormats)
                )), Charsets.UTF_8)
            }
        }
    }

    configure<JavaPluginExtension> {
        toolchain.languageVersion = JavaLanguageVersion.of(javaRelease)
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = javaRelease
    }

    repositories {
        mavenLocal() // Neroland Core (nerolandcore-<loader>-<mc>) published locally; see USING-CORE.md
        // Neroland Core from GitHub Packages — resolves in CI and on fresh clones, where mavenLocal is
        // empty. mavenLocal() above still wins for local devs who run Core's publishToMavenLocal.
        // Auth: gradle props gpr.user/gpr.key, else env GITHUB_ACTOR/GITHUB_TOKEN. Lazy orNull so a
        // local build that resolves Core from mavenLocal never needs a token. See USING-CORE.md.
        val gprUser = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
        val gprKey = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
        if (gprUser != null && gprKey != null) {
            val addPackages = { repoName: String, repoSlug: String, packageGroup: String ->
                // ForgeGradle forwards Maven repository URLs to Mavenizer without credentials or content filters.
                // The sibling publications are dependency-free jars at Maven-layout paths.
                if (project.parent?.name == "forge") {
                    ivy {
                        configurePackage(this, repoName, repoSlug, packageGroup, gprUser, gprKey)
                        patternLayout {
                            setM2compatible(true)
                            artifact("[organisation]/[module]/[revision]/[artifact]-[revision](-[classifier]).[ext]")
                        }
                        metadataSources { artifact() }
                    }
                } else {
                    maven { configurePackage(this, repoName, repoSlug, packageGroup, gprUser, gprKey) }
                }
            }
            addPackages("NerolandCoreGitHubPackages", "neroland-core", "za.co.neroland.nerolandcore")
            addPackages("NeroEconomyGitHubPackages", "neroeconomy", "za.co.neroland.neroeconomy")
        }
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://maven.minecraftforge.net/")
        maven { name = "BlameJared"; url = uri("https://maven.blamejared.com/") } // JEI
        // CurseMaven — EMI Unofficial Port (optional EMI compat). Restricted to its group so nothing else resolves here.
        maven {
            name = "CurseMaven"
            url = uri("https://cursemaven.com")
            content { includeGroup("curse.maven") }
        }
    }

    // Generate static Eclipse projects (.project/.classpath) ONLY for the version
    // NODES (:fabric:26.1.2, :neoforge:26.2, :forge:26.2, ...), NOT the branch-parent containers
    // (:fabric / :neoforge / :forge) or root. A node lives INSIDE its branch dir
    // (fabric/versions/26.2); if the branch parent ALSO carried a .project, the redhat
    // Java extension would reject the nested node ("not a valid java project"). Keeping
    // branch parents as plain folders lets VS Code import each node as a standalone project.
    val isNode = parent?.parent != null

    // Stonecutter only preprocesses a node's own src/ tree; the shared common/ source above is spliced
    // in raw, so it could never carry `//? if >=26.3 {` blocks. Route it through Stonecutter's public
    // process() API for every NON-active node (output under build/generated/stonecutter-common/java).
    // The active node keeps the raw folder, so the IDE still edits the real files. Keep common/ in the
    // vcsVersion state, exactly like the loader src/ trees.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || sc.current.isActive) {
                return@afterEvaluate
            }
            val raw = File(commonJava).canonicalFile
            val outRel = "build/generated/stonecutter-common/java"
            val outDir = node.file(outRel)
            // Mechanical renames that apply to this node (see legacyRenames below), in order.
            val renames = legacyRenames.filter { sc.eval(sc.current.version, "<" + it.below) }
            // Preprocess one shared source tree (//? blocks + mechanical renames) into a node-local copy.
            val processTree = { srcRoot: File, dstRel: String ->
                val dstRoot = node.file(dstRel)
                node.delete(dstRoot)
                srcRoot.walkTopDown().filter { it.isFile }.forEach { f ->
                    val rel = relPath(srcRoot, f)
                    val dst = File(dstRoot, rel)
                    if (f.name.endsWith(".java") && f.readText(Charsets.UTF_8).contains("//?")) {
                        sc.process(f, "$dstRel/$rel")
                    } else {
                        dst.parentFile.mkdirs()
                        dst.writeBytes(f.readBytes())
                    }
                    if (f.name.endsWith(".java") && renames.isNotEmpty()) {
                        dst.writeText(applyRenames(dst.readText(Charsets.UTF_8), renames), Charsets.UTF_8)
                    }
                }
            }
            val processCommon = node.tasks.register("stonecutterProcessCommon") {
                group = "stonecutter"
                description = "Preprocesses the shared common/ Java source for this Minecraft version."
                inputs.dir(raw)
                inputs.property("mc", sc.current.version)
                inputs.property("renames", renamesKey(renames))
                outputs.dir(outDir)
                doLast {
                    processTree(raw, outRel)
                }
            }
            // The loader src/ trees are preprocessed by Stonecutter's own stonecutterGenerate task; apply the same
            // mechanical renames to its output so loader code follows the same rules as common/.
            val scGen = node.tasks.findByName("stonecutterGenerate")
            if (scGen != null && renames.isNotEmpty()) {
                scGen.inputs.property("legacyRenames", renamesKey(renames))
                scGen.doLast {
                    scGen.outputs.files.forEach { root ->
                        if (!root.exists()) {
                            return@forEach
                        }
                        root.walkTopDown().filter { it.isFile && it.name.endsWith(".java") }.forEach { f ->
                            val text = f.readText(Charsets.UTF_8)
                            val out = applyRenames(text, renames)
                            if (out != text) {
                                f.writeText(out, Charsets.UTF_8)
                            }
                        }
                    }
                }
            }
            // Re-setting srcDirs resolves every entry to a plain File, which would drop Stonecutter's own
            // task dependency on its generated sources, so re-attach it to the untouched entries.
            val nodeSourceSets = node.the<SourceSetContainer>()
            val scGenerate = node.tasks.findByName("stonecutterGenerate")
            val javaSrc = nodeSourceSets["main"].java
            javaSrc.setSrcDirs(javaSrc.srcDirs.map {
                if (it.canonicalFile == raw) {
                    node.files(outDir).builtBy(processCommon)
                } else if (scGenerate != null) {
                    node.files(it).builtBy(scGenerate)
                } else {
                    it
                }
            })
            // The shared unit tests (common/src/test/java, wired into a node's test source set by its loader
            // build script) are written against the same 26.x source state, so they get the same treatment.
            val rawTest = File("${rootProject.projectDir}/common/src/test/java").canonicalFile
            val testSet = nodeSourceSets.findByName("test")
            if (testSet != null && rawTest.isDirectory && testSet.java.srcDirs.any { it.canonicalFile == rawTest }) {
                val testOutRel = "build/generated/stonecutter-common/test-java"
                val processCommonTest = node.tasks.register("stonecutterProcessCommonTest") {
                    group = "stonecutter"
                    description = "Preprocesses the shared common/ unit-test source for this Minecraft version."
                    inputs.dir(rawTest)
                    inputs.property("mc", sc.current.version)
                    inputs.property("renames", renamesKey(renames))
                    outputs.dir(node.file(testOutRel))
                    doLast {
                        processTree(rawTest, testOutRel)
                    }
                }
                // As for main: keep Stonecutter's own generated test dir wired to the task that produces it.
                val scGenerateTest = node.tasks.findByName("stonecutterGenerateTest")
                testSet.java.setSrcDirs(testSet.java.srcDirs.map {
                    if (it.canonicalFile == rawTest) {
                        node.files(node.file(testOutRel)).builtBy(processCommonTest)
                    } else if (scGenerateTest != null) {
                        node.files(it).builtBy(scGenerateTest)
                    } else {
                        it
                    }
                })
            }
        }
    }

    // Version-specific resource overlays: common/src/main/resources-<mc> is merged OVER the shared
    // common/src/main/resources for every node whose Minecraft version is >= <mc> (later overlays win).
    // Needed where a datapack file's format differs between versions (e.g. 26.3's worldgen/feature).
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
                    ?: return@afterEvaluate
            val base = File(commonResources).canonicalFile
            val verOf = { d: File -> d.name.substring("resources-".length) }
            val overlays = (base.parentFile.listFiles() ?: emptyArray()).filter {
                it.isDirectory && it.name.startsWith("resources-") && sc.eval(sc.current.version, ">=" + verOf(it))
            }.sortedWith { a, b ->
                val x = verOf(a).split('.').filter { it.isNotEmpty() }.map { it.toInt() }
                val y = verOf(b).split('.').filter { it.isNotEmpty() }.map { it.toInt() }
                val n = maxOf(x.size, y.size)
                var result = 0
                for (i in 0 until n) {
                    val c = (if (i < x.size) x[i] else 0).compareTo(if (i < y.size) y[i] else 0)
                    if (c != 0) {
                        result = c
                        break
                    }
                }
                result
            }
            if (overlays.isEmpty()) {
                return@afterEvaluate
            }
            // Stage ONLY the overlays, and ADD that directory as an extra resource srcDir — never
            // rebuild sourceSets.main.resources.srcDirs. Reading srcDirs resolves every entry to a
            // plain File and discards the task that produces it; re-adding them with a blanket
            // builtBy(stonecutterGenerate) silently replaced generateModMetadata as the producer of
            // the generated manifest, so processResources stopped running it and the jar shipped
            // with no fabric.mod.json / mods.toml. Incremental builds hid it (a manifest from an
            // earlier run was still on disk); clean builds failed.
            val outDir = node.file("build/generated/stonecutter-common/resources")
            val mergeResources = node.tasks.register<Sync>("mergeCommonResources") {
                group = "stonecutter"
                description = "Stages the version-specific common/src/main/resources-<mc> overlays."
                duplicatesStrategy = DuplicatesStrategy.INCLUDE // later overlays win over earlier ones
                overlays.forEach { from(it) }
                into(outDir)
            }
            // Appended last, so on a duplicate path the overlay wins over the shared common resources.
            node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(mergeResources))
            node.tasks.named<ProcessResources>("processResources") {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
        }
    }
    // Recipe ingredients: 1.21.2 made a bare item id / "#tag" string a valid ingredient, and the source
    // recipes use that short form. For older nodes, rewrite every data/*/recipe/*.json to the
    // {"item": ..} / {"tag": ..} object form at build time (same files, overlaid last so they win), instead
    // of keeping a second hand-written copy of each recipe.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || !sc.eval(sc.current.version, "<1.21.2")) {
                return@afterEvaluate
            }
            val base = File(commonResources).canonicalFile
            val outDir = node.file("build/generated/legacy-recipes")
            val legacyRecipes = node.tasks.register("legacyRecipes") {
                group = "stonecutter"
                description = "Rewrites short-form recipe ingredients to the pre-1.21.2 object form."
                inputs.dir(base)
                outputs.dir(outDir)
                doLast {
                    node.delete(outDir)
                    val slurper = JsonSlurper()
                    fun conv(v: Any?): Any? {
                        if (v is String) {
                            return if (v.startsWith("#")) linkedMapOf("tag" to v.substring(1)) else linkedMapOf("item" to v)
                        }
                        return if (v is List<*>) v.map { conv(it) } else v
                    }
                    val recipePath = Regex("""data/[^/]+/recipe/.+\.json""")
                    base.walkTopDown().filter { it.isFile }.forEach { f ->
                        val rel = relPath(base, f)
                        if (!recipePath.matches(rel)) {
                            return@forEach
                        }
                        val json = jsonMap(slurper.parse(f))
                        val key = json["key"]
                        if (key is Map<*, *>) {
                            json["key"] = jsonMap(key).mapValuesTo(LinkedHashMap()) { conv(it.value) }
                        }
                        val ingredients = json["ingredients"]
                        if (ingredients is List<*>) {
                            json["ingredients"] = ingredients.map { conv(it) }
                        }
                        listOf("ingredient", "template", "base", "addition").forEach { k ->
                            if (json[k] != null) {
                                json[k] = conv(json[k])
                            }
                        }
                        val result = json["result"]
                        if (sc.eval(sc.current.version, "<1.20.5") && result is Map<*, *> && result["id"] != null) {
                            val r = jsonMap(result)
                            r["item"] = r.remove("id")
                        }
                        val dst = File(outDir, rel)
                        dst.parentFile.mkdirs()
                        dst.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)), Charsets.UTF_8)
                    }
                }
            }
            node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyRecipes))
            node.tasks.named<ProcessResources>("processResources") {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
        }
    }
    // Datapack format: the dimension types and worldgen in common/src/main/resources are written for 26.x. For older
    // nodes, rewrite them at build time into that line's format (same files, overlaid last so they win) instead of
    // keeping per-version copies. 1.21.11 only drops the attributes and fields 26.1 added. Before 1.21.11 a dimension
    // type goes back to the old field set (ultrawarm, natural, bed_works, effects, fixed_time, ...) derived from its
    // attributes, and each biome takes its planet's sky, fog and water-fog colours and sounds into `effects` as ints.
    // Old lines have no equivalent for the ambient light tint, star brightness, sunrise and cloud colours, or a moon
    // that is not opposite the sun, so those are dropped there.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || !sc.eval(sc.current.version, "<26.1")) {
                return@afterEvaluate
            }
            val base = File(commonResources).canonicalFile
            val below = { v: String -> sc.eval(sc.current.version, "<$v") }
            val outDir = node.file("build/generated/legacy-worldgen")
            val legacyWorldgen = node.tasks.register("legacyWorldgen") {
                group = "stonecutter"
                description = "Rewrites the 26.x dimension types and worldgen into this Minecraft line's format."
                inputs.dir(base)
                inputs.property("mc", sc.current.version.toString())
                outputs.dir(outDir)
                doLast {
                    node.delete(outDir)
                    writeLegacyWorldgen(base, outDir, below)
                }
            }
            node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyWorldgen))
            node.tasks.named<ProcessResources>("processResources") {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
        }
    }
    if (isNode) {
        // Compute the unique name HERE (project = the Gradle project); inside the eclipse model block
        // `project` means the Eclipse model, which has no `parent`.
        val nodeEclipseName = "neronotes-${parent!!.name}-$name"
        apply(plugin = "eclipse")
        configure<EclipseModel> {
            project {
                // Multiple nodes share the leaf name ('26.1.2' under fabric/neoforge/forge);
                // give each a unique Eclipse project name.
                name = nodeEclipseName
                // Strip Loom's Buildship nature so VS Code imports the static .classpath
                // instead of attempting a live (failing) Gradle import.
                file {
                    whenMerged(Action<org.gradle.plugins.ide.eclipse.model.Project> {
                        natures.removeAll { it.startsWith("org.eclipse.buildship") }
                        buildCommands.removeAll { it.name.startsWith("org.eclipse.buildship") }
                    })
                }
            }
            // SINGLE SOURCE OF TRUTH: merge tools/ecj.prefs into this node's generated
            // .settings/org.eclipse.jdt.core.prefs so the VS Code Java language server applies the
            // EXACT same compiler-problem severities (and disabled null analysis) as the `ecjCheck`
            // Gradle task. Edit tools/ecj.prefs, re-run `./gradlew eclipse`, reload VS Code.
            jdt {
                file {
                    withProperties {
                        val props = this
                        val prefsFile = rootProject.file("tools/ecj.prefs")
                        if (prefsFile.exists()) {
                            val loaded = Properties()
                            prefsFile.inputStream().use { loaded.load(it) }
                            loaded.stringPropertyNames().forEach { k ->
                                props.setProperty(k, loaded.getProperty(k))
                            }
                        }
                    }
                }
            }
            // De-duplicate source-folder classpath entries. Loom/ModDevGradle + the `eclipse` plugin
            // can emit the SAME generated source dir twice (e.g. build/generated/sources/modMetadata
            // and build/generated/stonecutter/main/resources — once as a real entry, once with
            // excluding="**"), which Eclipse/VS Code rejects as "Build path contains duplicate entry"
            // and refuses to build. Keep one entry per path, preferring the non-excluded (real) one.
            classpath {
                file {
                    whenMerged(Action<Classpath> {
                        val byPath = LinkedHashMap<String, org.gradle.plugins.ide.eclipse.model.ClasspathEntry>()
                        val excludesOf = { e: Any -> if (e is SourceFolder) e.excludes else emptySet<String>() }
                        val pathOf = { e: Any -> (e as org.gradle.plugins.ide.eclipse.model.AbstractClasspathEntry).path }
                        entries.forEach { e ->
                            if (e.kind == "src") {
                                val prev = byPath[pathOf(e)]
                                if (prev == null) {
                                    byPath[pathOf(e)] = e
                                } else {
                                    val prevAll = excludesOf(prev).contains("**")
                                    val curAll = excludesOf(e).contains("**")
                                    if (prevAll && !curAll) {
                                        byPath[pathOf(e)] = e
                                    }
                                }
                            }
                        }
                        val keep = byPath.values.toSet()
                        entries.removeAll { it.kind == "src" && it !in keep }
                    })
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Bidirectional Blockbench <-> Java entity-model sync for the MULTILOADER.
// Runs the shared tools/model_sync.py with --multiloader, so it operates on
// common/src/main/java (the entity model classes carry the
// model_sync:begin/end markers) + the repo-root art/blockbench/entity/*.bbmodel.
// Standalone (NOT auto-wired into compileJava — keeps the green build free of a
// hard Python requirement); run it deliberately when you edit a .bbmodel or the
// marked Java cube block:
//   ./gradlew syncModels                          # auto direction (newest wins)
//   ./gradlew syncModels -PmodelSyncArgs=--check  # report drift, write nothing
//   ./gradlew syncModels -PmodelSyncArgs=--to-java # force .bbmodel -> Java
// Python is auto-detected (python/py/python3 + pyenv shims); override -PpythonCmd=.
// ---------------------------------------------------------------------------
tasks.register("syncModels") {
    group = "neronotes"
    description = "Sync entity-model Blockbench <-> Java for common (tools/model_sync.py --multiloader)."
    // <repo> = the project root (now flattened); run python from there so tools/model_sync.py resolves.
    val repoRoot = rootProject.projectDir
    val pythonOverride = providers.gradleProperty("pythonCmd").orNull
    val pyenv = pyenvRoot()
    val extraArgs = providers.gradleProperty("modelSyncArgs").getOrElse("").split(' ').filter { it.isNotEmpty() }
    doLast {
        val candidates = pythonCandidates(pythonOverride, pyenv)
        val python = findPython(repoRoot, candidates)
                ?: throw GradleException(
                        "model_sync: no Python found (tried $candidates); set -PpythonCmd=<path>. " +
                        "Detected pyenv root: $pyenv")
        runPythonTool(python, listOf("tools/model_sync.py", "--multiloader") + extraArgs, repoRoot, "model_sync")
    }
}

// ---------------------------------------------------------------------------
// Regenerate procedural textures + Blockbench block/item models for the MULTILOADER
// (tools/gen_textures.py + gen_bbmodels.py with --multiloader). Both are ADDITIVE — they
// skip any asset that already exists, so reruns only fill gaps and never overwrite
// committed/edited art. gen_textures needs Pillow (skips gracefully without it). Run on
// demand: `./gradlew genAssets`. Python auto-detected; override -PpythonCmd=.
// ---------------------------------------------------------------------------
tasks.register("genAssets") {
    group = "neronotes"
    description = "Regenerate textures + Blockbench block/item models into common (additive)."
    val repoRoot = rootProject.projectDir
    val pythonOverride = providers.gradleProperty("pythonCmd").orNull
    val pyenv = pyenvRoot()
    doLast {
        val candidates = pythonCandidates(pythonOverride, pyenv)
        val python = findPython(repoRoot, candidates)
                ?: throw GradleException("genAssets: no Python found; set -PpythonCmd=<path>. pyenv root: $pyenv")
        listOf("tools/gen_textures.py", "tools/gen_bbmodels.py").forEach { script ->
            runPythonTool(python, listOf(script, "--multiloader"), repoRoot, script)
        }
    }
}
