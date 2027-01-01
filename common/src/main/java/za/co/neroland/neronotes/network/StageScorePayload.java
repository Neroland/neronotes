package za.co.neroland.neronotes.network;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The music of the song a stage is about to play, once for each player near enough to hear it. */
public record StageScorePayload(BlockPos stage, int song, byte[] score) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<StageScorePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "stage_score"));
    //?} else {
    /*public static final CustomPacketPayload.Type<StageScorePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NotesNetwork.CHANNEL_NAMESPACE, "stage_score"), StageScorePayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, StageScorePayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeLong(payload.stage().asLong());
                buffer.writeInt(payload.song());
                buffer.writeInt(payload.score().length);
                buffer.writeBytes(payload.score());
            },
            StageScorePayload::read);

    private static StageScorePayload read(ByteBuf buffer) {
        BlockPos stage = BlockPos.of(buffer.readLong());
        int song = buffer.readInt();
        int length = buffer.readInt();
        if (length < 0 || length > NotesNetwork.MAX_SCORE_PAYLOAD_BYTES) {
            throw new DecoderException("Score of " + length + " bytes");
        }
        byte[] score = new byte[length];
        buffer.readBytes(score);
        return new StageScorePayload(stage, song, score);
    }

    @Override
    public CustomPacketPayload.Type<StageScorePayload> type() {
        return TYPE;
    }
}
