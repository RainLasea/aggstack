package tfh.agstack.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import tfh.agstack.Agstack;

public record CyclePrimaryPayload(int direction) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CyclePrimaryPayload> ID = new CustomPacketPayload.Type<>(Agstack.id("cycle_primary"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CyclePrimaryPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, CyclePrimaryPayload::direction,
            CyclePrimaryPayload::new
    );
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}