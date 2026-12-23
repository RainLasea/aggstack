package tfh.dcstack;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tfh.dcstack.component.LegacyStackRepair;
import tfh.dcstack.component.ModDataComponents;
import tfh.dcstack.config.ModConfig;
import tfh.dcstack.network.*;
import tfh.dcstack.trash.TrashManager;

@Mod(DCStack.MOD_ID)
public class DCStack {
    public static final String MOD_ID = "dcstack";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public DCStack(IEventBus modBus) {
        ModDataComponents.TYPES.register(modBus);
        ModConfig.load();
        modBus.addListener(DCStack::registerPayloads);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> LegacyStackRepair.tick(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> TrashManager.tickRecords());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) ->
                TrashManager.removePlayer(event.getEntity().getUUID()));
        LOGGER.info("DCStack initialized successfully");
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(CycleSlotPrimaryPayload.ID, CycleSlotPrimaryPayload.CODEC, CycleSlotPrimaryHandler::handle);
        registrar.playToServer(CyclePrimaryPayload.ID, CyclePrimaryPayload.CODEC, CyclePrimaryHandler::handle);
        registrar.playToServer(ConfigSyncPayload.ID, ConfigSyncPayload.CODEC, ConfigSyncHandler::handle);
        registrar.playToServer(ExtractSubItemPayload.ID, ExtractSubItemPayload.CODEC, ExtractSubItemHandler::handle);
        registrar.playToServer(CycleArmorPrimaryPayload.ID, CycleArmorPrimaryPayload.CODEC, CycleArmorPrimaryHandler::handle);
        registrar.playToServer(TrashDeletePayload.ID, TrashDeletePayload.CODEC, TrashDeleteHandler::handle);
        registrar.playToServer(TrashUndoPayload.ID, TrashUndoPayload.CODEC, TrashUndoHandler::handle);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
