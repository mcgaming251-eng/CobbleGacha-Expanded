package com.cobbleserverutils.mode;

import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Ingredient;

/** Stores banner settings on the provider item so it can still be traded and used normally. */
public final class CompanionRewards {
    public static final List<String> NAME_STYLES = List.of("Bold", "Italic", "Underline", "Strikethrough", "Obfuscated");
    public record Stat(String key, String label, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                       double min, double max) {}
    public static final List<Stat> STATS = List.of(
            new Stat("Attack", "Attack damage", net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 0, 100),
            new Stat("Speed", "Walking speed", net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0, 1),
            new Stat("Armor", "Natural armor", net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, 0, 30),
            new Stat("Knockback", "Knockback resistance", net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0, 1)
    );
    private static final String KEY = "cobblegacha_companion";
    private static final String ARMOR_VISUAL = "cobblegacha_companion_armor_hidden";
    public static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
    private static final ThreadLocal<Summon> ACTIVE = new ThreadLocal<>();

    public enum Kind {
        TOKEN("Summon token"), EGG("Spawn egg"), RANDOM("Summon book");
        public final String label;
        Kind(String label) { this.label = label; }
    }

    private static final class Summon {
        final ServerPlayer player;
        final ResourceLocation type;
        final CompoundTag settings;
        boolean applied;
        LivingEntity spawned;

        Summon(ServerPlayer player, ResourceLocation type, CompoundTag settings) {
            this.player = player;
            this.type = type;
            this.settings = settings;
        }
    }

    private CompanionRewards() {}

    public static Kind kind(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return switch (id.getNamespace()) {
            case "gachawaifus" -> id.getPath().endsWith("_token") ? Kind.TOKEN : null;
            case "touhou_little_maid" -> id.getPath().equals("maid_spawn_egg") && stack.getItem() instanceof SpawnEggItem ? Kind.EGG : null;
            case "waifucraft" -> stack.getItem() instanceof SpawnEggItem
                    ? Kind.EGG : id.getPath().equals("book_of_love") ? Kind.RANDOM : null;
            default -> null;
        };
    }

    public static ResourceLocation entityId(ItemStack stack) {
        var kind = kind(stack);
        if (kind == Kind.EGG) return BuiltInRegistries.ENTITY_TYPE.getKey(((SpawnEggItem) stack.getItem()).getType(stack));
        if (kind != Kind.TOKEN) return null;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.withPath(id.getPath().substring(0, id.getPath().length() - "_token".length()));
    }

    public static Component name(ItemStack stack) {
        var id = entityId(stack);
        return id == null ? stack.getHoverName() : BuiltInRegistries.ENTITY_TYPE.getOptional(id)
                .map(type -> type.getDescription()).orElseGet(stack::getHoverName);
    }

    public static List<String> filterItemSearch(List<String> ids, String source) {
        if (!"items_only".equalsIgnoreCase(source) || !GachaProfiles.usesCompanions()) return ids;
        var companions = GachaProfiles.companionRewards().stream().map(ResourceLocation::toString).collect(java.util.stream.Collectors.toSet());
        return ids.stream().filter(id -> !companions.contains(id)).toList();
    }

    public static boolean ownershipAvailable(LivingEntity entity) {
        return entity instanceof TamableAnimal && maidTaming(entity.getClass()) != null;
    }

    private static java.lang.reflect.Method maidTaming(Class<?> type) {
        if (!type.getName().equals("com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid")) return null;
        try {
            var method = type.getDeclaredMethod("tameMaid", ItemStack.class, Player.class);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException | RuntimeException absent) {
            return null;
        }
    }

    private static void tameMaid(LivingEntity entity, ServerPlayer summoner) {
        if (!(entity instanceof TamableAnimal pet) || pet.isTame()) return;
        var tame = maidTaming(entity.getClass());
        if (tame == null) return;
        try {
            var ingredient = (Ingredient) entity.getClass().getMethod("getTamedItem").invoke(entity);
            var foods = ingredient.getItems();
            if (foods.length > 0) tame.invoke(entity, foods[0].copyWithCount(1), summoner);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            com.cobbleserverutils.ServerUtils.INSTANCE.getLOGGER().warn("Companion provider could not tame a maid", failure);
        }
        if (!pet.isTame()) summoner.displayClientMessage(Component.literal("The maid was summoned. Its provider did not allow automatic taming."), false);
    }

    public static CompoundTag settings(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag().getCompound(KEY);
    }

    public static ItemStack configure(ItemStack source, CompoundTag settings) {
        var stack = source.copyWithCount(1);
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        data.remove(KEY);
        if (!settings.isEmpty()) data.put(KEY, settings.copy());
        if (data.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return stack;
    }

    public static void apply(LivingEntity entity, CompoundTag settings) {
        var name = settings.getString("Name").strip();
        if (!name.isEmpty()) {
            entity.setCustomName(customName(settings));
            entity.setCustomNameVisible(settings.getBoolean("ShowName"));
        }
        if (settings.getBoolean("Glow")) entity.setGlowingTag(true);
        if (settings.getBoolean("Silent")) entity.setSilent(true);
        if (settings.getBoolean("Persistent") && entity instanceof Mob mob) mob.setPersistenceRequired();
        for (var stat : STATS) {
            var attribute = entity.getAttribute(stat.attribute);
            if (attribute == null || !settings.contains(stat.key, Tag.TAG_ANY_NUMERIC)) continue;
            double value = settings.getDouble(stat.key);
            if (Double.isFinite(value)) attribute.setBaseValue(Math.clamp(value, stat.min, stat.max));
        }
        if (entity.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE) != null
                && settings.contains("Scale", Tag.TAG_ANY_NUMERIC)) {
            double value = settings.getDouble("Scale");
            if (Double.isFinite(value)) entity.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE)
                    .setBaseValue(Math.clamp(value, .5, 2));
        }
        if (entity.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH) != null
                && settings.contains("Health", Tag.TAG_ANY_NUMERIC)) {
            double value = settings.getDouble("Health");
            if (Double.isFinite(value)) {
                entity.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                        .setBaseValue(Math.clamp(value, 1, 1024));
                entity.setHealth(entity.getMaxHealth());
            }
        }
        for (var slot : SLOTS) {
            var gear = equipment(settings, slot, entity.registryAccess());
            if (!gear.isEmpty()) {
                if (slot.isArmor()) {
                    var data = gear.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                    data.putBoolean(ARMOR_VISUAL, hiddenArmor(settings, slot));
                    gear.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
                }
                entity.setItemSlot(slot, gear);
                if (entity instanceof Mob mob) mob.setDropChance(slot, 0);
            }
        }
    }

    public static boolean hiddenArmor(CompoundTag settings, EquipmentSlot slot) {
        return slot.isArmor() && settings.getCompound("HiddenArmor").getBoolean(slot.getName());
    }

    public static void setHiddenArmor(CompoundTag settings, EquipmentSlot slot, boolean hidden) {
        if (!slot.isArmor()) return;
        var slots = settings.getCompound("HiddenArmor");
        if (hidden) slots.putBoolean(slot.getName(), true);
        else slots.remove(slot.getName());
        if (slots.isEmpty()) settings.remove("HiddenArmor");
        else settings.put("HiddenArmor", slots);
    }

    public static boolean hasArmorAppearance(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(ARMOR_VISUAL);
    }

    public static boolean hidesArmorModel(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(ARMOR_VISUAL) && data.copyTag().getBoolean(ARMOR_VISUAL);
    }

    public static Component customName(CompoundTag settings) {
        String name = settings.getString("Name").strip();
        var style = net.minecraft.network.chat.Style.EMPTY.withBold(settings.getBoolean("Bold"))
                .withItalic(settings.getBoolean("Italic")).withUnderlined(settings.getBoolean("Underline"))
                .withStrikethrough(settings.getBoolean("Strikethrough")).withObfuscated(settings.getBoolean("Obfuscated"));
        if (settings.contains("NameColor", Tag.TAG_INT)) style = style.withColor(settings.getInt("NameColor") & 0xffffff);
        return Component.literal(name.substring(0, Math.min(name.length(), 64))).setStyle(style);
    }

    public static ItemStack equipment(CompoundTag settings, EquipmentSlot slot, HolderLookup.Provider registries) {
        return ItemStack.parseOptional(registries, settings.getCompound(slot.getName()));
    }

    public static boolean begin(ServerPlayer player, ItemStack stack) {
        if (ACTIVE.get() != null || !stack.has(DataComponents.CUSTOM_DATA)) return false;
        var type = entityId(stack);
        if (type == null) return false;
        var settings = settings(stack);
        if (settings.isEmpty()) return false;
        ACTIVE.set(new Summon(player, type, settings));
        return true;
    }

    public static void end(boolean started) {
        if (!started) return;
        var summon = ACTIVE.get();
        ACTIVE.remove();
        if (summon.spawned != null && summon.settings.getBoolean("Own")) tameMaid(summon.spawned, summon.player);
    }

    public static void onSpawn(Entity entity) {
        var summon = ACTIVE.get();
        if (summon == null || summon.applied || !(entity instanceof LivingEntity living)
                || !summon.type.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))) return;
        summon.applied = true;
        apply(living, summon.settings);
    }

    public static void onSpawned(Entity entity) {
        var summon = ACTIVE.get();
        if (summon != null && entity instanceof LivingEntity living
                && summon.type.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))) summon.spawned = living;
    }
}
