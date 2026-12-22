package tfh.agstack.network;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;

public class CyclePrimaryHandler {
    public static void handle(CyclePrimaryPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        ItemStack mainHand = player.getMainHandItem();
        AggregatedStackComponent comp = mainHand.get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null || comp.subItems().isEmpty()) return;

        var next = comp.cycle(payload.direction());
        player.getInventory().setItem(player.getInventory().selected, AggregatedStackComponent.createAggregatedStack(next));
        player.containerMenu.broadcastChanges();
    }
}
