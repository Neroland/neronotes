package za.co.neroland.neronotes.network;

import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Who stands near an open Stage Desk and may be invited, by entity id, in the order of the desk's buttons. */
public record DeskPlayersPayload(int containerId, List<Row> rows) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<DeskPlayersPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "desk_players"));
    //?} else {
    /*public static final CustomPacketPayload.Type<DeskPlayersPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "desk_players"), DeskPlayersPayload.class);
    *///?}

    /** How many players a desk lists. */
    public static final int MOST = 6;

    public static final StreamCodec<ByteBuf, DeskPlayersPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeInt(payload.containerId());
                buffer.writeByte(payload.rows().size());
                for (Row row : payload.rows()) {
                    buffer.writeInt(row.entityId());
                    buffer.writeByte(row.state());
                }
            },
            buffer -> {
                int containerId = buffer.readInt();
                int count = Math.min(MOST, buffer.readUnsignedByte());
                List<Row> rows = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    rows.add(new Row(buffer.readInt(), buffer.readUnsignedByte()));
                }
                return new DeskPlayersPayload(containerId, List.copyOf(rows));
            });

    /** One player: 0 nothing yet, 1 invited, 2 in the band. */
    public record Row(int entityId, int state) {
    }

    @Override
    public CustomPacketPayload.Type<DeskPlayersPayload> type() {
        return TYPE;
    }
}
