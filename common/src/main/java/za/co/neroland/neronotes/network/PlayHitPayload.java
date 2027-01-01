package za.co.neroland.neronotes.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A band member hit a gem of their part, {@code offset} milliseconds late (early when negative). */
public record PlayHitPayload(BlockPos stage, int song, int gem, int offset) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<PlayHitPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "play_hit"));
    //?} else {
    /*public static final CustomPacketPayload.Type<PlayHitPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "play_hit"), PlayHitPayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, PlayHitPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeLong(payload.stage().asLong());
                buffer.writeInt(payload.song());
                buffer.writeInt(payload.gem());
                buffer.writeShort(payload.offset());
            },
            buffer -> new PlayHitPayload(BlockPos.of(buffer.readLong()), buffer.readInt(), buffer.readInt(),
                    buffer.readShort()));

    @Override
    public CustomPacketPayload.Type<PlayHitPayload> type() {
        return TYPE;
    }
}
