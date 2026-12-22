package tfh.agstack.mixin;

import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfh.agstack.component.ModDataComponents;
import tfh.agstack.config.ModConfig;
import tfh.agstack.screen.ExpandedPanel;
import tfh.agstack.network.TrashDeletePayload;
import tfh.agstack.network.TrashUndoPayload;

@Mixin(AbstractContainerScreen.class)
public abstract class HandledScreenMixin {

    @Unique
    private AbstractContainerScreen<?> agstack$screen() {
        return (AbstractContainerScreen<?>) (Object) this;
    }

    @Inject(method = "isHovering(Lnet/minecraft/world/inventory/Slot;DD)Z", at = @At("HEAD"), cancellable = true)
    private void agstack$blockSlotHover(Slot slot, double x, double y, CallbackInfoReturnable<Boolean> cir) {
        if (ExpandedPanel.isOpen(agstack$screen())) cir.setReturnValue(false);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        ModConfig config = ModConfig.get();
        AbstractContainerScreen<?> screen = agstack$screen();
        if (ExpandedPanel.isOpen(screen)) {
            ExpandedPanel.mousePressed(mouseX, mouseY, button);
            cir.setReturnValue(true);
            return;
        }
        Minecraft client = Minecraft.getInstance();

        if (client.screen != screen || client.player == null || client.player.containerMenu != screen.getMenu()) return;
        boolean deleteDown = GLFW.glfwGetKey(client.getWindow().getWindow(), GLFW.GLFW_KEY_DELETE) == GLFW.GLFW_PRESS;
        if (config.trashEnabled && deleteDown && button == 0) { // 左键
            // 检查光标是否为空
            if (!screen.getMenu().getCarried().isEmpty()) {
                return; // 光标有物品，忽略
            }

            Slot clickedSlot = screen.getSlotUnderMouse();
            if (clickedSlot != null && clickedSlot.isActive() && !clickedSlot.isFake() && clickedSlot.hasItem()) {
                PacketDistributor.sendToServer(new TrashDeletePayload(
                        screen.getMenu().containerId,
                        clickedSlot.index
                ));
                cir.setReturnValue(true);
                return;
            }
        }

        ItemStack cursor = client.player.containerMenu.getCarried();
        if (cursor.isEmpty()) return;

        if (cursor.get(ModDataComponents.AGGREGATED_STACK.get()) != null) {
            Slot slot = screen.getSlotUnderMouse();
            if (slot == null) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onKeyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        ModConfig config = ModConfig.get();
        if (!config.trashEnabled) return;

        AbstractContainerScreen<?> screen = agstack$screen();

        // 检测 Backspace（撤销，不按 Shift）
        boolean shiftDown = Screen.hasShiftDown();
        if (!shiftDown && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            PacketDistributor.sendToServer(new TrashUndoPayload(screen.getMenu().containerId));
            cir.setReturnValue(true);
        }
    }
}
