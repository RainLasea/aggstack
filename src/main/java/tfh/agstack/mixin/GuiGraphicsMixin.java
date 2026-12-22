package tfh.agstack.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tfh.agstack.component.ModDataComponents;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    // 只替换默认数量，保留物品自身的耐久条、冷却、附魔光效和其他模组的装饰。
    @ModifyVariable(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("HEAD"), argsOnly = true)
    private String agstack$count(String label, Font font, ItemStack stack, int x, int y, String original) {
        if (label != null || stack.isEmpty() || !ModDataComponents.AGGREGATED_STACK.isBound()) return label;
        var comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        return comp == null || comp.isEmpty() ? label : Integer.toString(comp.totalCount());
    }
}
