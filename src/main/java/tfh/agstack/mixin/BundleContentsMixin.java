package tfh.agstack.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import org.apache.commons.lang3.math.Fraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfh.agstack.component.ModDataComponents;

import java.util.List;

@Mixin(BundleContents.class)
public abstract class BundleContentsMixin {
    @Shadow
    private static Fraction computeContentWeight(List<ItemStack> items) {
        throw new AssertionError();
    }

    @Inject(method = "getWeight", at = @At("HEAD"), cancellable = true)
    private static void agstack$bundleWeight(ItemStack stack, CallbackInfoReturnable<Fraction> cir) {
        if (stack.isEmpty() || !ModDataComponents.AGGREGATED_STACK.isBound()) return;
        var comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null || comp.isEmpty()) return;

        // 外层固定为一件。让原版按每组实际件数及其特殊规则计算收纳袋占用。
        Fraction weight = computeContentWeight(comp.subItems());
        if (weight.getNumerator() > 0) cir.setReturnValue(weight);
    }
}
