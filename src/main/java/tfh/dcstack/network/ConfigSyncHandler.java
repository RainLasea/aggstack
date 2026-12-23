package tfh.dcstack.network;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;
import tfh.dcstack.config.ModConfig;

public class ConfigSyncHandler {
    public static void handle(ConfigSyncPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        // 权限检查：只有 OP 可以修改服务端配置
        if (player.hasPermissions(2)) {
            ModConfig.updateFrom(payload.config());
        }
    }
}