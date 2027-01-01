package za.co.neroland.neronotes.client.play;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import za.co.neroland.neronotes.client.ClientPlaybackEngine;
import za.co.neroland.neronotes.config.NeroNotesConfig;
import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.band.NotePlay;
import za.co.neroland.neronotes.network.PerformerNotePayload;

/** Notes played on instruments as this client hears and shows them: a sound at the player and a glow at their hands. */
public final class PerformerNotes {

    private PerformerNotes() {
    }

    /** The local player's own note, in their ears rather than in front of them. */
    static void own(Player player, Instrument instrument, int pitch) {
        ClientPlaybackEngine.playVoice(instrument.voiceId(), pitch, NotePlay.VELOCITY, 1.0F,
                player.getX(), player.getEyeY(), player.getZ(), 0);
        if (!Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            glow(player, instrument); // in first person the sparks would only hide the instrument
        }
    }

    /** Somebody else's note. */
    public static void heard(PerformerNotePayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        Instrument instrument = Instrument.byOrdinal(payload.instrument());
        Entity performer = level == null ? null : level.getEntity(payload.entityId());
        if (instrument == null || performer == null || ClientPlaybackEngine.isMuted(performer.getUUID())) {
            return;
        }
        if (ClientPlaybackEngine.playVoice(instrument.voiceId(), payload.pitch(), payload.velocity(), 1.0F,
                performer.getX(), performer.getEyeY(), performer.getZ(), payload.delayTicks())) {
            glow(performer, instrument);
        }
    }

    /** Sparks in the colour of the instrument, at the hands. */
    static void glow(Entity performer, Instrument instrument) {
        if (!(performer.level() instanceof ClientLevel level)) {
            return;
        }
        int count = (int) Math.round(3.0 * NeroNotesConfig.GLOW_INTENSITY.get());
        RandomSource random = level.getRandom();
        float yaw = performer instanceof Player player ? player.yBodyRot : performer.getYRot();
        double x = performer.getX() - Mth.sin(yaw * Mth.DEG_TO_RAD) * 0.55;
        double z = performer.getZ() + Mth.cos(yaw * Mth.DEG_TO_RAD) * 0.55;
        double y = performer.getY() + performer.getBbHeight() * 0.62;
        for (int i = 0; i < count; i++) {
            level.addParticle(dust(instrument.family().accentColour()), x + (random.nextDouble() - 0.5) * 0.5,
                    y + random.nextDouble() * 0.3, z + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.03, 0.0);
        }
    }

    private static DustParticleOptions dust(int colour) {
        //? if >=1.21.2 {
        return new DustParticleOptions(colour & 0xFFFFFF, 0.9F);
        //?} else {
        /*return new DustParticleOptions(new org.joml.Vector3f((colour >> 16 & 255) / 255F, (colour >> 8 & 255) / 255F,
                (colour & 255) / 255F), 0.9F);
        *///?}
    }
}
