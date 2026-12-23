package tfh.dcstack.network;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import tfh.dcstack.component.DCStackComponent;
import tfh.dcstack.component.ModDataComponents;

public class CyclePrimaryHandler {
    public static void handle(CyclePrimaryPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        ItemStack mainHand = player.getMainHandItem();
        DCStackComponent comp = mainHand.get(ModDataComponents.DC_STACK.get());
        if (comp == null || comp.subItems().isEmpty()) return;

        var next = comp.cycle(payload.direction());
        player.getInventory().setItem(player.getInventory().selected, DCStackComponent.createDCStack(next));
        player.containerMenu.broadcastChanges();
    }
}
