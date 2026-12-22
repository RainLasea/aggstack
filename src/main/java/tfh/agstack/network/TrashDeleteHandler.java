package tfh.agstack.network;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.server.level.ServerPlayer;
import tfh.agstack.config.ModConfig;
import tfh.agstack.trash.TrashManager;
import tfh.agstack.trash.TrashRecord;

public class TrashDeleteHandler {
    public static void handle(TrashDeletePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        ModConfig config = ModConfig.get();
        if (!config.trashEnabled) return;

        AbstractContainerMenu handler = player.containerMenu;
        if (handler.containerId != payload.syncId()) return;

        // 检查光标是否为空
        if (!handler.getCarried().isEmpty()) return;

        // 验证槽位索引
        if (payload.slotIndex() < 0 || payload.slotIndex() >= handler.slots.size()) return;

        Slot slot = handler.getSlot(payload.slotIndex());
        if (slot.isFake() || !slot.isActive() || !slot.mayPickup(player) || !handler.stillValid(player)) return;

        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !slot.mayPlace(stack)) return;

        // 创建记录，覆盖旧记录
        TrashRecord record = new TrashRecord(stack, handler.containerId, payload.slotIndex(), System.currentTimeMillis());
        TrashManager.addRecord(player.getUUID(), record);

        // 清空槽位
        slot.set(ItemStack.EMPTY);
        handler.broadcastChanges();
    }
}