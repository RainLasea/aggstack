package tfh.dcstack.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import tfh.dcstack.DCStack;
import tfh.dcstack.config.ModConfig;

public record ConfigSyncPayload(ModConfig config) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ConfigSyncPayload> ID =
            new CustomPacketPayload.Type<>(DCStack.id("config_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSyncPayload> CODEC =
            StreamCodec.composite(
                    ModConfig.PACKET_CODEC, ConfigSyncPayload::config,
                    ConfigSyncPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}