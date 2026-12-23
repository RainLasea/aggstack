package tfh.dcstack.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import tfh.dcstack.DCStack;

public record TrashDeletePayload(int syncId, int slotIndex) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TrashDeletePayload> ID = new CustomPacketPayload.Type<>(DCStack.id("trash_delete"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TrashDeletePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, TrashDeletePayload::syncId,
            ByteBufCodecs.INT, TrashDeletePayload::slotIndex,
            TrashDeletePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}