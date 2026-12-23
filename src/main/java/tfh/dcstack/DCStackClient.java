package tfh.dcstack;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import tfh.dcstack.config.ConfigScreen;
import tfh.dcstack.screen.ExpandedPanel;

@Mod(value = DCStack.MOD_ID, dist = Dist.CLIENT)
public class DCStackClient {
    private static final KeyMapping CONFIG = new KeyMapping("key.dcstack.open_config", GLFW.GLFW_KEY_G, "category.dcstack");
    private static final KeyMapping ARMOR_SWITCH = new KeyMapping("key.dcstack.armor_switch", GLFW.GLFW_KEY_TAB, "category.dcstack");

    public DCStackClient(IEventBus modBus, ModContainer container) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(CONFIG);
            event.register(ARMOR_SWITCH);
        });
        modBus.addListener(ExpandedPanel::registerTooltip);
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ConfigScreen(parent));
        NeoForge.EVENT_BUS.addListener(DCStackClient::clientTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ExpandedPanel::keyPressed);
        NeoForge.EVENT_BUS.addListener(ExpandedPanel::closing);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ExpandedPanel::render);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ExpandedPanel::filterTooltip);
    }

    public static boolean isArmorSwitchDown() {
        return ARMOR_SWITCH.isDown();
    }

    private static void clientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        while (CONFIG.consumeClick()) {
            if (client.screen == null && client.player != null) {
                client.setScreen(new ConfigScreen(null));
            }
        }
        ExpandedPanel.tick(client);
    }
}
