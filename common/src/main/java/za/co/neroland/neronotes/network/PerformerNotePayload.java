package za.co.neroland.neronotes.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Somebody near you played a note on an instrument. It sounds at that player, {@code delayTicks} from now.
 *
 * @param entityId   the entity id of the player who played; worth nothing once they are out of sight
 * @param instrument the ordinal of the instrument
 */
public record PerformerNotePayload(int entityId, int instrument, int pitch, int velocity, int delayTicks)
        implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<PerformerNotePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "performer_note"));
    //?} else {
    /*public static final CustomPacketPayload.Type<PerformerNotePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "performer_note"), PerformerNotePayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, PerformerNotePayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeInt(payload.entityId());
                buffer.writeByte(payload.instrument());
                buffer.writeByte(payload.pitch());
                buffer.writeByte(payload.velocity());
                buffer.writeShort(payload.delayTicks());
            },
            buffer -> new PerformerNotePayload(buffer.readInt(), buffer.readUnsignedByte(), buffer.readUnsignedByte(),
                    buffer.readUnsignedByte(), buffer.readUnsignedShort()));

    @Override
    public CustomPacketPayload.Type<PerformerNotePayload> type() {
        return TYPE;
    }
}
