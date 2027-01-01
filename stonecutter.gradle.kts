import groovy.json.JsonSlurper
import za.co.neroland.gradle.jsonMap
import za.co.neroland.gradle.relPath
import za.co.neroland.gradle.writePrettyJson

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack rewrites, Eclipse projects, syncModels/genAssets) is za.co.neroland.controller; this
// file holds what NeroNotes does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    // NeroEconomy (optional, compileOnly): mavenLocal() or its GitHub Packages repository.
    sibling("neroeconomy")
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    // 1.20.x Fabric cells share the 1.21.1 access widener.
    fabricLegacyAccessWidener = { if (it == "1.20" || it.startsWith("1.20.")) "1.21.1.accesswidener" else "$it.accesswidener" }
    legacyItemModels = false
    legacyLootMatchTool = false

    // Mechanical renames for older lines, applied after Neroland Core's baseline.
    rename("1.20.5", """UUIDUtil\.STREAM_CODEC\.decode\(buf\)""", "buf.readUUID()")
    rename("1.20.5", """UUIDUtil\.STREAM_CODEC\.encode\(buf,\s*payload\.owner\(\)\)""", "buf.writeUUID(payload.owner())")
    rename("1.20.2", """NbtAccounter\.create\(""", "new NbtAccounter(")
    rename("1.20.5", """due\.dueNotes\(\)\.getFirst\(\)""", "due.dueNotes().get(0)")
    rename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)")
    rename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)")
    rename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)")
    rename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)")
    rename("1.20.5", """(ValueInput|ValueOutput)\.of\((\w+), registries\)""", "\$1.of(\$2, null)")
    rename("1.20.5", """CompoundTag getUpdateTag\(HolderLookup\.Provider registries\)""", "CompoundTag getUpdateTag()")
    rename("1.20.5", """super\.getUpdateTag\(registries\)""", "super.getUpdateTag()")
    rename("1.20.5", """saveCustomOnly\(registries\)""", "saveWithoutMetadata()")
    rename("1.20.5", """\bItemStack\.OPTIONAL_CODEC\b""", "ItemStack.CODEC")
    rename("1.20.5", """import net\.minecraft\.network\.codec\.ByteBufCodecs;""", "import za.co.neroland.neronotes.network.LegacyNotesCodecs;")
    rename("1.20.5", """\bByteBufCodecs\.""", "LegacyNotesCodecs.")
    rename("1.20.5", """(?<=<)ByteBuf(?=,)""", "net.minecraft.network.FriendlyByteBuf")
    rename("1.20.5", """\bItem\.TooltipContext context\b""", "net.minecraft.world.level.Level context")
    rename("1.20.5", """\bprotected (void tick|void neighborChanged|void onRemove|BlockState rotate|BlockState mirror|RenderShape getRenderShape|VoxelShape getShape|boolean isSignalSource|int getSignal|int getDirectSignal)\(""", "public \$1(")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    // --- NeroNotes additions ---
    // 1.21.2 made blocks/items carry their registry key in their Properties (mandatory .setId(key)); before
    // it the method does not exist and the id comes from registration alone.
    rename("1.21.2", """\.setId\(key\)""", "")
    // 1.21.2 added Item.Properties.useBlockDescriptionPrefix(); before it a BlockItem already takes its
    // name from the block's description id, so the call is simply dropped.
    rename("1.21.2", """\.useBlockDescriptionPrefix\(\)""", "")
    // 26.1 renamed GuiGraphics.drawCenteredString(..) -> centeredText(..) (same arguments), keyed on the
    // receiver names this codebase uses for the graphics object.
    rename("26.1", """\b(g|graphics|guiGraphics|extractor)\.centeredText\(""", "\$1.drawCenteredString(")
    rename("1.20.5", """ContainerHelper\.(loadAllItems|saveAllItems)\(([\w.()]+), ([\w()]+), [\w.]*registries(?:\(\))?\)""", "ContainerHelper.\$1(\$2, \$3)")
    // 26.2 moved the open screen and the HUD toggle onto Gui.
    rename("26.2", """\.gui\.screen\(\)""", ".screen")
    rename("26.2", """(\w+)\.gui\.hud\.isHidden\(\)""", "\$1.options.hideGui")
}

// ---------------------------------------------------------------------------
// JSON helpers for the build-time worldgen rewrite below.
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
fun jsonMapOrNull(v: Any?): MutableMap<String, Any?>? = v as? MutableMap<String, Any?>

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

// Datapack format: the dimension types and worldgen in common/src/main/resources are written for 26.x. For older
// nodes, rewrite them at build time into that line's format (same files, overlaid last so they win) instead of
// keeping per-version copies. 1.21.11 only drops the attributes and fields 26.1 added. Before 1.21.11 a dimension
// type goes back to the old field set (ultrawarm, natural, bed_works, effects, fixed_time, ...) derived from its
// attributes, and each biome takes its planet's sky, fog and water-fog colours and sounds into `effects` as ints.
// Old lines have no equivalent for the ambient light tint, star brightness, sunrise and cloud colours, or a moon
// that is not opposite the sun, so those are dropped there.
val commonResources = "${rootProject.projectDir}/common/src/main/resources"
subprojects {
    if (parent?.parent == null) {
        return@subprojects
    }
    afterEvaluate {
        val node = this
        val sc = node.extensions.findByName("stonecutter") as dev.kikugie.stonecutter.build.StonecutterBuildExtension?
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
