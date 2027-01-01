package za.co.neroland.neronotes.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Somebody else hit a gem of their part. Listeners hear it a moment later, exactly as it was played. */
public record StageHitPayload(BlockPos stage, int song, int entityId, int part, int gem, int offset) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<StageHitPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "stage_hit"));
    //?} else {
    /*public static final CustomPacketPayload.Type<StageHitPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "stage_hit"), StageHitPayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, StageHitPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeLong(payload.stage().asLong());
                buffer.writeInt(payload.song());
                buffer.writeInt(payload.entityId());
                buffer.writeByte(payload.part());
                buffer.writeInt(payload.gem());
                buffer.writeShort(payload.offset());
            },
            buffer -> new StageHitPayload(BlockPos.of(buffer.readLong()), buffer.readInt(), buffer.readInt(),
                    buffer.readUnsignedByte(), buffer.readInt(), buffer.readShort()));

    @Override
    public CustomPacketPayload.Type<StageHitPayload> type() {
        return TYPE;
    }
}
