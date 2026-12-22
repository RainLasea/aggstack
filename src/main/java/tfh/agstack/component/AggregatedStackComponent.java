package tfh.agstack.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;

import java.util.ArrayList;
import java.util.List;

public record AggregatedStackComponent(List<ItemStack> subItems, int primaryIndex) {

    public static final Codec<AggregatedStackComponent> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.list(ItemStack.CODEC).fieldOf("subItems").forGetter(AggregatedStackComponent::subItems),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("primaryIndex").forGetter(AggregatedStackComponent::primaryIndex)
            ).apply(instance, AggregatedStackComponent::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, AggregatedStackComponent> PACKET_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.collection(ArrayList::new, ItemStack.STREAM_CODEC),
                    AggregatedStackComponent::subItems,
                    ByteBufCodecs.INT,
                    AggregatedStackComponent::primaryIndex,
                    AggregatedStackComponent::new
            );

    public ItemStack getPrimary() {
        if (primaryIndex >= 0 && primaryIndex < subItems.size()) {
            return subItems.get(primaryIndex);
        }
        return ItemStack.EMPTY;
    }

    // 容量和角标按件数计算，面板布局与顶层索引用 getSubItemCount()。
    public int totalCount() {
        int count = 0;
        for (ItemStack sub : subItems) count += sub.getCount();
        return count;
    }

    // 外层为了防止原版合并两个容器而固定为 1，容量只能从真实物品读取。
    public int capacity() {
        if (isEmpty()) return 0;
        int limit = Integer.MAX_VALUE;
        for (ItemStack sub : subItems) limit = Math.min(limit, sub.getMaxStackSize());
        return limit;
    }

    public static AggregatedStackComponent contents(ItemStack stack) {
        var comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        return comp != null ? comp : new AggregatedStackComponent(List.of(stack.copy()), 0);
    }

    public boolean isEmpty() {
        return subItems.isEmpty();
    }

    public AggregatedStackComponent withNewPrimary(int newIndex) {
        if (newIndex < 0 || newIndex >= subItems.size()) {
            return this;
        }
        return new AggregatedStackComponent(subItems, newIndex);
    }

    public AggregatedStackComponent cycle(int direction) {
        return isEmpty() ? this : withNewPrimary(Math.floorMod(primaryIndex + Integer.signum(direction), getSubItemCount()));
    }

    public ItemStack tryConvertToNormal() {
        if (subItems.size() == 1) {
            return subItems.get(0).copy();
        }
        return null;
    }

    public boolean shouldConvertToNormal() {
        return subItems.size() <= 1;
    }

    public AggregatedStackComponent addSubItem(ItemStack item) {
        if (item.isEmpty() || item.has(ModDataComponents.AGGREGATED_STACK.get())) return this;
        int limit = isEmpty() ? item.getMaxStackSize() : Math.min(capacity(), item.getMaxStackSize());
        if (item.getCount() > limit - totalCount()) return this;
        List<ItemStack> result = new ArrayList<>(subItems);
        append(result, item);
        return new AggregatedStackComponent(result, subItems.isEmpty() ? 0 : primaryIndex);
    }

    private static void append(List<ItemStack> result, ItemStack item) {
        int left = item.getCount();
        for (int i = 0; i < result.size() && left > 0; i++) {
            ItemStack current = result.get(i);
            if (!ItemStack.isSameItemSameComponents(current, item)) continue;
            int moved = Math.min(left, current.getMaxStackSize() - current.getCount());
            if (moved <= 0) continue;
            result.set(i, current.copyWithCount(current.getCount() + moved));
            left -= moved;
        }
        if (left > 0) result.add(item.copyWithCount(left));
    }

    // 先保留顶层物品，再依原顺序分配其余物品。拆分期间不修改存档读出的原栈。
    public List<ItemStack> splitToLimit() {
        List<ItemStack> stacks = new ArrayList<>();
        List<ItemStack> batch = new ArrayList<>();
        int count = 0;
        int limit = Integer.MAX_VALUE;
        for (int i = -1; i < subItems.size(); i++) {
            if (i == primaryIndex) continue;
            ItemStack item = i < 0 ? getPrimary() : subItems.get(i);
            int left = item.getCount();
            int itemLimit = Math.max(1, item.getMaxStackSize());
            while (left > 0) {
                if (count >= Math.min(limit, itemLimit)) {
                    stacks.add(createAggregatedStack(new AggregatedStackComponent(List.copyOf(batch), 0)));
                    batch.clear();
                    count = 0;
                    limit = Integer.MAX_VALUE;
                }
                limit = Math.min(limit, itemLimit);
                int moved = Math.min(left, limit - count);
                append(batch, item.copyWithCount(moved));
                count += moved;
                left -= moved;
            }
        }
        if (!batch.isEmpty()) stacks.add(createAggregatedStack(new AggregatedStackComponent(List.copyOf(batch), 0)));
        return stacks;
    }

    public AggregatedStackComponent removeSubItem(int index) {
        if (index < 0 || index >= subItems.size()) {
            return this;
        }
        List<ItemStack> newList = new ArrayList<>(subItems);
        newList.remove(index);
        if (newList.isEmpty()) {
            return null;
        }
        int newPrimary = index < primaryIndex ? primaryIndex - 1 : Math.min(primaryIndex, newList.size() - 1);
        return new AggregatedStackComponent(newList, newPrimary);
    }

    public ItemStack getSubItem(int index) {
        if (index >= 0 && index < subItems.size()) {
            return subItems.get(index);
        }
        return ItemStack.EMPTY;
    }

    public AggregatedStackComponent withUpdatedPrimary(ItemStack newPrimary) {
        List<ItemStack> newList = new ArrayList<>(subItems);
        newList.set(primaryIndex, newPrimary.copy());
        return new AggregatedStackComponent(newList, primaryIndex);
    }

    public AggregatedStackComponent replaceSubItem(int index, ItemStack newItem) {
        if (index < 0 || index >= subItems.size()) return this;
        List<ItemStack> newList = new ArrayList<>(subItems);
        newList.set(index, newItem.copy());
        return new AggregatedStackComponent(newList, primaryIndex);
    }

    public int getSubItemCount() {
        return subItems.size();
    }

    public List<ItemStack> getSubItemsUnmodifiable() {
        return java.util.Collections.unmodifiableList(subItems);
    }

    // 仅用于原地更新同类型的外层物品。跨材质切换须由槽位替换整个物品栈。
    public void applyToItemStack(ItemStack outer) {
        if (isEmpty()) {
            outer.setCount(0);
            return;
        }
        ItemStack primary = getPrimary();
        if (outer.getComponents() instanceof PatchedDataComponentMap components) {
            components.restorePatch(primary.getComponentsPatch());
        } else {
            outer.remove(ModDataComponents.AGGREGATED_STACK.get());
            outer.applyComponents(primary.getComponents());
        }
        if (shouldConvertToNormal()) {
            outer.setCount(primary.getCount());
        } else {
            outer.setCount(1);
            outer.set(DataComponents.MAX_STACK_SIZE, 1);
            outer.set(ModDataComponents.AGGREGATED_STACK.get(), this);
        }
    }

    public static ItemStack createAggregatedStack(AggregatedStackComponent comp) {
        if (comp == null || comp.isEmpty()) return ItemStack.EMPTY;
        if (comp.shouldConvertToNormal()) return comp.getPrimary().copy();
        ItemStack stack = comp.getPrimary().copyWithCount(1);
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.set(ModDataComponents.AGGREGATED_STACK.get(), comp);
        return stack;
    }
}
