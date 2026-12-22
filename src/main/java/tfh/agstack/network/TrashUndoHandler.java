package tfh.agstack.network;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.server.level.ServerPlayer;
import tfh.agstack.config.ModConfig;
import tfh.agstack.trash.TrashManager;
import tfh.agstack.trash.TrashRecord;

public class TrashUndoHandler {
    public static void handle(TrashUndoPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        ModConfig config = ModConfig.get();
        if (!config.trashEnabled) return;

        TrashRecord record = TrashManager.getRecord(player.getUUID());
        if (record == null) return;

        // 检查是否超时
        if (record.isExpired(System.currentTimeMillis(), config.trashRetentionSeconds)) {
            TrashManager.clearRecord(player.getUUID());
            return;
        }

        AbstractContainerMenu handler = player.containerMenu;
        if (handler.containerId != payload.syncId() || !handler.stillValid(player)) return;
        ItemStack itemToRestore = record.getItem();

        // 尝试恢复原槽位
        boolean restored = false;
        if (handler.containerId == record.getSyncId()) {
            // 检查槽位是否有效
            int idx = record.getSlotIndex();
            if (idx >= 0 && idx < handler.slots.size()) {
                Slot slot = handler.getSlot(idx);
                if (slot.getItem().isEmpty() && slot.mayPlace(itemToRestore) && slot.getMaxStackSize(itemToRestore) >= itemToRestore.getCount()) {
                    slot.set(itemToRestore);
                    restored = true;
                }
            }
        }

        if (!restored) {
            player.getInventory().placeItemBackInInventory(itemToRestore);
        }

        // 清除记录（无论是否成功恢复，记录已使用）
        TrashManager.clearRecord(player.getUUID());
        handler.broadcastChanges();
    }
}