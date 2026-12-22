package tfh.agstack.network;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;

public class CycleArmorPrimaryHandler {
    public static void handle(CycleArmorPrimaryPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        int direction = payload.direction();

        if (payload.armorSlot() == -1) {
            // 全部切换：切换四个盔甲槽位
            cycleArmorSlot(player, EquipmentSlot.HEAD, direction);
            cycleArmorSlot(player, EquipmentSlot.CHEST, direction);
            cycleArmorSlot(player, EquipmentSlot.LEGS, direction);
            cycleArmorSlot(player, EquipmentSlot.FEET, direction);
        } else {
            EquipmentSlot slot = switch (payload.armorSlot()) {
                case 0 -> EquipmentSlot.FEET;
                case 1 -> EquipmentSlot.LEGS;
                case 2 -> EquipmentSlot.CHEST;
                case 3 -> EquipmentSlot.HEAD;
                default -> null;
            };
            if (slot != null) {
                cycleArmorSlot(player, slot, direction);
            }
        }
        player.containerMenu.broadcastChanges();
    }

    private static void cycleArmorSlot(ServerPlayer player, EquipmentSlot slot, int direction) {
        ItemStack stack = player.getItemBySlot(slot);
        AggregatedStackComponent comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null || comp.isEmpty()) return;

        ItemStack replacement = AggregatedStackComponent.createAggregatedStack(comp.cycle(direction));
        if (replacement.canEquip(slot, player)) player.setItemSlot(slot, replacement);
    }
}
