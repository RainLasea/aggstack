package tfh.agstack.component;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import tfh.agstack.Agstack;

public class ModDataComponents {
    public static final DeferredRegister.DataComponents TYPES =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Agstack.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AggregatedStackComponent>> AGGREGATED_STACK =
            TYPES.registerComponentType("aggregated_data", builder -> builder
                    .persistent(AggregatedStackComponent.CODEC)
                    .networkSynchronized(AggregatedStackComponent.PACKET_CODEC));
}
