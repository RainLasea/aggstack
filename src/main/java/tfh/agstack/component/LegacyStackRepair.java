package tfh.agstack.component;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.ArrayList;
import java.util.HashSet;

public final class LegacyStackRepair {
    private LegacyStackRepair() {}

    public static void tick(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || player.isSpectator() || player.tickCount % 20 != 1) return;
        repair(serverPlayer, player.inventoryMenu, true);
        if (player.containerMenu != player.inventoryMenu && player.containerMenu.stillValid(player)) {
            repair(serverPlayer, player.containerMenu, false);
        }
    }

    private static void repair(ServerPlayer player, AbstractContainerMenu menu, boolean playerInventory) {
        for (Slot slot : menu.slots) {
            if ((slot.container == player.getInventory()) != playerInventory || slot.isFake() || !slot.isActive()) continue;
            ItemStack stack = slot.getItem();
            var comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
            if (comp == null || comp.totalCount() <= comp.capacity() || !slot.mayPickup(player)) continue;
            if (slot instanceof SlotItemHandler handler && !(handler.getItemHandler() instanceof IItemHandlerModifiable)) continue;
            var parts = comp.splitToLimit();
            if (parts.isEmpty() || !fits(slot, parts.getFirst())) continue;

            // 预留全部空位后才改动原栈。背包满时保留旧数据，下一轮再检查。
            var destinations = new ArrayList<Slot>();
            var used = new HashSet<Integer>();
            destinations.add(slot);
            used.add(slot.getContainerSlot());
            for (Slot candidate : menu.slots) {
                if (destinations.size() == parts.size()) break;
                if (!sameStorage(slot, candidate) || !candidate.isActive() || candidate.isFake() || candidate.hasItem()) continue;
                int index = candidate.getContainerSlot();
                if (candidate.container instanceof Inventory inventory && index >= inventory.items.size()) continue;
                if (fits(candidate, parts.get(destinations.size())) && used.add(index)) destinations.add(candidate);
            }
            if (destinations.size() != parts.size()) continue;
            for (int i = 0; i < parts.size(); i++) destinations.get(i).set(parts.get(i));
        }
    }

    private static boolean sameStorage(Slot first, Slot second) {
        if (first instanceof SlotItemHandler a) {
            return second instanceof SlotItemHandler b && a.getItemHandler() == b.getItemHandler();
        }
        return first.container == second.container;
    }

    private static boolean fits(Slot slot, ItemStack stack) {
        return slot.mayPlace(stack) && stack.getCount() <= slot.getMaxStackSize(stack);
    }
}
