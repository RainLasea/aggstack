package tfh.dcstack.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfh.dcstack.component.DCStackComponent;
import tfh.dcstack.component.ModDataComponents;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    // 旧存档和网络同步都经过这个构造器。还原仅含一组物品的旧版 DCStack 物品栈。
    @Inject(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V", at = @At("RETURN"))
    private void dcstack$restoreSingle(Holder<Item> item, int count, DataComponentPatch patch, CallbackInfo ci) {
        if (patch.isEmpty() || !ModDataComponents.DC_STACK.isBound()) return;
        ItemStack self = (ItemStack) (Object) this;
        var comp = self.get(ModDataComponents.DC_STACK.get());
        if (comp != null && comp.getSubItemCount() == 1 && comp.getSubItem(0).is(self.getItem())) {
            comp.withNewPrimary(0).applyToItemStack(self);
        }
    }

    // 移动和拆分物品也会调用 setCount(0)，只在实际消耗时更新子物品。
    @Inject(method = "consume", at = @At("HEAD"), cancellable = true)
    private void dcstack$consume(int amount, LivingEntity user, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        var comp = self.get(ModDataComponents.DC_STACK.get());
        if (comp == null || comp.isEmpty()) return;
        if (user == null || !user.hasInfiniteMaterials()) {
            ItemStack primary = comp.getPrimary().copy();
            primary.shrink(amount);
            dcstack$updatePrimary(self, comp, primary, user);
        }
        ci.cancel();
    }

    @Inject(method = "consumeAndReturn", at = @At("HEAD"), cancellable = true)
    private void dcstack$consumeAndReturn(int amount, LivingEntity user, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = (ItemStack) (Object) this;
        var comp = self.get(ModDataComponents.DC_STACK.get());
        if (comp == null || comp.isEmpty()) return;
        ItemStack result = comp.getPrimary().copyWithCount(Math.min(amount, comp.getPrimary().getCount()));
        self.consume(result.getCount(), user);
        cir.setReturnValue(result);
    }

    @Inject(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V",
            at = @At("HEAD"), cancellable = true)
    private void dcstack$hurt(int amount, LivingEntity user, EquipmentSlot slot, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        var comp = self.get(ModDataComponents.DC_STACK.get());
        if (comp == null || comp.isEmpty()) return;
        ItemStack primary = comp.getPrimary().copy();
        primary.hurtAndBreak(amount, user, slot);
        dcstack$updatePrimary(self, comp, primary, user);
        ci.cancel();
    }

    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void dcstack$finish(Level level, LivingEntity user, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = (ItemStack) (Object) this;
        var comp = self.get(ModDataComponents.DC_STACK.get());
        if (comp == null || comp.isEmpty()) return;
        ItemStack primary = comp.getPrimary().copy();
        ItemStack result = primary.finishUsingItem(level, user);
        if (!result.isEmpty() && !result.is(comp.getPrimary().getItem())) {
            if (!level.isClientSide) {
                if (user instanceof Player player) player.getInventory().placeItemBackInInventory(result);
                else user.spawnAtLocation(result);
            }
            result = ItemStack.EMPTY;
        }
        dcstack$updatePrimary(self, comp, result, user);
        cir.setReturnValue(self.isEmpty() ? ItemStack.EMPTY : self);
    }

    @Unique
    private static void dcstack$updatePrimary(ItemStack self, DCStackComponent comp, ItemStack primary, LivingEntity user) {
        var remaining = primary.isEmpty() ? comp.removeSubItem(comp.primaryIndex()) : comp.withUpdatedPrimary(primary);
        if (remaining == null) {
            self.setCount(0);
        } else if (remaining.getPrimary().is(self.getItem())) {
            remaining.applyToItemStack(self);
        } else {
            // 不同材质的装备需替换整个物品栈。
            if (user != null) {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (user.getItemBySlot(slot) == self) {
                        user.setItemSlot(slot, DCStackComponent.createDCStack(remaining));
                        self.setCount(0);
                        return;
                    }
                }
            }
            remaining.applyToItemStack(self);
        }
    }
}
