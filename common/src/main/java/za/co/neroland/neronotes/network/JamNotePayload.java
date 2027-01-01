package za.co.neroland.neronotes.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A band member played a note in a jam, {@code ms} milliseconds from its first beat. */
public record JamNotePayload(BlockPos stage, int pitch, double ms) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<JamNotePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "jam_note"));
    //?} else {
    /*public static final CustomPacketPayload.Type<JamNotePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "jam_note"), JamNotePayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, JamNotePayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeLong(payload.stage().asLong());
                buffer.writeByte(payload.pitch());
                buffer.writeDouble(payload.ms());
            },
            buffer -> new JamNotePayload(BlockPos.of(buffer.readLong()), buffer.readUnsignedByte(),
                    buffer.readDouble()));

    @Override
    public CustomPacketPayload.Type<JamNotePayload> type() {
        return TYPE;
    }
}
