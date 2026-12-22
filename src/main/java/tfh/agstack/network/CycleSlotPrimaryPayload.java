package tfh.agstack.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import tfh.agstack.Agstack;

public record CycleSlotPrimaryPayload(int syncId, int slotIndex, int direction) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CycleSlotPrimaryPayload> ID = new CustomPacketPayload.Type<>(Agstack.id("cycle_slot_primary"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CycleSlotPrimaryPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, CycleSlotPrimaryPayload::syncId,
            ByteBufCodecs.INT, CycleSlotPrimaryPayload::slotIndex,
            ByteBufCodecs.INT, CycleSlotPrimaryPayload::direction,
            CycleSlotPrimaryPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}