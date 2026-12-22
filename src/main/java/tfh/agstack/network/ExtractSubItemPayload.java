package tfh.agstack.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import tfh.agstack.Agstack;

public record ExtractSubItemPayload(int syncId, int slotId, int subItemIndex, int button, boolean quickMove) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ExtractSubItemPayload> ID = new CustomPacketPayload.Type<>(Agstack.id("extract_subitem"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ExtractSubItemPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ExtractSubItemPayload::syncId,
            ByteBufCodecs.INT, ExtractSubItemPayload::slotId,
            ByteBufCodecs.INT, ExtractSubItemPayload::subItemIndex,
            ByteBufCodecs.INT, ExtractSubItemPayload::button,
            ByteBufCodecs.BOOL, ExtractSubItemPayload::quickMove,
            ExtractSubItemPayload::new
    );
    @Override
    public Type<? extends CustomPacketPayload> type() { return ID; }
}