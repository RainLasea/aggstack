package tfh.agstack.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;
import tfh.agstack.config.ModConfig;
import tfh.agstack.network.ExtractSubItemPayload;

import java.util.List;
import java.util.Optional;

public final class ExpandedPanel {
    private static final int CELL = 20;

    private static ExpandedPanel active;
    private static boolean expandDown;
    private static boolean waitForRelease;

    private final AbstractContainerScreen<?> screen;
    private final Slot source;
    private Layout layout;
    private AggregatedStackComponent displayed;
    private boolean drawingTooltip;

    private ExpandedPanel(AbstractContainerScreen<?> screen, Slot source) {
        this.screen = screen;
        this.source = source;
    }

    public static void registerTooltip(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(GridTooltip.class, grid -> grid);
    }

    public static boolean isOpen(Screen screen) {
        return active != null && active.screen == screen && Minecraft.getInstance().screen == screen;
    }

    public static void closing(ScreenEvent.Closing event) {
        if (active != null && active.screen == event.getScreen()) active = null;
        expandDown = false;
        waitForRelease = false;
    }

    private static void open(AbstractContainerScreen<?> screen) {
        Minecraft client = Minecraft.getInstance();
        Slot slot = screen.getSlotUnderMouse();
        if (slot == null || client.player == null || client.getOverlay() != null || client.screen != screen
                || !slot.mayPickup(client.player) || !slot.mayPlace(slot.getItem())) return;
        var panel = new ExpandedPanel(screen, slot);
        if (panel.contents() == null) return;
        // 已在底层按下的鼠标必须由底层收到释放事件。
        for (int button = 0; button <= GLFW.GLFW_MOUSE_BUTTON_LAST; button++) {
            if (GLFW.glfwGetMouseButton(client.getWindow().getWindow(), button) == GLFW.GLFW_PRESS) return;
        }
        active = panel;
        waitForRelease = true;
    }

    private AggregatedStackComponent contents() {
        Minecraft client = Minecraft.getInstance();
        var menu = screen.getMenu();
        if (client.player == null || client.player.containerMenu != menu || !menu.getCarried().isEmpty()
                || source.index < 0 || source.index >= menu.slots.size() || menu.getSlot(source.index) != source
                || !source.isActive() || source.isFake() || !ModConfig.get().enabled) return null;
        var comp = source.getItem().get(ModDataComponents.AGGREGATED_STACK.get());
        return comp == null || comp.shouldConvertToNormal() ? null : comp;
    }

    private static InputConstants.Key expandKey() {
        String name = ModConfig.get().expandKey;
        if (name == null) return InputConstants.UNKNOWN;
        try {
            return InputConstants.getKey(name.replace(".ctrl", ".control"));
        } catch (IllegalArgumentException ignored) {
            return InputConstants.UNKNOWN;
        }
    }

    public static void tick(Minecraft client) {
        if (!(client.screen instanceof AbstractContainerScreen<?> screen) || !ModConfig.get().enabled) {
            active = null;
            expandDown = waitForRelease = false;
            return;
        }
        var key = expandKey();
        expandDown = key.getType() == InputConstants.Type.KEYSYM && key.getValue() >= 0
                && InputConstants.isKeyDown(client.getWindow().getWindow(), key.getValue());
        if (!expandDown) waitForRelease = false;
        if (active != null && (active.screen != screen || active.contents() == null)) active = null;
        if (ModConfig.get().expandBehavior == ModConfig.ExpandBehavior.HOLD) {
            if (!expandDown) active = null;
            else if (!waitForRelease && active == null) open(screen);
        }
    }

    public static void keyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !ModConfig.get().enabled) return;
        int key = event.getKeyCode();
        int scanCode = event.getScanCode();
        var client = Minecraft.getInstance();
        if (key != GLFW.GLFW_KEY_UNKNOWN && InputConstants.getKey(key, scanCode).equals(expandKey())) {
            if (!expandDown) {
                if (isOpen(screen)) {
                    if (ModConfig.get().expandBehavior == ModConfig.ExpandBehavior.TOGGLE) active = null;
                    event.setCanceled(true);
                } else {
                    open(screen);
                    if (isOpen(screen)) event.setCanceled(true);
                }
            }
            expandDown = true;
        } else if (isOpen(screen)) {
            if (key == GLFW.GLFW_KEY_ESCAPE || client.options.keyInventory.matches(key, scanCode)) {
                active = null;
            } else if (client.options.keyDrop.matches(key, scanCode)) {
                var window = client.getWindow();
                double x = client.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
                double y = client.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
                active.sendAt(x, y, 3, Screen.hasControlDown());
            }
            event.setCanceled(true);
        }
    }

    public static void filterTooltip(RenderTooltipEvent.Pre event) {
        if (isOpen(Minecraft.getInstance().screen) && !active.drawingTooltip) event.setCanceled(true);
    }

    public static void render(ScreenEvent.Render.Post event) {
        if (!isOpen(event.getScreen()) || Minecraft.getInstance().getOverlay() != null) return;
        var comp = active.contents();
        if (comp == null) {
            active = null;
            return;
        }
        active.draw(event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), comp);
    }

    private void draw(GuiGraphics graphics, int mouseX, int mouseY, AggregatedStackComponent comp) {
        ItemStack stack = source.getItem();
        Component title = Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().getStyleModifier());
        var grid = new GridTooltip(comp, mouseX, mouseY);
        var font = Minecraft.getInstance().font;
        int anchorX = screen.getGuiLeft() + source.x + 8;
        int anchorY = screen.getGuiTop() + source.y + 12;

        // 提示框可能被其他模组延迟或取消。只接受本帧实际绘制的格子。
        layout = null;
        displayed = null;
        drawingTooltip = true;
        try {
            graphics.renderTooltip(font, List.of(title), Optional.of(grid), stack, anchorX, anchorY);
            if (grid.layout == null) return;
            layout = grid.layout;
            displayed = comp;
            int hovered = layout.indexAt(mouseX, mouseY);
            if (hovered < 0) return;

            // 等主提示框结束后再提交子物品，避免覆盖主提示框的物品上下文。
            graphics.flush();
            graphics.pose().pushPose();
            try {
                graphics.pose().translate(0, 0, 300);
                graphics.renderTooltip(font, comp.getSubItem(hovered), mouseX, mouseY);
            } finally {
                graphics.pose().popPose();
            }
        } finally {
            drawingTooltip = false;
        }
    }

    public static void mousePressed(double x, double y, int button) {
        if (active == null) return;
        if (active.layout == null || !active.layout.contains(x, y)) {
            active = null;
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            active.sendAt(x, y, button, button == GLFW.GLFW_MOUSE_BUTTON_LEFT && Screen.hasShiftDown());
        }
    }

    private void sendAt(double x, double y, int button, boolean modifier) {
        if (layout == null || contents() != displayed) return;
        int index = layout.indexAt(x, y);
        if (index >= 0) {
            PacketDistributor.sendToServer(new ExtractSubItemPayload(screen.getMenu().containerId, source.index, index, button, modifier));
        }
    }

    private static final class GridTooltip implements TooltipComponent, ClientTooltipComponent {
        private final AggregatedStackComponent contents;
        private final int mouseX;
        private final int mouseY;
        private final int columns;
        private final int rows;
        private Layout layout;

        private GridTooltip(AggregatedStackComponent contents, int mouseX, int mouseY) {
            this.contents = contents;
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            int count = contents.getSubItemCount();
            columns = (int) Math.ceil(Math.sqrt(count));
            rows = Math.ceilDiv(count, columns);
        }

        @Override
        public int getWidth(Font font) {
            return columns * CELL;
        }

        @Override
        public int getHeight() {
            return rows * CELL;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            // Tooltip Overhaul 会在布局后平移和缩放内容，点击与高亮都使用绘制时的坐标。
            var pose = graphics.pose().last().pose();
            if (pose.m00() <= 0 || pose.m11() <= 0) return;
            layout = new Layout(pose.m30() + x * pose.m00(), pose.m31() + y * pose.m11(),
                    CELL * pose.m00(), CELL * pose.m11(), columns, rows, contents.getSubItemCount());
            int hovered = layout.indexAt(mouseX, mouseY);
            for (int i = 0; i < contents.getSubItemCount(); i++) {
                int left = x + i % columns * CELL;
                int top = y + i / columns * CELL;
                int tint = i == hovered ? 0x50FFFFFF : 0x16FFFFFF;
                graphics.fill(left, top, left + CELL - 1, top + CELL - 1, tint);
                if (i == contents.primaryIndex()) {
                    graphics.renderOutline(left, top, CELL - 1, CELL - 1, 0xAAFFFFFF);
                }
                ItemStack item = contents.getSubItem(i);
                graphics.renderItem(item, left + 2, top + 2, i);
                graphics.renderItemDecorations(font, item, left + 2, top + 2);
            }
        }
    }

    private record Layout(float x, float y, float cellWidth, float cellHeight, int columns, int rows, int count) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + columns * cellWidth && my >= y && my < y + rows * cellHeight;
        }

        int indexAt(double mx, double my) {
            if (!contains(mx, my)) return -1;
            int column = (int) ((mx - x) / cellWidth);
            int row = (int) ((my - y) / cellHeight);
            int index = row * columns + column;
            return index < count ? index : -1;
        }
    }
}
