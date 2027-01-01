package za.co.neroland.neronotes.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A note of a jam, to sound for everybody but its player at {@code ms}, one bar after it was played. */
public record JamEchoPayload(BlockPos stage, int entityId, int instrument, int pitch, double ms) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<JamEchoPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "jam_echo"));
    //?} else {
    /*public static final CustomPacketPayload.Type<JamEchoPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "jam_echo"), JamEchoPayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, JamEchoPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeLong(payload.stage().asLong());
                buffer.writeInt(payload.entityId());
                buffer.writeByte(payload.instrument());
                buffer.writeByte(payload.pitch());
                buffer.writeDouble(payload.ms());
            },
            buffer -> new JamEchoPayload(BlockPos.of(buffer.readLong()), buffer.readInt(),
                    buffer.readUnsignedByte(), buffer.readUnsignedByte(), buffer.readDouble()));

    @Override
    public CustomPacketPayload.Type<JamEchoPayload> type() {
        return TYPE;
    }
}
