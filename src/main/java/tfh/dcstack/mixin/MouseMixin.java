package tfh.dcstack.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tfh.dcstack.DCStackClient;
import tfh.dcstack.screen.ExpandedPanel;
import tfh.dcstack.component.ModDataComponents;
import tfh.dcstack.network.CycleArmorPrimaryPayload;
import tfh.dcstack.network.CyclePrimaryPayload;
import tfh.dcstack.network.CycleSlotPrimaryPayload;

@Mixin(MouseHandler.class)
public class MouseMixin {
    @Unique
    private final java.util.BitSet dcstack$captured = new java.util.BitSet();

    // 固定提示框先处理输入。面板接管的按键不能进入原版拖动流程，松开时也不能落到底层。
    @Inject(method = "onPress", at = @At(value = "FIELD", ordinal = 0,
            target = "Lnet/minecraft/client/Minecraft;screen:Lnet/minecraft/client/gui/screens/Screen;"), cancellable = true)
    private void dcstack$onPress(long window, int button, int action, int modifiers, CallbackInfo ci) {
        if (button < 0) return;
        if (action == GLFW.GLFW_RELEASE && dcstack$captured.get(button)) {
            dcstack$captured.clear(button);
            ci.cancel();
            return;
        }
        if (action != GLFW.GLFW_PRESS) return;
        dcstack$captured.clear(button);
        Minecraft client = Minecraft.getInstance();
        if (!ExpandedPanel.isOpen(client.screen) || client.getOverlay() != null) return;
        dcstack$captured.set(button);
        var display = client.getWindow();
        double x = client.mouseHandler.xpos() * display.getGuiScaledWidth() / display.getScreenWidth();
        double y = client.mouseHandler.ypos() * display.getGuiScaledHeight() / display.getScreenHeight();
        ExpandedPanel.mousePressed(x, y, button);
        ci.cancel();
    }

    @Inject(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Options;discreteMouseScroll()Lnet/minecraft/client/OptionInstance;"), cancellable = true)
    private void dcstack$onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.getOverlay() != null || client.getWindow().getWindow() != window) return;
        if (ExpandedPanel.isOpen(client.screen)) {
            ci.cancel();
            return;
        }
        if (vertical == 0) return;
        int direction = vertical > 0 ? 1 : -1;
        if (Screen.hasControlDown()) {
            if (client.screen instanceof AbstractContainerScreen<?> screen) {
                Slot slot = screen.getSlotUnderMouse();
                if (screen.getMenu() != client.player.containerMenu || slot == null || !slot.isActive()
                        || slot.isFake() || !slot.getItem().has(ModDataComponents.DC_STACK.get())) return;
                PacketDistributor.sendToServer(new CycleSlotPrimaryPayload(screen.getMenu().containerId, slot.index, direction));
                ci.cancel();
            } else if (client.screen == null && client.player.getMainHandItem().has(ModDataComponents.DC_STACK.get())) {
                PacketDistributor.sendToServer(new CyclePrimaryPayload(direction));
                ci.cancel();
            }
        } else if (client.screen == null && DCStackClient.isArmorSwitchDown()) {
            int armorSlot = -1;
            for (int i = 0; i < 4; i++) {
                if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_1 + i)) {
                    armorSlot = 3 - i;
                    break;
                }
            }
            PacketDistributor.sendToServer(new CycleArmorPrimaryPayload(armorSlot, direction));
            ci.cancel();
        }
    }
}
