package tfh.dcstack.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import tfh.dcstack.component.DCStackComponent;
import tfh.dcstack.component.ModDataComponents;

public class CycleSlotPrimaryHandler {
    public static void handle(CycleSlotPrimaryPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        var menu = player.containerMenu;
        if (menu.containerId != payload.syncId() || !menu.stillValid(player)) return;
        if (payload.slotIndex() < 0 || payload.slotIndex() >= menu.slots.size()) return;
        Slot slot = menu.getSlot(payload.slotIndex());
        var comp = slot.getItem().get(ModDataComponents.DC_STACK.get());
        if (comp == null || comp.isEmpty() || !slot.isActive() || slot.isFake() || !slot.mayPickup(player)) return;
        ItemStack replacement = DCStackComponent.createDCStack(comp.cycle(payload.direction()));
        if (!slot.mayPlace(replacement)) return;
        slot.set(replacement);
        menu.broadcastChanges();
    }
}
