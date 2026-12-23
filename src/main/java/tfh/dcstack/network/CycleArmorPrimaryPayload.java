package tfh.dcstack.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import tfh.dcstack.DCStack;

public record CycleArmorPrimaryPayload(int armorSlot, int direction) implements CustomPacketPayload {
    // armorSlot: -1 表示全部，0=靴子, 1=护腿, 2=胸甲, 3=头盔
    public static final CustomPacketPayload.Type<CycleArmorPrimaryPayload> ID = new CustomPacketPayload.Type<>(DCStack.id("cycle_armor_primary"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CycleArmorPrimaryPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, CycleArmorPrimaryPayload::armorSlot,
            ByteBufCodecs.INT, CycleArmorPrimaryPayload::direction,
            CycleArmorPrimaryPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}