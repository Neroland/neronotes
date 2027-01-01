package za.co.neroland.neronotes.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * A player struck a note key on the instrument in their hand. The server works out the instrument from the hand itself;
 * the packet only says which pitch.
 */
public record PlayNotePayload(int pitch) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<PlayNotePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "play_note"));
    //?} else {
    /*public static final CustomPacketPayload.Type<PlayNotePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "play_note"), PlayNotePayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, PlayNotePayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeByte(payload.pitch()),
            buffer -> new PlayNotePayload(buffer.readUnsignedByte()));

    @Override
    public CustomPacketPayload.Type<PlayNotePayload> type() {
        return TYPE;
    }
}
