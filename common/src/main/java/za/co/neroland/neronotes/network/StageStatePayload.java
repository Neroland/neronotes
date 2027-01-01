package za.co.neroland.neronotes.network;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** How a stage stands, as one player may see it. Players are named by entity id only; a client shows the name it knows. */
public record StageStatePayload(BlockPos stage, int flags, int mode, int phase, int part, int speed, int key, int tempo,
        int song, double ms, String title, int applause, int listeners, List<Performer> band) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<StageStatePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "stage_state"));
    //?} else {
    /*public static final CustomPacketPayload.Type<StageStatePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "stage_state"), StageStatePayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, StageStatePayload> STREAM_CODEC = StreamCodec.of(
            StageStatePayload::write, StageStatePayload::read);

    /** The stage is gone, or too far away: forget it. */
    public static final int GONE = 1;
    /** The viewer is in the band. */
    public static final int MEMBER = 2;
    /** The stage is the viewer's own. */
    public static final int OWN = 4;
    public static final int MINOR = 8;
    public static final int CONCERT = 16;

    public static final int NO_PART = 255;
    public static final int TITLE = 64;
    private static final int BAND = 16;

    /** One member of the band. */
    public record Performer(int entityId, int part, int instrument) {
    }

    public static StageStatePayload gone(BlockPos stage) {
        return new StageStatePayload(stage, GONE, 0, 0, NO_PART, 100, 0, 120, 0, 0, "", 0, 0, List.of());
    }

    public boolean is(int flag) {
        return (flags & flag) != 0;
    }

    private static void write(ByteBuf buffer, StageStatePayload payload) {
        buffer.writeLong(payload.stage.asLong());
        buffer.writeByte(payload.flags);
        buffer.writeByte(payload.mode);
        buffer.writeByte(payload.phase);
        buffer.writeByte(payload.part);
        buffer.writeByte(payload.speed);
        buffer.writeByte(payload.key);
        buffer.writeByte(payload.tempo);
        buffer.writeInt(payload.song);
        buffer.writeDouble(payload.ms);
        byte[] title = payload.title.getBytes(StandardCharsets.UTF_8);
        buffer.writeShort(title.length);
        buffer.writeBytes(title);
        buffer.writeByte(payload.applause);
        buffer.writeByte(payload.listeners);
        int band = Math.min(BAND, payload.band.size());
        buffer.writeByte(band);
        for (Performer performer : payload.band.subList(0, band)) {
            buffer.writeInt(performer.entityId());
            buffer.writeByte(performer.part());
            buffer.writeByte(performer.instrument());
        }
    }

    private static StageStatePayload read(ByteBuf buffer) {
        BlockPos stage = BlockPos.of(buffer.readLong());
        int flags = buffer.readUnsignedByte();
        int mode = buffer.readUnsignedByte();
        int phase = buffer.readUnsignedByte();
        int part = buffer.readUnsignedByte();
        int speed = buffer.readUnsignedByte();
        int key = buffer.readUnsignedByte();
        int tempo = buffer.readUnsignedByte();
        int song = buffer.readInt();
        double ms = buffer.readDouble();
        int length = buffer.readUnsignedShort();
        if (length > TITLE * 4) {
            throw new DecoderException("Title of " + length + " bytes");
        }
        byte[] title = new byte[length];
        buffer.readBytes(title);
        int applause = buffer.readUnsignedByte();
        int listeners = buffer.readUnsignedByte();
        int count = Math.min(BAND, buffer.readUnsignedByte());
        List<Performer> band = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            band.add(new Performer(buffer.readInt(), buffer.readUnsignedByte(), buffer.readUnsignedByte()));
        }
        return new StageStatePayload(stage, flags, mode, phase, part, speed, key, tempo, song, ms,
                new String(title, StandardCharsets.UTF_8), applause, listeners, List.copyOf(band));
    }

    @Override
    public CustomPacketPayload.Type<StageStatePayload> type() {
        return TYPE;
    }
}
