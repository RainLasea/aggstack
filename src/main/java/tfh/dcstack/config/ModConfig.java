package tfh.dcstack.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import tfh.dcstack.DCStack;

import java.io.*;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public class ModConfig {
    public boolean enabled = true;
    public boolean autoPickupStack = true;
    public String expandKey = "key.keyboard.left.alt";
    public ExpandBehavior expandBehavior = ExpandBehavior.HOLD;
    public TransferPriority transferPriority = TransferPriority.PRIMARY_FIRST;
    public DeathDrop deathDrop = DeathDrop.SPLIT;
    public boolean creativeAutoStack = false;
    public String splitKey = "key.keyboard.left.ctrl";
    public String configKey = "key.keyboard.p";
    public boolean allowWeaponDifferentMaterial = false;
    public boolean allowArmorDifferentMaterial = false;

    // 垃圾桶配置
    public boolean trashEnabled = true;
    public int trashRetentionSeconds = 30;

    public Set<String> blacklistedItems = new HashSet<>();

    public enum ExpandBehavior { HOLD, TOGGLE, CLICK_OUTSIDE }
    public enum TransferPriority { PRIMARY_FIRST, FIFO }
    public enum DeathDrop { SPLIT, KEEP_ALL }

    public static final StreamCodec<RegistryFriendlyByteBuf, ModConfig> PACKET_CODEC =
            StreamCodec.of((buf, value) -> {
                buf.writeBoolean(value.enabled);
                buf.writeInt(64); // 保留旧版配置包的字段位置。
                buf.writeBoolean(value.autoPickupStack);
                buf.writeUtf(value.expandKey);
                buf.writeEnum(value.expandBehavior);
                buf.writeEnum(value.transferPriority);
                buf.writeEnum(value.deathDrop);
                buf.writeBoolean(value.creativeAutoStack);
                buf.writeUtf(value.splitKey);
                buf.writeUtf(value.configKey);
                buf.writeInt(value.blacklistedItems.size());
                for (String id : value.blacklistedItems) {
                    buf.writeUtf(id);
                }
                buf.writeBoolean(value.allowWeaponDifferentMaterial);
                buf.writeBoolean(value.allowArmorDifferentMaterial);
                // 垃圾桶
                buf.writeBoolean(value.trashEnabled);
                buf.writeInt(value.trashRetentionSeconds);
            }, buf -> {
                ModConfig config = new ModConfig();
                config.enabled = buf.readBoolean();
                buf.readInt(); // 旧容量设置不再生效。
                config.autoPickupStack = buf.readBoolean();
                config.expandKey = buf.readUtf();
                config.expandBehavior = buf.readEnum(ExpandBehavior.class);
                config.transferPriority = buf.readEnum(TransferPriority.class);
                config.deathDrop = buf.readEnum(DeathDrop.class);
                config.creativeAutoStack = buf.readBoolean();
                config.splitKey = buf.readUtf();
                config.configKey = buf.readUtf();
                int size = buf.readInt();
                Set<String> blacklist = new HashSet<>();
                for (int i = 0; i < size; i++) {
                    blacklist.add(buf.readUtf());
                }
                config.blacklistedItems = blacklist;
                config.allowWeaponDifferentMaterial = buf.readBoolean();
                config.allowArmorDifferentMaterial = buf.readBoolean();
                // 垃圾桶
                config.trashEnabled = buf.readBoolean();
                config.trashRetentionSeconds = buf.readInt();
                return config;
            });

    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("dcstack.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig INSTANCE = new ModConfig();

    public static ModConfig get() { return INSTANCE; }

    public static void load() {
        if (CONFIG_PATH.toFile().exists()) {
            try (Reader reader = new FileReader(CONFIG_PATH.toFile())) {
                ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
                if (loaded != null) INSTANCE = loaded.validate();
                DCStack.LOGGER.info("Config loaded");
            } catch (IOException | com.google.gson.JsonParseException e) {
                DCStack.LOGGER.error("Failed to load config", e);
            }
        } else {
            save();
        }
    }

    public static void save() {
        try (Writer writer = new FileWriter(CONFIG_PATH.toFile())) {
            GSON.toJson(INSTANCE, writer);
        } catch (IOException e) {
            DCStack.LOGGER.error("Failed to save config", e);
        }
    }

    private ModConfig validate() {
        trashRetentionSeconds = Math.clamp(trashRetentionSeconds, 5, 120);
        if (blacklistedItems == null) blacklistedItems = new HashSet<>();
        if (expandBehavior == null) expandBehavior = ExpandBehavior.HOLD;
        return this;
    }

    public static void updateFrom(ModConfig newConfig) {
        INSTANCE = newConfig.validate();
        save();
    }

    public boolean isBlacklisted(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String key = getBlacklistKey(stack);
        return blacklistedItems.contains(key);
    }

    public boolean isBlacklisted(Item item) {
        return blacklistedItems.contains(BuiltInRegistries.ITEM.getKey(item).toString());
    }

    private String getBlacklistKey(ItemStack stack) {
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String sig = getComponentSignature(stack);
        if (sig.isEmpty()) return itemId;
        return itemId + "#" + sig;
    }

    public static String getBlacklistKeyStatic(ItemStack stack) {
        return INSTANCE.getBlacklistKey(stack);
    }

    private String getComponentSignature(ItemStack stack) {
        DataComponentMap components = stack.getComponents();
        if (components.isEmpty()) return "";

        StringBuilder sig = new StringBuilder();
        var potionContents = components.get(DataComponents.POTION_CONTENTS);
        if (potionContents != null) {
            sig.append("potion:").append(potionContents.toString()).append(";");
        }
        var enchantments = components.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null) {
            sig.append("ench:").append(enchantments.toString()).append(";");
        }
        var customName = components.get(DataComponents.CUSTOM_NAME);
        if (customName != null) {
            sig.append("name:").append(customName.getString()).append(";");
        }
        return sig.toString();
    }

    public void addBlacklist(ItemStack stack) {
        blacklistedItems.add(getBlacklistKey(stack));
        save();
    }

    public void removeBlacklist(ItemStack stack) {
        blacklistedItems.remove(getBlacklistKey(stack));
        save();
    }

    public void setBlacklist(Set<String> newBlacklist) {
        this.blacklistedItems = newBlacklist;
        save();
    }
}