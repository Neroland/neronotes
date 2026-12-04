package za.co.neroland.neronotes.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The Bandstand NeroNotes ships for NeroColonies under {@code data/neronotes/nerocolonies/blueprints/}: three levels
 * of an open-air stage where a colony's Nerans gather, the top one with a Resonant Block of each voice family. It is
 * data only (NeroNotes never depends on NeroColonies), so this test checks the contract NeroColonies applies when it
 * loads it: only {@code neronotes:}, {@code nerolandcore:} and {@code nerocolonies:} blocks (or air), only those
 * namespaces as materials, at least one material, never a Starter Works, {@code upgrade_to} only inside
 * {@code neronotes}; plus what the generator promises: the {@code social} role on every level, no trade, only the
 * seven Resonant Blocks from this mod (never a Resonator, whose owner only a placing player can give it, nor a
 * Soundforge block or a machine), all seven in the top level, a lower level's Resonant Blocks on the same plot cells
 * in the levels above, every material a registered item, and a rising bill. {@code tools/gen_colony_blueprints.py
 * --check} is the fuller structural check (reachability, light, floating blocks). The building morale file beside
 * the blueprints names every level once with a rising {@code bonus} of 1 to 10.
 */
class ColonyBlueprintsTest {

    private static final Set<String> ALLOWED = Set.of("neronotes", "nerolandcore", "nerocolonies");
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");
    private static final List<String> LEVELS = List.of("bandstand_1", "bandstand_2", "bandstand_3");
    /** The only NeroNotes blocks a colony builder may place: inert with no owner, open to anyone's tap. */
    private static final Set<String> FITTINGS = Set.of(
            "neronotes:resonant_block_deep_bass", "neronotes:resonant_block_sub_pad",
            "neronotes:resonant_block_low_drone", "neronotes:resonant_block_percussion",
            "neronotes:resonant_block_synth_texture", "neronotes:resonant_block_glassy_pluck",
            "neronotes:resonant_block_high_lead");
    /** The Neroland Core blocks the generator builds with. */
    private static final Set<String> CORE = Set.of("nerolandcore:nero_alloy_block", "nerolandcore:starsteel_block",
            "nerolandcore:plasma_glass_block", "nerolandcore:void_crystal_block");
    /** NeroColonies' MoraleBonusRules.MAX_BONUS. */
    private static final int MAX_MORALE_BONUS = 10;
    /** Resonant Blocks per level. */
    private static final int[] COUNTS = {0, 0, 7};

    private static Path classpathDir(String resource) {
        URL url = ColonyBlueprintsTest.class.getResource(resource);
        assertNotNull(url, resource + " must be on the test classpath");
        try {
            return Paths.get(url.toURI());
        } catch (URISyntaxException e) {
            throw new AssertionError("could not resolve " + resource, e);
        }
    }

    /** {@code data/neronotes/nerocolonies}. */
    private static Path colonyData() {
        return classpathDir("/data/neronotes/nerocolonies/blueprints").getParent();
    }

    /** {@code assets/neronotes}. */
    private static Path assets() {
        return classpathDir("/assets/neronotes/blockstates").getParent();
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(new String(Files.readAllBytes(file), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    private static Map<String, JsonObject> blueprints() throws IOException {
        Path folder = colonyData().resolve("blueprints");
        Map<String, JsonObject> out = new TreeMap<>();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> list = Files.list(folder)) {
            list.filter(p -> p.toString().endsWith(".json")).forEach(files::add);
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            out.put(name.substring(0, name.length() - 5), read(file));
        }
        return out;
    }

    private static String blockId(String state) {
        int bracket = state.indexOf('[');
        String id = (bracket < 0 ? state : state.substring(0, bracket)).trim();
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private static int width(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().get(0).getAsString().length();
    }

    private static int depth(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().size();
    }

    /** Every placed cell as "x,y,z" to its full state. */
    private static Map<String, String> grid(JsonObject blueprint) {
        JsonObject palette = blueprint.getAsJsonObject("palette");
        JsonArray layers = blueprint.getAsJsonArray("layers");
        Map<String, String> out = new HashMap<>();
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    String key = String.valueOf(row.charAt(x));
                    if (palette.has(key)) {
                        out.put(x + "," + y + "," + z, palette.get(key).getAsString());
                    }
                }
            }
        }
        return out;
    }

    /** Every fitted cell as "state@x,y,z" in plot cells: centred on X, flush with the plot's south edge. */
    private static Set<String> fittedCells(JsonObject blueprint, int plotWidth, int plotDepth) {
        int x0 = (plotWidth - width(blueprint)) / 2;
        int z0 = plotDepth - depth(blueprint);
        Set<String> out = new HashSet<>();
        for (Map.Entry<String, String> cell : grid(blueprint).entrySet()) {
            if (FITTINGS.contains(blockId(cell.getValue()))) {
                String[] c = cell.getKey().split(",");
                out.add(cell.getValue() + "@" + (Integer.parseInt(c[0]) + x0) + "," + c[1] + ","
                        + (Integer.parseInt(c[2]) + z0));
            }
        }
        return out;
    }

    private static Set<String> placed(JsonObject blueprint, Set<String> blocks) {
        Set<String> out = new TreeSet<>();
        for (String state : grid(blueprint).values()) {
            if (blocks.contains(blockId(state))) {
                out.add(blockId(state));
            }
        }
        return out;
    }

    private static int count(JsonObject blueprint, Set<String> blocks) {
        int n = 0;
        for (String state : grid(blueprint).values()) {
            if (blocks.contains(blockId(state))) {
                n++;
            }
        }
        return n;
    }

    @Test
    @DisplayName("three Bandstand levels, each keeping NeroColonies' mod-building rules, as a social building")
    void pure() throws IOException {
        Map<String, JsonObject> all = blueprints();
        assertEquals(new TreeSet<>(LEVELS), all.keySet());
        for (Map.Entry<String, JsonObject> entry : all.entrySet()) {
            String id = entry.getKey();
            JsonObject json = entry.getValue();
            assertFalse("founding".equals(json.get("stage").getAsString()), id + " is a Starter Works");
            assertEquals("civic", json.get("category").getAsString(), id + " category");
            JsonArray roles = json.getAsJsonArray("roles");
            assertNotNull(roles, id + " has no roles");
            assertEquals(1, roles.size(), id + " roles");
            assertEquals("social", roles.get(0).getAsString(), id + " roles");
            assertFalse(json.has("unlocks") && json.getAsJsonArray("unlocks").size() > 0, id + " opens a trade");
            for (Map.Entry<String, JsonElement> palette : json.getAsJsonObject("palette").entrySet()) {
                assertEquals(1, palette.getKey().length(), id + " palette key " + palette.getKey());
                String state = palette.getValue().getAsString();
                String block = blockId(state);
                assertTrue(AIR.contains(block) || ALLOWED.contains(namespace(block)), id + " places " + block);
                if (AIR.contains(block)) {
                    continue;
                }
                assertFalse(state.contains("["), id + " sets properties on " + block);
                if ("neronotes".equals(namespace(block))) {
                    assertTrue(FITTINGS.contains(block), id + " places " + block
                            + ": only the Resonant Blocks are safe for a colony builder");
                    assertTrue(Files.exists(assets().resolve("blockstates/" + path(block)
                            + ".json")), block + " has no blockstate");
                    assertTrue(Files.exists(assets().resolve("items/" + path(block)
                            + ".json")), block + " has no item");
                } else {
                    assertTrue(CORE.contains(block), id + " places " + block);
                }
            }
            JsonArray materials = json.getAsJsonArray("materials");
            assertTrue(materials != null && materials.size() > 0, id + " lists no materials");
            boolean own = false;
            for (JsonElement material : materials) {
                JsonObject m = material.getAsJsonObject();
                assertTrue(m.has("item") && !m.has("tag"), id + " material " + m);
                String item = m.get("item").getAsString();
                assertTrue(ALLOWED.contains(namespace(item)), id + " material " + m);
                if ("neronotes".equals(namespace(item))) {
                    own = true;
                    assertTrue(Files.exists(assets().resolve("items/" + path(item)
                            + ".json")), item);
                } else {
                    assertTrue(CORE.contains(item), id + " material " + item);
                }
                assertTrue(m.get("count").getAsInt() > 0, id + " material " + m);
            }
            assertTrue(own, id + " lists no NeroNotes material");
            int level = LEVELS.indexOf(id) + 1;
            assertEquals(level, json.get("level").getAsInt(), id + " level");
            if (level < LEVELS.size()) {
                assertEquals("neronotes:" + LEVELS.get(level), json.get("upgrade_to").getAsString(), id);
            } else {
                assertFalse(json.has("upgrade_to"), id + " is the top level");
            }
        }
        Path data = colonyData();
        for (String folder : List.of("tending", "crops", "export_sales", "wonders")) {
            assertFalse(Files.exists(data.resolve(folder)), "the Bandstand ships no " + folder + " file");
        }
        assertFalse(ColonyBlueprintsTest.class.getResource("/data/nerocolonies") != null,
                "NeroNotes ships nothing in NeroColonies' namespace");
    }

    @Test
    @DisplayName("the building morale file names every Bandstand level once, with a rising bonus of 1 to 10")
    void moraleFile() throws IOException {
        Path file = colonyData().resolve("morale/bandstand.json");
        assertTrue(Files.exists(file), "the Bandstand ships no building morale file");
        List<Path> present = new ArrayList<>();
        try (Stream<Path> list = Files.list(file.getParent())) {
            list.forEach(present::add);
        }
        assertEquals(1, present.size(), "the morale folder holds only bandstand.json");
        assertEquals("bandstand.json", present.get(0).getFileName().toString());
        JsonObject json = read(file);
        assertEquals(Set.of("buildings"), json.keySet(), "unknown fields in the building morale file");
        JsonArray buildings = json.getAsJsonArray("buildings");
        assertEquals(LEVELS.size(), buildings.size(), "one entry per level");
        int last = 0;
        for (int i = 0; i < buildings.size(); i++) {
            JsonObject entry = buildings.get(i).getAsJsonObject();
            assertEquals(Set.of("building", "bonus"), entry.keySet(), "entry " + i);
            assertEquals("neronotes:" + LEVELS.get(i), entry.get("building").getAsString(), "entry " + i);
            assertTrue(entry.get("bonus").getAsJsonPrimitive().isNumber(), "entry " + i + " bonus");
            int bonus = entry.get("bonus").getAsInt();
            assertEquals(entry.get("bonus").getAsDouble(), bonus, "entry " + i + " bonus is a whole number");
            assertTrue(bonus >= 1 && bonus <= MAX_MORALE_BONUS, "entry " + i + " bonus must be 1 to "
                    + MAX_MORALE_BONUS);
            assertTrue(bonus > last, LEVELS.get(i) + "'s bonus does not rise");
            last = bonus;
        }
    }

    @Test
    @DisplayName("every level has a full floor, a south entrance, fits NeroColonies' default limits, never shrinks and has a name")
    void shapeAndNames() throws IOException {
        JsonObject lang = read(assets().resolve("lang/en_us.json"));
        Map<String, JsonObject> all = blueprints();
        int width = 0;
        int depth = 0;
        int bill = 0;
        for (String id : LEVELS) {
            JsonObject json = all.get(id);
            assertNotNull(json, id);
            String name = json.get("name").getAsString();
            assertEquals("blueprint.neronotes." + id, name);
            assertTrue(lang.has(name), "en_us has no " + name);
            JsonObject palette = json.getAsJsonObject("palette");
            JsonArray layers = json.getAsJsonArray("layers");
            assertTrue(layers.size() <= 40, id + " is " + layers.size() + " high");
            JsonArray floor = layers.get(0).getAsJsonArray();
            assertTrue(floor.size() <= 32, id + " is " + floor.size() + " deep");
            for (JsonElement row : floor) {
                String cells = row.getAsString();
                assertTrue(cells.length() <= 32, id + " is " + cells.length() + " wide");
                for (char c : cells.toCharArray()) {
                    String key = String.valueOf(c);
                    assertTrue(palette.has(key) && !AIR.contains(blockId(palette.get(key).getAsString())),
                            id + " has a hole in its floor");
                }
            }
            JsonArray front = layers.get(1).getAsJsonArray();
            String southRow = front.get(front.size() - 1).getAsString();
            boolean open = false;
            for (char c : southRow.toCharArray()) {
                String key = String.valueOf(c);
                open |= palette.has(key) && AIR.contains(blockId(palette.get(key).getAsString()));
            }
            assertTrue(open, id + " has no south entrance");
            assertTrue(width(json) >= width && depth(json) >= depth, id + " shrinks");
            width = width(json);
            depth = depth(json);
            int total = 0;
            for (JsonElement material : json.getAsJsonArray("materials")) {
                total += material.getAsJsonObject().get("count").getAsInt();
            }
            assertTrue(total > bill, id + "'s bill does not rise");
            bill = total;
        }
    }

    @Test
    @DisplayName("the full Bandstand has one Resonant Block of each family, and none moves between levels")
    void instrumentsStay() throws IOException {
        Map<String, JsonObject> all = blueprints();
        JsonObject top = all.get(LEVELS.get(LEVELS.size() - 1));
        assertEquals(new TreeSet<>(FITTINGS), placed(top, FITTINGS), "the top level's Resonant Blocks");
        int plotWidth = width(top);
        int plotDepth = depth(top);
        for (int i = 0; i < LEVELS.size(); i++) {
            JsonObject level = all.get(LEVELS.get(i));
            String id = LEVELS.get(i);
            assertEquals(COUNTS[i], count(level, FITTINGS), id + " Resonant Blocks");
            for (int j = i + 1; j < LEVELS.size(); j++) {
                Set<String> lower = fittedCells(level, plotWidth, plotDepth);
                Set<String> upper = fittedCells(all.get(LEVELS.get(j)), plotWidth, plotDepth);
                assertTrue(upper.containsAll(lower), id + "'s Resonant Blocks move in " + LEVELS.get(j));
            }
        }
    }
}
