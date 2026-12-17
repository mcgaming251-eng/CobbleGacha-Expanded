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
    /** Armourer's Workshop skins chosen for the reward, stored as item stacks. */
    public static final String AW_SKINS = "AWSkins";
    public static final int MAX_AW_SKINS = 32;
    /** Main-hand weapon skins in order of preference. */
    public static final List<String> MAIN_HAND_SKINS = List.of("sword", "trident", "axe", "bow", "pickaxe", "shovel", "hoe");
    /** The wardrobe cell for a second weapon or shield in the off hand. In AW's wardrobe it is slot 2 of its weapon type. */
    public static final String OFF_HAND_SKIN = "offhand";

    public static boolean isHeldSkinType(String slot) {
        return MAIN_HAND_SKINS.contains(slot) || slot.equals("shield");
    }

    /**
     * The skin drawn in a hand. Main hand: the first weapon skin. Off hand: the off-hand skin
     * (a weapon or shield type in its second wardrobe slot), else a shield skin.
     */
    public static ItemStack handSkin(List<AwSkin> skins, boolean offHand) {
        if (offHand) {
            for (var skin : skins) {
                if (skin.slot().equals(OFF_HAND_SKIN) || isHeldSkinType(skin.slot()) && skin.index() == 1) return skin.stack();
            }
            for (var skin : skins) if (skin.slot().equals("shield") && skin.index() == 0) return skin.stack();
            return ItemStack.EMPTY;
        }
        for (var type : MAIN_HAND_SKINS) for (var skin : skins) if (skin.slot().equals(type) && skin.index() == 0) return skin.stack();
        return ItemStack.EMPTY;
    }
    /** Client-only preview entities never get a real AW wardrobe, so their skins are kept here. */
    private static final java.util.Map<LivingEntity, List<AwSkin>> PREVIEW_SKINS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * Preview only: whether the real held item in a hand is hidden. A hand with a skin shows the skin; with a main-hand
     * weapon skin and no off-hand skin, only the main weapon shows.
     */
    public static boolean hidesHeldItem(LivingEntity entity, boolean offHand) {
        var skins = PREVIEW_SKINS.get(entity);
        if (skins == null || skins.isEmpty()) return false;
        return !handSkin(skins, offHand).isEmpty() || offHand && !handSkin(skins, false).isEmpty();
    }

    public enum Kind {
        TOKEN("Summon token"), EGG("Spawn egg"), RANDOM("Summon book"), TOTEM("Totem");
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

    /** Evo Waifu Companions, which exists for NeoForge only. */
    public static final String EVO = "evowaifucompanion";
    /** The companion mods whose entities get stars, custom armour looks and banner rewards. */
    public static final java.util.Set<String> PROVIDERS = ModeRules.PROVIDERS;

    private CompanionRewards() {}

    public static Kind kind(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return switch (id.getNamespace()) {
            case "gachawaifus" -> id.getPath().endsWith("_token") ? Kind.TOKEN : null;
            case "touhou_little_maid" -> id.getPath().equals("maid_spawn_egg") && stack.getItem() instanceof SpawnEggItem ? Kind.EGG : null;
            case "waifucraft" -> stack.getItem() instanceof SpawnEggItem
                    ? Kind.EGG : id.getPath().equals("book_of_love") ? Kind.RANDOM : totem(id) != null ? Kind.TOTEM : null;
            // Luna also has an older egg under the name waifu_companion; the list shows each companion once.
            case EVO -> stack.getItem() instanceof SpawnEggItem && !id.getPath().startsWith("waifu_companion") ? Kind.EGG : null;
            default -> null;
        };
    }

    /** The WaifuCraft character a totem holds, or null for other items and the plain Totem of Waifu. */
    private static ResourceLocation totem(ResourceLocation item) {
        if (!item.getPath().startsWith("totem_")) return null;
        var character = item.withPath(item.getPath().substring("totem_".length()));
        return BuiltInRegistries.ENTITY_TYPE.containsKey(character) ? character : null;
    }

    public static ResourceLocation entityId(ItemStack stack) {
        var kind = kind(stack);
        if (kind == Kind.TOTEM) return totem(BuiltInRegistries.ITEM.getKey(stack.getItem()));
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

    /** The item's name in results and history. Every WaifuCraft totem has the same one, so hers tells whose it is. */
    public static String title(ItemStack stack) {
        return kind(stack) == Kind.TOTEM && !stack.has(DataComponents.CUSTOM_NAME) ? "Totem of " + name(stack).getString() : stack.getHoverName().getString();
    }

    public static List<String> filterItemSearch(List<String> ids, String source) {
        // Where companions are not part of the gacha, no item list offers them.
        if (!"items_only".equalsIgnoreCase(source) && GachaProfiles.usesCompanions()) return ids;
        var companions = GachaProfiles.companionRewards().stream().map(ResourceLocation::toString).collect(java.util.stream.Collectors.toSet());
        return ids.stream().filter(id -> !companions.contains(id)).toList();
    }

    public static boolean ownershipAvailable(LivingEntity entity) {
        return entity instanceof TamableAnimal && (evo(entity) || waifucraft(entity) || maidTaming(entity.getClass()) != null);
    }

    /** Whether the companion belongs to whoever summons her. A totem reward does so unless the banner says otherwise. */
    public static boolean owned(ItemStack stack, CompoundTag settings) {
        return settings.contains("Own") ? settings.getBoolean("Own") : kind(stack) == Kind.TOTEM;
    }

    /** What a banner hands out. A totem says that it was won, because one from elsewhere keeps to its own mod's rules. */
    public static ItemStack prize(ItemStack reward) {
        var settings = settings(reward);
        if (kind(reward) != Kind.TOTEM || settings.contains("Own")) return reward;
        settings.putBoolean("Own", true);
        return configure(reward, settings);
    }

    private static boolean waifucraft(LivingEntity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals("waifucraft");
    }

    /**
     * WaifuCraft remembers how fond each character is of each player, and her totem only brings her back tame from level 3.
     * Without it she would be a stranger again the first time she returns from her totem.
     */
    private static void befriend(TamableAnimal pet, ServerPlayer summoner) {
        pet.tame(summoner);
        pet.setPersistenceRequired();
        pet.level().broadcastEntityEvent(pet, (byte) 7);
        String character = BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).getPath();
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath("waifucraft", "totem_" + character))) return;
        try {
            var key = Class.forName("net.mcreator.waifucraft.network.WaifucraftModVariables", true, pet.getClass().getClassLoader()).getField("PLAYER_VARIABLES").get(null);
            var variables = summoner.getClass().getMethod("getData", java.util.function.Supplier.class).invoke(summoner, key);
            var level = fondness(variables.getClass(), character);
            if (level.getDouble(variables) >= 3) return;
            level.setDouble(variables, 3);
            variables.getClass().getMethod("markSyncDirty").invoke(variables);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            com.cobbleserverutils.ServerUtils.INSTANCE.getLOGGER().warn("The WaifuCraft companion {} was tamed without her starting affection", character, failure);
        }
    }

    /** The mod shortens some names: earth_chan is level_earthchan and hex_maniac is level_hex. */
    static java.lang.reflect.Field fondness(Class<?> variables, String character) throws NoSuchFieldException {
        for (String name : List.of(character, character.replace("_", ""), character.split("_")[0])) {
            try {
                return variables.getField("level_" + name);
            } catch (NoSuchFieldException next) {
                // Tried under the next spelling.
            }
        }
        throw new NoSuchFieldException("level_" + character);
    }

    /** Marks a name as given by a player, so WaifuCraft writes it on her totem. */
    private static void keepNickname(LivingEntity entity) {
        try {
            ((CompoundTag) entity.getClass().getMethod("getPersistentData").invoke(entity)).putBoolean("named", true);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            com.cobbleserverutils.ServerUtils.INSTANCE.getLOGGER().warn("Could not keep the name of a WaifuCraft companion", failure);
        }
    }

    private static boolean evo(LivingEntity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals(EVO);
    }

    private static java.lang.reflect.Method evoMethod(LivingEntity entity, String name, Class<?>... arguments) throws ReflectiveOperationException {
        return entity.getClass().getMethod(name, arguments);
    }

    /** Evo Waifu Companions dress from an inventory of their own and would take off anything that is not in it. */
    private static void keepEvoGear(LivingEntity entity) {
        try {
            Class<?> type = entity.getClass();
            while (!type.getSimpleName().equals("WaifuCompanionEntity")) type = type.getSuperclass();
            var field = type.getDeclaredField("inventory");
            field.setAccessible(true);
            var inventory = (net.minecraft.world.Container) field.get(entity);
            EquipmentSlot[] order = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < order.length; i++) if (!entity.getItemBySlot(order[i]).isEmpty()) inventory.setItem(i, entity.getItemBySlot(order[i]).copy());
            // Each of them only holds on to her own weapon, and only when it counts as given by a player.
            if (!entity.getMainHandItem().isEmpty()) evoMethod(entity, "setPlayerSuppliedWeapon", boolean.class).invoke(entity, true);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            com.cobbleserverutils.ServerUtils.INSTANCE.getLOGGER().warn("Could not keep the equipment of an Evo Waifu companion", failure);
        }
    }

    /** Takes everything out of the pack an Evo Waifu companion carries. */
    public static void emptyPack(LivingEntity entity) {
        if (!evo(entity)) return;
        try {
            Class<?> type = entity.getClass();
            while (!type.getSimpleName().equals("WaifuCompanionEntity")) type = type.getSuperclass();
            var field = type.getDeclaredField("inventory");
            field.setAccessible(true);
            ((net.minecraft.world.Container) field.get(entity)).clearContent();
        } catch (ReflectiveOperationException | RuntimeException failure) {
            com.cobbleserverutils.ServerUtils.INSTANCE.getLOGGER().warn("Could not empty the pack of an Evo Waifu companion", failure);
        }
    }

    private static final java.util.Map<String, Boolean> SUMMONED = new java.util.HashMap<>();
    /** Whether this kind has a summon item, unlike the clones and blobs some of them call for help. */
    public static boolean summoned(String key) {
        if (SUMMONED.isEmpty()) for (var item : BuiltInRegistries.ITEM) {
            var id = entityId(new ItemStack(item));
            if (id != null) SUMMONED.put(id.toString(), true);
        }
        return SUMMONED.containsKey(key);
    }
    /** Whether the companion's own mod already brings her back: the capsule, the film, or a totem. */
    public static boolean comesBack(String key) {
        var id = ResourceLocation.parse(key);
        return switch (id.getNamespace()) {
            case "gachawaifus", "touhou_little_maid" -> true;
            case "waifucraft" -> BuiltInRegistries.ITEM.containsKey(id.withPrefix("totem_"));
            default -> false;
        };
    }
    /** Whether that way makes a new companion that remembers nothing of the old one. Only a maid's film keeps it all. */
    public static boolean forgets(String key) { return comesBack(key) && !key.startsWith("touhou_little_maid:"); }

    /** The same as giving her a cookie. */
    private static void tameEvo(TamableAnimal pet, ServerPlayer summoner) {
        pet.tame(summoner);
        pet.setOrderedToSit(false);
        pet.setPersistenceRequired();
        try {
            evoMethod(pet, "setBehaviorMode", int.class).invoke(pet, 0);
            evoMethod(pet, "setAffection", int.class).invoke(pet, 5);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            com.cobbleserverutils.ServerUtils.INSTANCE.getLOGGER().warn("An Evo Waifu companion was tamed without her starting affection", failure);
        }
        pet.level().broadcastEntityEvent(pet, (byte) 7);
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
        if (evo(entity)) {
            tameEvo(pet, summoner);
            return;
        }
        if (waifucraft(entity)) {
            befriend(pet, summoner);
            return;
        }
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

    /** A plain summon item whose companion belongs to whoever uses it, for the providers that otherwise summon a stranger. */
    public static ItemStack ownedCopy(ItemStack plain) {
        var id = entityId(plain);
        if (id == null || id.getNamespace().equals("gachawaifus")) return plain;
        var own = new CompoundTag();
        own.putBoolean("Own", true);
        return configure(plain, own);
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
        applySkins(entity, settings);
    }

    public static boolean armourersLoaded() {
        return com.cobbleserverutils.platform.loader.PlatformLoader.getInstance().isModLoaded("armourers_workshop");
    }

    /** One Armourer's Workshop skin in a wardrobe slot, such as the second "head" slot. */
    public record AwSkin(String slot, int index, ItemStack stack) {}

    public static List<AwSkin> awSkins(CompoundTag settings, HolderLookup.Provider registries) {
        var list = settings.getList(AW_SKINS, Tag.TAG_COMPOUND);
        var skins = new java.util.ArrayList<AwSkin>();
        for (int i = 0; i < list.size() && skins.size() < MAX_AW_SKINS; i++) {
            var entry = list.getCompound(i);
            // Entries from alpha.11 were bare items without a slot; they go to the first free slot of their type.
            var stack = entry.contains("Item", Tag.TAG_COMPOUND) ? ItemStack.parseOptional(registries, entry.getCompound("Item"))
                    : ItemStack.parseOptional(registries, entry);
            if (!stack.isEmpty()) skins.add(new AwSkin(entry.getString("Slot"),
                    entry.contains("Index", Tag.TAG_ANY_NUMERIC) ? entry.getInt("Index") : -1, stack));
        }
        return skins;
    }

    public static ItemStack awSkin(CompoundTag settings, String slot, int index, HolderLookup.Provider registries) {
        for (var skin : awSkins(settings, registries)) if (skin.slot().equals(slot) && skin.index() == index) return skin.stack();
        return ItemStack.EMPTY;
    }

    /** Puts a skin in one wardrobe slot, replacing what was there. An empty stack clears the slot. */
    public static void setAwSkin(CompoundTag settings, String slot, int index, ItemStack stack, HolderLookup.Provider registries) {
        var list = new net.minecraft.nbt.ListTag();
        for (var skin : awSkins(settings, registries)) {
            if (skin.slot().equals(slot) && skin.index() == index) continue;
            list.add(entry(skin.slot(), skin.index(), skin.stack(), registries));
        }
        if (!stack.isEmpty() && list.size() < MAX_AW_SKINS) list.add(entry(slot, index, stack, registries));
        if (list.isEmpty()) settings.remove(AW_SKINS);
        else settings.put(AW_SKINS, list);
    }

    public static void clearAwSkins(CompoundTag settings) {
        settings.remove(AW_SKINS);
    }

    private static CompoundTag entry(String slot, int index, ItemStack stack, HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putString("Slot", slot);
        tag.putInt("Index", index);
        tag.put("Item", stack.copyWithCount(1).save(registries));
        return tag;
    }

    public static List<AwSkin> previewSkins(LivingEntity entity) {
        var skins = PREVIEW_SKINS.get(entity);
        return skins == null ? List.of() : skins;
    }

    private static void applySkins(LivingEntity entity, CompoundTag settings) {
        if (!settings.contains(AW_SKINS) || !armourersLoaded()) return;
        var skins = awSkins(settings, entity.registryAccess());
        if (skins.isEmpty()) return;
        if (entity.level().isClientSide) {
            PREVIEW_SKINS.put(entity, List.copyOf(skins));
            return;
        }
        try {
            com.cobbleserverutils.compat.ArmourersSkins.dress(entity, skins);
        } catch (LinkageError | RuntimeException error) {
            org.slf4j.LoggerFactory.getLogger("CobbleGacha").warn("[CobbleGacha] Could not dress companion in Armourer's Workshop skins: {}", error.toString());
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
        if (evo(living)) keepEvoGear(living);
        if (waifucraft(living) && living.hasCustomName()) keepNickname(living);
    }

    public static void onSpawned(Entity entity) {
        var summon = ACTIVE.get();
        if (summon != null && entity instanceof LivingEntity living
                && summon.type.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))) summon.spawned = living;
    }
}
