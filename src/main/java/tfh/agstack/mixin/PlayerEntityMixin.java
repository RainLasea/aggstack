package tfh.agstack.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;
import tfh.agstack.config.ModConfig;

@Mixin(Player.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"))
    private void onDropInventory(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide) return;
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;

        ModConfig config = ModConfig.get();
        if (config.deathDrop != ModConfig.DeathDrop.SPLIT) return;

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            AggregatedStackComponent comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
            if (comp != null && !comp.isEmpty()) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
                for (ItemStack sub : comp.subItems()) {
                    player.drop(sub.copy(), true);
                }
            }
        }
    }
}
