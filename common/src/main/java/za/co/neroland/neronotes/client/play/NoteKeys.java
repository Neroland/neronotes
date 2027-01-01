package za.co.neroland.neronotes.client.play;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
//? if >=1.21.9 {
import net.minecraft.resources.Identifier;
//?}

import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.instrument.Scale;

/**
 * The keys of a player with an instrument. The eight note keys are the first eight hotbar keys until the player sets
 * others; octave and scale are on the arrow keys.
 */
public final class NoteKeys {

    //? if >=1.21.9 {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, NeroNotesCommon.MOD_ID));
    //?} else {
    /*private static final String CATEGORY = "key.category.neronotes.neronotes";
    *///?}
    private static final KeyMapping[] NOTES = new KeyMapping[Scale.NOTES];
    private static final KeyMapping OCTAVE_UP = key("octave_up", InputConstants.KEY_UP);
    private static final KeyMapping OCTAVE_DOWN = key("octave_down", InputConstants.KEY_DOWN);
    private static final KeyMapping SCALE = key("scale", InputConstants.KEY_RIGHT);

    static {
        for (int pad = 0; pad < NOTES.length; pad++) {
            NOTES[pad] = key("note_" + (pad + 1), InputConstants.UNKNOWN.getValue());
        }
    }

    /** Which note keys are held: a held key repeats, a note does not. */
    private static final boolean[] DOWN = new boolean[Scale.NOTES];

    private NoteKeys() {
    }

    private static KeyMapping key(String name, int key) {
        return new KeyMapping("key." + NeroNotesCommon.MOD_ID + "." + name, key, CATEGORY);
    }

    /** What a loader registers. */
    public static List<KeyMapping> all() {
        List<KeyMapping> keys = new ArrayList<>(List.of(NOTES));
        keys.add(OCTAVE_UP);
        keys.add(OCTAVE_DOWN);
        keys.add(SCALE);
        return keys;
    }

    /** A key went down or up in the game, not in a screen. True when it was a note. */
    public static boolean onKey(InputConstants.Key key, boolean down) {
        int pad = pad(key);
        if (pad < 0) {
            return false;
        }
        if (down && !DOWN[pad]) {
            DOWN[pad] = true;
            Playing.strike(pad);
        } else if (!down) {
            DOWN[pad] = false;
        }
        return true;
    }

    /** Whether this key is a note key now, so nothing else may answer to it. */
    public static boolean takes(InputConstants.Key key) {
        return pad(key) >= 0;
    }

    private static int pad(InputConstants.Key key) {
        if (!Playing.active()) {
            return -1;
        }
        String name = key.getName();
        for (int pad = 0; pad < NOTES.length; pad++) {
            if (mapping(pad).saveString().equals(name)) {
                return pad;
            }
        }
        return -1;
    }

    private static KeyMapping mapping(int pad) {
        return NOTES[pad].isUnbound() ? Minecraft.getInstance().options.keyHotbarSlots[pad] : NOTES[pad];
    }

    /** What is written on a key. */
    static Component label(int pad) {
        return mapping(pad).getTranslatedKeyMessage();
    }

    /** An arrow key as an arrow, any other key in brackets. */
    private static Component shown(KeyMapping mapping) {
        return switch (mapping.saveString()) {
            case "key.keyboard.up" -> Component.literal("\u2191");
            case "key.keyboard.down" -> Component.literal("\u2193");
            case "key.keyboard.left" -> Component.literal("\u2190");
            case "key.keyboard.right" -> Component.literal("\u2192");
            default -> Component.literal("[").append(mapping.getTranslatedKeyMessage()).append("]");
        };
    }

    static Component octaveLabel(boolean up) {
        return shown(up ? OCTAVE_UP : OCTAVE_DOWN);
    }

    static Component scaleLabel() {
        return shown(SCALE);
    }

    static boolean down(int pad) {
        return DOWN[pad];
    }

    static void release() {
        java.util.Arrays.fill(DOWN, false);
    }

    /** At the end of a client tick while playing. */
    static void tick() {
        while (OCTAVE_UP.consumeClick()) {
            Playing.octave(1);
        }
        while (OCTAVE_DOWN.consumeClick()) {
            Playing.octave(-1);
        }
        while (SCALE.consumeClick()) {
            Playing.nextScale();
        }
    }
}
