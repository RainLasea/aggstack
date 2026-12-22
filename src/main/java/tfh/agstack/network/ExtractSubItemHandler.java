package tfh.agstack.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;

public class ExtractSubItemHandler {
    public static void handle(ExtractSubItemPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        var menu = player.containerMenu;
        if (menu.containerId != payload.syncId() || !menu.stillValid(player)) return;
        if (payload.slotId() < 0 || payload.slotId() >= menu.slots.size()) return;
        Slot slot = menu.getSlot(payload.slotId());
        var comp = slot.getItem().get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null || !slot.isActive() || slot.isFake() || !slot.mayPickup(player)
                || !slot.mayPlace(slot.getItem()) || !menu.getCarried().isEmpty()) return;
        int index = payload.subItemIndex();
        ItemStack sub = comp.getSubItem(index).copy();
        if (sub.isEmpty()) return;

        if (payload.button() == 1) {
            ItemStack replacement = AggregatedStackComponent.createAggregatedStack(comp.withNewPrimary(index));
            if (!slot.mayPlace(replacement)) return;
            slot.set(replacement);
        } else {
            if (payload.button() != 0 && payload.button() != 3) return;
            var remaining = comp.removeSubItem(index);
            if (payload.button() == 3 && !payload.quickMove() && sub.getCount() > 1) {
                ItemStack single = sub.split(1);
                remaining = comp.replaceSubItem(index, sub);
                sub = single;
            }
            ItemStack replacement = AggregatedStackComponent.createAggregatedStack(remaining);
            if (!replacement.isEmpty() && !slot.mayPlace(replacement)) return;
            slot.set(replacement);
            if (payload.button() == 3) {
                player.drop(sub, false);
            } else if (payload.quickMove()) {
                player.getInventory().placeItemBackInInventory(sub);
            } else {
                menu.setCarried(sub);
            }
        }
        menu.broadcastChanges();
    }
}
