package tfh.dcstack.component;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import tfh.dcstack.DCStack;

public class ModDataComponents {
    public static final DeferredRegister.DataComponents TYPES =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, DCStack.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DCStackComponent>> DC_STACK =
            TYPES.registerComponentType("dc_data", builder -> builder
                    .persistent(DCStackComponent.CODEC)
                    .networkSynchronized(DCStackComponent.PACKET_CODEC));
}
