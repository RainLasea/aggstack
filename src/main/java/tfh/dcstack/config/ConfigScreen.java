package tfh.dcstack.config;

import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import tfh.dcstack.network.ConfigSyncPayload;

public class ConfigScreen extends Screen {
    private final Screen parent;
    private ModConfig workingConfig;

    private CycleButton<Boolean> enabledToggle;
    private CycleButton<Boolean> autoPickupToggle;
    private CycleButton<Boolean> allowWeaponToggle;
    private CycleButton<Boolean> allowArmorToggle;
    private CycleButton<ModConfig.ExpandBehavior> expandBehaviorButton;
    private Button expandKeyButton;
    private CycleButton<ModConfig.DeathDrop> deathDropButton;
    private CycleButton<Boolean> creativeAutoToggle;
    private Button splitKeyButton;
    private Button configKeyButton;
    private Button blacklistButton;

    // 垃圾桶控件
    private CycleButton<Boolean> trashEnabledToggle;
    private EditBox trashRetentionField;

    private Button doneButton;
    private Button cancelButton;

    private int scrollOffset = 0;
    private int maxScroll = 0;
    private static final int CONTENT_START_Y = 45;
    private static final int BOTTOM_BUTTONS_PADDING = 20;
    private static final int ITEM_SPACING = 28;

    private String pendingField = null;
    private Button pendingButton = null;

    private int animationTicks = 0;
    private static final int ANIMATION_DURATION = 10;

    public ConfigScreen(Screen parent) {
        super(Component.translatable("dcstack.config.title"));
        this.parent = parent;
        this.workingConfig = new ModConfig();

        ModConfig current = ModConfig.get();
        workingConfig.enabled = current.enabled;
        workingConfig.autoPickupStack = current.autoPickupStack;
        workingConfig.expandKey = current.expandKey;
        workingConfig.expandBehavior = current.expandBehavior;
        workingConfig.deathDrop = current.deathDrop;
        workingConfig.transferPriority = current.transferPriority;
        workingConfig.creativeAutoStack = current.creativeAutoStack;
        workingConfig.splitKey = current.splitKey;
        workingConfig.configKey = current.configKey;
        workingConfig.allowWeaponDifferentMaterial = current.allowWeaponDifferentMaterial;
        workingConfig.allowArmorDifferentMaterial = current.allowArmorDifferentMaterial;
        workingConfig.trashEnabled = current.trashEnabled;
        workingConfig.trashRetentionSeconds = current.trashRetentionSeconds;
    }

    @Override
    protected void init() {
        super.init();
        int centerX = width / 2;

        enabledToggle = CycleButton.onOffBuilder(workingConfig.enabled)
                .create(0, 0, 200, 20, Component.translatable("dcstack.config.enabled"));

        autoPickupToggle = CycleButton.onOffBuilder(workingConfig.autoPickupStack)
                .create(0, 0, 200, 20, Component.translatable("dcstack.config.auto_pickup"));

        allowWeaponToggle = CycleButton.onOffBuilder(workingConfig.allowWeaponDifferentMaterial)
                .create(0, 0, 200, 20, Component.translatable("dcstack.config.allow_weapon_diff"));
        allowArmorToggle = CycleButton.onOffBuilder(workingConfig.allowArmorDifferentMaterial)
                .create(0, 0, 200, 20, Component.translatable("dcstack.config.allow_armor_diff"));

        expandBehaviorButton = CycleButton.<ModConfig.ExpandBehavior>builder(behavior ->
                        Component.translatable("dcstack.config.expand_behavior." + behavior.name().toLowerCase()))
                .withValues(ModConfig.ExpandBehavior.values())
                .withInitialValue(workingConfig.expandBehavior)
                .create(0, 0, 200, 20, Component.translatable("dcstack.config.expand_behavior"));

        expandKeyButton = Button.builder(getKeyText(workingConfig.expandKey), btn -> startKeyCapture("expandKey", btn))
                .bounds(0, 0, 120, 20).build();

        deathDropButton = CycleButton.<ModConfig.DeathDrop>builder(drop ->
                        Component.translatable("dcstack.config.death_drop." + drop.name().toLowerCase()))
                .withValues(ModConfig.DeathDrop.values())
                .withInitialValue(workingConfig.deathDrop)
                .create(0, 0, 200, 20, Component.translatable("dcstack.config.death_drop"));

        creativeAutoToggle = CycleButton.onOffBuilder(workingConfig.creativeAutoStack)
                .create(0, 0, 200, 20, Component.translatable("dcstack.config.creative_auto"));

        splitKeyButton = Button.builder(getKeyText(workingConfig.splitKey), btn -> startKeyCapture("splitKey", btn))
                .bounds(0, 0, 120, 20).build();

        configKeyButton = Button.builder(getKeyText(workingConfig.configKey), btn -> startKeyCapture("configKey", btn))
                .bounds(0, 0, 120, 20).build();

        blacklistButton = Button.builder(Component.translatable("dcstack.config.blacklist"), btn -> {
                    if (minecraft != null) {
                        minecraft.setScreen(new BlacklistScreen(this));
                    }
                })
                .bounds(0, 0, 200, 20).build();

        // 垃圾桶控件
        trashEnabledToggle = CycleButton.onOffBuilder(workingConfig.trashEnabled)
                .create(0, 0, 200, 20, Component.translatable("dcstack.config.trash_enabled"));
        trashRetentionField = new EditBox(font, 0, 0, 100, 20, Component.empty());
        trashRetentionField.setMaxLength(3);
        trashRetentionField.setValue(String.valueOf(workingConfig.trashRetentionSeconds));
        trashRetentionField.setFilter(s -> {
            if (s.isEmpty()) return true;
            if (!s.matches("\\d+")) return false;
            int val = Integer.parseInt(s);
            return val <= 120;
        });

        int doneX = width - 110;
        int cancelX = width - 110;
        int btnY = height - BOTTOM_BUTTONS_PADDING - 25;
        doneButton = Button.builder(Component.translatable("gui.done"), button -> saveAndClose())
                .bounds(doneX, btnY, 100, 20).build();
        cancelButton = Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(cancelX, btnY + 25, 100, 20).build();

        updateMaxScroll();
    }

    private void updateMaxScroll() {
        // 控件数：原有10个 + 武器开关 + 盔甲开关 + 垃圾桶开关 + 撤销时间 = 14个
        int totalHeight = 14 * ITEM_SPACING;
        int availableHeight = height - CONTENT_START_Y - 60;
        maxScroll = Math.max(0, totalHeight - availableHeight);
    }

    private void startKeyCapture(String fieldName, Button button) {
        pendingField = fieldName;
        pendingButton = button;
        button.setMessage(Component.literal("..."));
    }

    private Component getKeyText(String keyTranslation) {
        String keyName = keyTranslation.replace("key.keyboard.", "").replace(".", " ");
        return Component.literal(keyName.toUpperCase());
    }

    @Override
    public void tick() {
        if (animationTicks < ANIMATION_DURATION) animationTicks++;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (pendingField != null) {
            String keyName = getKeyNameFromCode(keyCode, scanCode);
            if (keyName != null) {
                switch (pendingField) {
                    case "expandKey" -> workingConfig.expandKey = keyName;
                    case "splitKey" -> workingConfig.splitKey = keyName;
                    case "configKey" -> workingConfig.configKey = keyName;
                }
                if (pendingButton != null) pendingButton.setMessage(getKeyText(keyName));
            }
            pendingField = null;
            pendingButton = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP) {
            scrollOffset = Math.max(0, scrollOffset - 15);
            return true;
        } else if (keyCode == GLFW.GLFW_KEY_DOWN) {
            scrollOffset = Math.min(maxScroll, scrollOffset + 15);
            return true;
        }
        if (trashRetentionField.isFocused() && trashRetentionField.keyPressed(keyCode, scanCode, modifiers)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (trashRetentionField.isFocused()) return trashRetentionField.charTyped(character, modifiers);
        return super.charTyped(character, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (verticalAmount != 0) {
            trashRetentionField.setFocused(false);
            scrollOffset -= (int) (verticalAmount * 15);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private String getKeyNameFromCode(int keyCode, int scanCode) {
        return com.mojang.blaze3d.platform.InputConstants.getKey(keyCode, scanCode).getName();
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        float alpha = Math.min(1.0f, animationTicks / (float) ANIMATION_DURATION);
        int bgColor = (int) (0x88 * alpha) << 24;
        context.fill(0, 0, width, height, bgColor);
        context.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);

        int centerX = width / 2;
        int currentY = CONTENT_START_Y - scrollOffset;

        int clipTop = CONTENT_START_Y - 5;
        int clipBottom = height - 60;
        context.enableScissor(0, clipTop, width, clipBottom);

        enabledToggle.setX(centerX - 100);
        enabledToggle.setY(currentY);
        enabledToggle.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        context.drawString(font, Component.translatable("dcstack.config.max_sub_items"), centerX - 100, currentY + 5, 0xFFFFFF, true);
        currentY += ITEM_SPACING;

        autoPickupToggle.setX(centerX - 100);
        autoPickupToggle.setY(currentY);
        autoPickupToggle.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        allowWeaponToggle.setX(centerX - 100);
        allowWeaponToggle.setY(currentY);
        allowWeaponToggle.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        allowArmorToggle.setX(centerX - 100);
        allowArmorToggle.setY(currentY);
        allowArmorToggle.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        expandBehaviorButton.setX(centerX - 100);
        expandBehaviorButton.setY(currentY);
        expandBehaviorButton.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        context.drawString(font, Component.translatable("dcstack.config.expand_key_label"), centerX - 100, currentY + 5, 0xFFFFFF, true);
        expandKeyButton.setX(centerX + 30);
        expandKeyButton.setY(currentY);
        expandKeyButton.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        deathDropButton.setX(centerX - 100);
        deathDropButton.setY(currentY);
        deathDropButton.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        creativeAutoToggle.setX(centerX - 100);
        creativeAutoToggle.setY(currentY);
        creativeAutoToggle.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        context.drawString(font, Component.translatable("dcstack.config.split_key_label"), centerX - 100, currentY + 5, 0xFFFFFF, true);
        splitKeyButton.setX(centerX + 30);
        splitKeyButton.setY(currentY);
        splitKeyButton.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        context.drawString(font, Component.translatable("dcstack.config.config_key_label"), centerX - 100, currentY + 5, 0xFFFFFF, true);
        configKeyButton.setX(centerX + 30);
        configKeyButton.setY(currentY);
        configKeyButton.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        blacklistButton.setX(centerX - 100);
        blacklistButton.setY(currentY);
        blacklistButton.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        // 垃圾桶控件
        trashEnabledToggle.setX(centerX - 100);
        trashEnabledToggle.setY(currentY);
        trashEnabledToggle.render(context, mouseX, mouseY, delta);
        currentY += ITEM_SPACING;

        trashRetentionField.setX(centerX);
        trashRetentionField.setY(currentY);
        trashRetentionField.render(context, mouseX, mouseY, delta);
        context.drawString(font, Component.translatable("dcstack.config.trash_retention"), centerX - 100, currentY + 5, 0xFFFFFF, true);
        currentY += ITEM_SPACING;

        context.disableScissor();

        if (maxScroll > 0) {
            int barHeight = Math.max(30, (int)((float)(height - 60 - CONTENT_START_Y) / (14 * ITEM_SPACING) * (height - 60 - CONTENT_START_Y)));
            int barY = CONTENT_START_Y + (int)((float)scrollOffset / maxScroll * (height - 60 - CONTENT_START_Y - barHeight));
            context.fill(width - 6, barY, width - 2, barY + barHeight, 0xFFAAAAAA);
        }

        doneButton.render(context, mouseX, mouseY, delta);
        cancelButton.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (doneButton.isMouseOver(mouseX, mouseY)) {
            doneButton.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (cancelButton.isMouseOver(mouseX, mouseY)) {
            cancelButton.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        boolean visible = mouseY >= CONTENT_START_Y - 5 && mouseY < height - 60;
        trashRetentionField.setFocused(visible && trashRetentionField.isMouseOver(mouseX, mouseY));
        if (!visible) return true;
        if (trashRetentionField.isMouseOver(mouseX, mouseY)) {
            trashRetentionField.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (enabledToggle.isMouseOver(mouseX, mouseY)) {
            enabledToggle.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (autoPickupToggle.isMouseOver(mouseX, mouseY)) {
            autoPickupToggle.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (allowWeaponToggle.isMouseOver(mouseX, mouseY)) {
            allowWeaponToggle.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (allowArmorToggle.isMouseOver(mouseX, mouseY)) {
            allowArmorToggle.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (expandBehaviorButton.isMouseOver(mouseX, mouseY)) {
            expandBehaviorButton.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (expandKeyButton.isMouseOver(mouseX, mouseY)) {
            expandKeyButton.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (deathDropButton.isMouseOver(mouseX, mouseY)) {
            deathDropButton.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (creativeAutoToggle.isMouseOver(mouseX, mouseY)) {
            creativeAutoToggle.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (splitKeyButton.isMouseOver(mouseX, mouseY)) {
            splitKeyButton.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (configKeyButton.isMouseOver(mouseX, mouseY)) {
            configKeyButton.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (blacklistButton.isMouseOver(mouseX, mouseY)) {
            blacklistButton.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (trashEnabledToggle.isMouseOver(mouseX, mouseY)) {
            trashEnabledToggle.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void saveAndClose() {
        workingConfig.enabled = enabledToggle.getValue();
        workingConfig.autoPickupStack = autoPickupToggle.getValue();
        workingConfig.allowWeaponDifferentMaterial = allowWeaponToggle.getValue();
        workingConfig.allowArmorDifferentMaterial = allowArmorToggle.getValue();
        workingConfig.expandBehavior = expandBehaviorButton.getValue();
        workingConfig.deathDrop = deathDropButton.getValue();
        workingConfig.creativeAutoStack = creativeAutoToggle.getValue();
        workingConfig.trashEnabled = trashEnabledToggle.getValue();

        try {
            int seconds = Integer.parseInt(trashRetentionField.getValue());
            if (seconds >= 5 && seconds <= 120) {
                workingConfig.trashRetentionSeconds = seconds;
            }
        } catch (NumberFormatException ignored) {}

        workingConfig.blacklistedItems = new java.util.HashSet<>(ModConfig.get().blacklistedItems);
        ModConfig.updateFrom(workingConfig);
        if (minecraft.getConnection() != null) {
            PacketDistributor.sendToServer(new ConfigSyncPayload(workingConfig));
        }
        onClose();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        super.resize(minecraft, width, height);
        int doneX = width - 110;
        int cancelX = width - 110;
        int btnY = height - BOTTOM_BUTTONS_PADDING - 25;
        doneButton.setX(doneX);
        doneButton.setY(btnY);
        cancelButton.setX(cancelX);
        cancelButton.setY(btnY + 25);
        updateMaxScroll();
        scrollOffset = Math.min(scrollOffset, maxScroll);
    }
}