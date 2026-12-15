package com.cobbleserverutils.machine;

import com.cobbleserverutils.Util;
import com.cobbleserverutils.economy.Economy67;
import com.cobbleserverutils.mode.CompanionRewards;
import com.cobbleserverutils.mode.GachaProfiles;
import com.google.gson.Gson;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Companion stars. They belong to a player and a character, since most companion mods forget everything else about a
 * companion that is put away. Nothing here searches the world: each companion looks itself up once every two seconds,
 * hits read a number kept on the entity, and the disk is only written when something was won or lit.
 */
public final class Constellations {
    public static final String FOLDER = "cobblegacha-stars";
    private static final int EVERY = 40, GUARD_WAIT = 20 * 60 * 5;
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "stars");
    private static final Set<String> MODS = Set.of("gachawaifus", "touhou_little_maid", "waifucraft");
    private static final Gson JSON = new Gson();
    private static final Map<EntityType<?>, String> KEYS = new Reference2ObjectOpenHashMap<>();
    private static final Map<UUID, Profile> PROFILES = new HashMap<>();
    private static final Map<String, Long> GUARDED = new HashMap<>();
    private static final int[][] TOTALS = new int[StarRules.STARS + 1][StarRules.MOST.length];
    private static StarRules rules = new StarRules();
    /** Raised whenever rules or stars change, which makes every companion refresh at its next look. */
    private static int revision = 1;
    /** The companion whose turn it is. Half of the Gacha Waifus abilities do not say who dealt their damage. */
    private static TamableAnimal acting;

    /** One player's companions. "owned" also holds custom looks, as the companion followed by # and a number. */
    private static final class Profile {
        Map<String, Integer> stars = new TreeMap<>();
        Set<String> owned = new TreeSet<>();
        transient boolean broken;
    }

    /** What the Constellations page shows. */
    public static final class Page {
        public String focus = "";
        public int universal;
        public StarRules rules;
        public List<Entry> companions = new ArrayList<>();
    }
    public static final class Entry {
        public String id = "";
        public int stars, fragments;
    }

    private Constellations() {}

    /** Called when the server starts and when its settings are saved. */
    static void configure(StarRules next) {
        rules = next;
        for (int i = 0; i < TOTALS.length; i++) TOTALS[i] = next.total(i);
        revision++;
    }

    static void forget() {
        PROFILES.clear();
        GUARDED.clear();
        acting = null;
    }

    // ------------------------------------------------------------------ in the world

    /** The companion's name in the records, or null for anything else. */
    public static String key(Entity entity) {
        if (!(entity instanceof TamableAnimal)) return null;
        String key = KEYS.get(entity.getType());
        if (key == null) {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            KEYS.put(entity.getType(), key = MODS.contains(id.getNamespace()) ? id.toString() : "");
        }
        return key.isEmpty() ? null : key;
    }

    /** Before an entity's tick. */
    public static void begin(Entity entity) {
        acting = null;
        if (!(entity instanceof TamableAnimal companion)) return;
        String key = key(companion);
        if (key == null) return;
        if (companion.tickCount == 0 || (companion.tickCount + companion.getId()) % EVERY == 0) look(companion, key);
        acting = companion;
    }

    public static void end() { acting = null; }

    private static void look(TamableAnimal companion, String key) {
        var bearer = (StarBearer) companion;
        UUID owner = companion.getOwnerUUID();
        int stars = 0;
        if (owner != null && rules.enabled) {
            var profile = profile(companion.getServer(), owner);
            if (!profile.broken && profile.owned.add(key)) {
                // Companions from before this update, or from elsewhere, count as owned once they are out.
                keep(companion.getServer(), owner, profile);
            }
            stars = Math.clamp(profile.stars.getOrDefault(key, 0), 0, StarRules.STARS);
        }
        var health = companion.getAttribute(Attributes.MAX_HEALTH);
        double base = health == null ? 0 : health.getBaseValue();
        if (bearer.cobblegacha$starRevision() != revision || bearer.cobblegacha$stars() != stars || bearer.cobblegacha$starBase() != base) {
            buff(companion, stars, base);
            bearer.cobblegacha$stars(stars, revision, base);
        }
        if (stars < StarRules.HEAL_STAR || !rules.perks || !companion.isAlive()) return;
        if (companion.getHealth() < companion.getMaxHealth() && companion.getTarget() == null && companion.getLastDamageSource() == null)
            companion.heal(Math.max(.5f, companion.getMaxHealth() * .02f));
        if (stars >= StarRules.GUARD_STAR && companion.level() instanceof ServerLevel level)
            level.sendParticles(ParticleTypes.END_ROD, companion.getX(), companion.getY(.6), companion.getZ(), 3,
                    companion.getBbWidth() * .5, companion.getBbHeight() * .3, companion.getBbWidth() * .5, .01);
    }

    private static void buff(TamableAnimal companion, int stars, double base) {
        int[] total = TOTALS[stars];
        float before = companion.getMaxHealth();
        // Health is saved with her, or she would lose the extra hearts each time the world loads.
        put(companion, Attributes.MAX_HEALTH, StarRules.health(base, total[0]), AttributeModifier.Operation.ADD_VALUE, true);
        put(companion, Attributes.ARMOR, total[2], AttributeModifier.Operation.ADD_VALUE, false);
        put(companion, Attributes.KNOCKBACK_RESISTANCE, total[3] / 100.0, AttributeModifier.Operation.ADD_VALUE, false);
        put(companion, Attributes.MOVEMENT_SPEED, total[4] / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, false);
        float after = companion.getMaxHealth();
        if (after > before && companion.isAlive()) companion.setHealth(companion.getHealth() + after - before);
        else if (companion.getHealth() > after) companion.setHealth(after);
    }

    private static void put(LivingEntity entity, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation, boolean saved) {
        var instance = entity.getAttribute(attribute);
        if (instance == null) return;
        var now = instance.getModifier(ID);
        if (now == null ? amount == 0 : now.amount() == amount && now.operation() == operation) return;
        instance.removeModifier(ID);
        if (amount == 0) return;
        var modifier = new AttributeModifier(ID, amount, operation);
        if (saved) instance.addPermanentModifier(modifier);
        else instance.addTransientModifier(modifier);
    }

    /** The damage of a hit, raised when a companion with stars dealt it. */
    public static float damage(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0 || target.level().isClientSide) return amount;
        Entity attacker = source.getEntity();
        TamableAnimal companion = null;
        if (attacker instanceof TamableAnimal tamed) companion = tamed;
        else if (acting != null && (attacker == null || attacker.getUUID().equals(acting.getOwnerUUID()))) companion = acting;
        if (companion == null || companion == target || key(companion) == null) return amount;
        float raised = raised(target, source, amount, companion);
        ((StarBearer) companion).cobblegacha$hit(raised, raised - amount, companion.tickCount);
        return raised;
    }

    static int damagePercent(int stars) { return TOTALS[stars][1]; }

    private static float raised(LivingEntity target, DamageSource source, float amount, TamableAnimal companion) {
        int percent = TOTALS[((StarBearer) companion).cobblegacha$stars()][1];
        if (percent == 0) return amount;
        UUID owner = companion.getOwnerUUID();
        if (target instanceof Player && (!rules.players || target.getUUID().equals(owner))) return amount;
        if (target instanceof TamableAnimal pet && pet.getOwnerUUID() != null && (!rules.players || pet.getOwnerUUID().equals(owner))) return amount;
        return (float) (amount + StarRules.damage(amount, percent, source.getDirectEntity() == companion));
    }

    /** Whether the last star saves her from this hit. The wait belongs to the owner, so putting her away does not reset it. */
    public static boolean guards(LivingEntity entity, DamageSource source) {
        if (((StarBearer) entity).cobblegacha$stars() < StarRules.GUARD_STAR || !rules.perks || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !(entity instanceof TamableAnimal companion) || !(entity.level() instanceof ServerLevel level)) return false;
        String id = companion.getOwnerUUID() + " " + key(entity);
        long now = level.getServer().getTickCount();
        Long last = GUARDED.get(id);
        if (last != null && now - last < GUARD_WAIT) return false;
        GUARDED.put(id, now);
        entity.setHealth(entity.getMaxHealth() * .3f);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, entity.getX(), entity.getY(.5), entity.getZ(), 40, .4, .6, .4, .3);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, .6f, 1.2f);
        return true;
    }

    // ------------------------------------------------------------------ records

    private static Path file(MinecraftServer server, UUID player) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(FOLDER).resolve(player + ".json");
    }

    private static Profile profile(MinecraftServer server, UUID player) {
        var known = PROFILES.get(player);
        if (known != null) return known;
        var loaded = new Profile();
        Path file = file(server, player);
        try {
            if (Files.exists(file)) {
                loaded = JSON.fromJson(Files.readString(file), Profile.class);
                if (loaded == null || loaded.stars == null || loaded.owned == null) throw new IOException("The file is incomplete");
            }
        } catch (IOException | RuntimeException error) {
            loaded = new Profile();
            loaded.broken = true;
            ServerSettings.log("Cannot read " + file + "; this player's stars are off until it is repaired and the server restarted", error);
        }
        PROFILES.put(player, loaded);
        return loaded;
    }

    private static boolean keep(MinecraftServer server, UUID player, Profile profile) {
        if (profile.broken) return false;
        Path file = file(server, player);
        try {
            Files.createDirectories(file.getParent());
            Path pending = file.resolveSibling(player + ".tmp");
            Files.writeString(pending, JSON.toJson(profile));
            Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException error) {
            ServerSettings.log("Cannot save " + file, error);
            return false;
        }
    }

    // ------------------------------------------------------------------ rewards

    /** Gives companions from a banner. Further copies of one the player already has become star fragments. */
    public static void give(ServerPlayer player, ItemStack reward, int count) {
        var id = CompanionRewards.entityId(reward);
        var profile = id == null || !rules.enabled ? null : profile(player.server, player.getUUID());
        if (profile == null || profile.broken) {
            for (int i = 0; i < count; i++) Util.INSTANCE.giveStack(player, reward.copyWithCount(1));
            return;
        }
        String key = id.toString();
        var look = CompanionRewards.settings(reward);
        // A companion dressed for a banner is worth having even when the plain one is already here.
        String copy = look.isEmpty() ? key : key + "#" + Integer.toHexString(look.toString().hashCode());
        int extra = 0;
        for (int i = 0; i < count; i++) {
            boolean fresh = profile.owned.add(copy);
            if (fresh) {
                profile.owned.add(key);
                keep(player.server, player.getUUID(), profile);
            }
            if (fresh || !rules.duplicates) Util.INSTANCE.giveStack(player, reward.copyWithCount(1));
            else extra++;
        }
        if (extra == 0) return;
        String name = StarItem.nameOf(key).getString();
        if (profile.stars.getOrDefault(key, 0) >= StarRules.STARS && rules.refund > 0) {
            int light = extra * rules.refund;
            give(player, new ItemStack(Economy67.WISHLIGHT), light, 64);
            player.sendSystemMessage(Component.literal("Every star of " + name + " is lit. The extra copy became " + light + " Wishlight."));
        } else {
            give(player, StarItem.of(key), extra, 64);
            player.sendSystemMessage(Component.literal("You already have " + name + ". The extra copy became a Star Fragment."));
        }
    }
    private static void give(ServerPlayer player, ItemStack stack, int count, int most) {
        for (; count > 0; count -= most) Util.INSTANCE.giveStack(player, stack.copyWithCount(Math.min(count, most)));
    }

    /** An empty name asks for a Universal Star. */
    private static boolean matches(ItemStack stack, String companion) {
        if (stack.isEmpty()) return false;
        return companion.isEmpty() ? stack.getItem() == StarItem.universal : StarItem.companion(stack).equals(companion);
    }
    private static int held(ServerPlayer player, String companion) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (matches(stack, companion)) count += stack.getCount();
        }
        return count;
    }
    private static ItemStack find(ServerPlayer player, String companion) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (matches(stack, companion)) return stack;
        }
        throw new IllegalArgumentException(companion.isEmpty() ? "You need a Universal Star for that." : "You need a Star Fragment of " + StarItem.nameOf(companion).getString() + ".");
    }

    /** Lights the next star and takes the item that paid for it. */
    private static String light(ServerPlayer player, String key, ItemStack payment) {
        if (!rules.enabled) throw new IllegalArgumentException("Constellations are turned off on this server.");
        var profile = profile(player.server, player.getUUID());
        String name = StarItem.nameOf(key).getString();
        if (profile.broken) throw new IllegalArgumentException("Your stars could not be read. Tell an administrator.");
        if (!profile.owned.contains(key)) throw new IllegalArgumentException("You do not have " + name + " yet.");
        int stars = profile.stars.getOrDefault(key, 0);
        if (stars >= StarRules.STARS) throw new IllegalArgumentException("Every star of " + name + " is already lit.");
        profile.stars.put(key, stars + 1);
        if (!keep(player.server, player.getUUID(), profile)) {
            if (stars == 0) profile.stars.remove(key); else profile.stars.put(key, stars);
            throw new IllegalArgumentException("The star could not be saved, so nothing was used. Tell an administrator.");
        }
        payment.shrink(1);
        revision++;
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .8f + stars * .12f);
        ActivityLog.add(player.server, "REWARD", ActivityLog.name(player), "Light a star", name + " reached C" + (stars + 1), -1);
        return name + " reached C" + (stars + 1) + ".";
    }

    /** A star item used on a companion in the world. */
    public static void use(ServerPlayer player, Entity entity, ItemStack stack) {
        String key = key(entity), message;
        if (key == null) return;
        try {
            if (!(entity instanceof TamableAnimal companion) || !player.getUUID().equals(companion.getOwnerUUID())) throw new IllegalArgumentException("This is not your companion.");
            if (stack.getItem() == StarItem.fragment && !StarItem.companion(stack).equals(key)) throw new IllegalArgumentException("This fragment belongs to another companion.");
            var profile = profile(player.server, player.getUUID());
            if (!profile.broken) profile.owned.add(key);
            message = light(player, key, stack);
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY(.5), entity.getZ(), 30, .4, .7, .4, .08);
        } catch (IllegalArgumentException refused) {
            message = refused.getMessage();
        }
        player.displayClientMessage(Component.literal(message), true);
    }

    // ------------------------------------------------------------------ the page

    public static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (!request.action.startsWith("STARS_")) return false;
        String message = "", key = request.value == null ? "" : request.value;
        try {
            switch (request.action) {
                case "STARS_OPEN" -> {}
                case "STARS_FRAGMENT" -> message = light(player, key, find(player, key));
                case "STARS_UNIVERSAL" -> message = light(player, key, find(player, ""));
                case "STARS_TOKEN" -> message = token(player, key);
                default -> throw new IllegalArgumentException("Unknown constellation action");
            }
        } catch (IllegalArgumentException refused) {
            message = refused.getMessage();
        }
        open(player, key, message);
        return true;
    }

    /** Gives the summon item again, for a companion that was traded away or lost for good. A fragment pays first, else a Universal Star. */
    private static String token(ServerPlayer player, String key) {
        if (key.isEmpty()) throw new IllegalArgumentException("Choose a companion first.");
        var profile = profile(player.server, player.getUUID());
        boolean fragment = held(player, key) > 0;
        // A Universal Star only replaces someone the player has had; it must not buy anyone at all.
        if (!fragment && (profile.broken || !profile.owned.contains(key))) throw new IllegalArgumentException("You do not have " + StarItem.nameOf(key).getString() + " yet.");
        for (var id : GachaProfiles.companionRewards()) {
            var token = new ItemStack(BuiltInRegistries.ITEM.get(id));
            var companion = CompanionRewards.entityId(token);
            if (companion == null || !companion.toString().equals(key)) continue;
            find(player, fragment ? key : "").shrink(1);
            String name = token.getHoverName().getString();
            Util.INSTANCE.giveStack(player, token);
            return (fragment ? "The fragment" : "The Universal Star") + " became 1x " + name + ".";
        }
        throw new IllegalArgumentException("This companion has no summon item.");
    }

    public static void open(ServerPlayer player, String focus, String message) {
        var profile = profile(player.server, player.getUUID());
        var page = new Page();
        page.focus = focus;
        page.rules = rules;
        page.universal = held(player, "");
        var fragments = new TreeMap<String, Integer>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            String companion = StarItem.companion(stack);
            if (!companion.isEmpty()) fragments.merge(companion, stack.getCount(), Integer::sum);
        }
        var ids = new TreeSet<>(profile.stars.keySet());
        ids.addAll(fragments.keySet());
        for (String owned : profile.owned) if (owned.indexOf('#') < 0) ids.add(owned);
        for (String id : ids) {
            var entry = new Entry();
            entry.id = id;
            entry.stars = profile.stars.getOrDefault(id, 0);
            entry.fragments = fragments.getOrDefault(id, 0);
            page.companions.add(entry);
        }
        var view = new MachineWire.View();
        view.section = "CONSTELLATIONS";
        view.session = "stars";
        view.message = message;
        view.stars = page;
        MachineWire.reply.accept(player, view);
    }
}
