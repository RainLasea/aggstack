package tfh.dcstack.api;

import net.minecraft.world.item.ItemStack;

import java.util.List;

public interface DCStackAPI {
    /**
     * 判断物品栈是否包含 DCStack 数据组件
     */
    boolean isDCStack(ItemStack stack);

    /**
     * 获取所有子物品列表
     */
    List<ItemStack> getSubItems(ItemStack stack);

    /**
     * 获取顶层物品
     */
    ItemStack getPrimaryItem(ItemStack stack);

    /**
     * 设置顶层物品（通过索引）
     * @return 是否成功
     */
    boolean setPrimaryItem(ItemStack stack, int index);

    /**
     * 添加子物品
     * @return 是否成功
     */
    boolean addSubItem(ItemStack stack, ItemStack subItem);

    /**
     * 移除子物品
     * @return 被移除的物品
     */
    ItemStack removeSubItem(ItemStack stack, int index);

    /**
     * 获取子物品数量
     */
    int getSubItemCount(ItemStack stack);

    /**
     * 复制初始物品。添加第二个子物品时才创建堆叠数据组件。
     * @return 独立的物品栈副本
     */
    ItemStack createDCStack(ItemStack item);
}

