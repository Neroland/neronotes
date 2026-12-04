package za.co.neroland.neronotes.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import za.co.neroland.neronotes.voice.VoiceFamily;

/**
 * The survival recipes for the seven Resonant Blocks and the Resonator: each file exists, parses as a shaped
 * crafting recipe, uses only vanilla ids, tags or NeroNotes' own items, and makes the right item. Every family
 * shares the frame but has its own ingredient, so no two Resonant Block recipes collide in the crafting grid.
 */
class SurvivalRecipesTest {

    private static final Gson GSON = new Gson();

    private static JsonObject readRecipe(String name) {
        //? if >=1.21 {
        String path = "/data/neronotes/recipe/" + name + ".json";
        //?} else {
        /*String path = "/data/neronotes/recipes/" + name + ".json";
        *///?}
        InputStream in = SurvivalRecipesTest.class.getResourceAsStream(path);
        assertNotNull(in, path + " must be on the classpath");
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return GSON.fromJson(reader, JsonObject.class);
        } catch (IOException e) {
            throw new AssertionError("could not read " + path, e);
        }
    }

    private static String resultId(JsonObject recipe) {
        //? if >=1.20.5 {
        String resultKey = "id";
        //?} else {
        /*String resultKey = "item";
        *///?}
        return recipe.getAsJsonObject("result").get(resultKey).getAsString();
    }

    private static int resultCount(JsonObject recipe) {
        JsonObject result = recipe.getAsJsonObject("result");
        return result.has("count") ? result.get("count").getAsInt() : 1;
    }

    /** An ingredient in its short string form; builds before 1.21.2 carry the {"item"}/{"tag"} object form. */
    private static String ingredient(JsonElement element) {
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            return object.has("tag") ? "#" + object.get("tag").getAsString() : object.get("item").getAsString();
        }
        return element.getAsString();
    }

    private static void assertShapedAndClean(JsonObject recipe, String name) {
        assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), name);
        assertEquals(3, recipe.getAsJsonArray("pattern").size(), name + ": a 3x3 pattern");
        for (Map.Entry<String, JsonElement> entry : recipe.getAsJsonObject("key").entrySet()) {
            String id = ingredient(entry.getValue());
            assertTrue(id.startsWith("#") || id.startsWith("minecraft:") || id.startsWith("neronotes:"),
                    name + ": only tags, vanilla ids or NeroNotes items, never another mod's item id: " + id);
        }
    }

    @Test
    void everyResonantBlockHasASurvivalRecipe() {
        Set<String> familyIngredients = new HashSet<>();
        for (VoiceFamily family : VoiceFamily.values()) {
            String name = "resonant_block_" + family.id();
            JsonObject recipe = readRecipe(name);
            assertShapedAndClean(recipe, name);
            assertEquals("neronotes:" + name, resultId(recipe));
            assertEquals(4, resultCount(recipe), name);
            JsonObject key = recipe.getAsJsonObject("key");
            assertEquals("#nerolandcore:materials/plasma_glass", ingredient(key.get("G")), name);
            assertTrue(familyIngredients.add(ingredient(key.get("X"))),
                    name + ": each family needs its own ingredient, or two recipes would collide");
        }
    }

    @Test
    void resonatorHasASurvivalRecipe() {
        JsonObject recipe = readRecipe("resonator");
        assertShapedAndClean(recipe, "resonator");
        assertEquals("neronotes:resonator", resultId(recipe));
        assertEquals(1, resultCount(recipe));
        JsonObject key = recipe.getAsJsonObject("key");
        assertEquals("#c:plates/nero_alloy", ingredient(key.get("P")));
        assertEquals("neronotes:blank_disk", ingredient(key.get("D")));
    }
}
