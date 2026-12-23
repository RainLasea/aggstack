package tfh.dcstack.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import tfh.dcstack.DCStack;

public record TrashUndoPayload(int syncId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TrashUndoPayload> ID = new CustomPacketPayload.Type<>(DCStack.id("trash_undo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TrashUndoPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, TrashUndoPayload::syncId,
            TrashUndoPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}