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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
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
    private static final Gson JSON = new Gson();
    private static final Map<EntityType<?>, String> KEYS = new Reference2ObjectOpenHashMap<>();
    private static final Map<UUID, Profile> PROFILES = new HashMap<>();
    private static final Map<String, Long> GUARDED = new HashMap<>();
    private static final int[][] TOTALS = new int[StarRules.STARS + 1][StarRules.MOST.length];
    private static StarRules rules = new StarRules();

    /** Whether this server's companions can have stars. */
    public static boolean enabled() { return rules.enabled; }
    private static MinecraftServer server;
    /** Raised whenever rules or stars change, which makes every companion refresh at its next look. */
    private static int revision = 1;
    /** The companion whose turn it is. Half of the Gacha Waifus abilities do not say who dealt their damage. */
    private static TamableAnimal acting;

    /** One player's companions. "owned" also holds custom looks, as the companion followed by # and a number. */
    private static final class Profile {
        Map<String, Integer> stars = new TreeMap<>();
        Set<String> owned = new TreeSet<>();
        CompanionLedger ledger = new CompanionLedger();
        transient boolean broken, moved;
    }

    /** What the Constellations page shows. */
    public static final class Page {
        public String focus = "";
        public int universal;
        public long balance;
        /** The player is to click a companion now, so the page gets out of the way. */
        public boolean choosing;
        public StarRules rules;
        public List<Entry> companions = new ArrayList<>();
    }
    public static final class Entry {
        public String id = "";
        public int stars, fragments;
        /** Companions of this kind that fell and can come back or be refunded here, and the name of the next one. */
        public int fallen, price, payback;
        public String name = "";
        /** Where the one with the stars is, and whether another of the kind is close enough to take them. */
        public String place = "";
        public boolean nearby;
    }

    private Constellations() {}

    /** Called when the server starts and when its settings are saved. */
    static void configure(StarRules next) {
        rules = next;
        for (int i = 0; i < TOTALS.length; i++) TOTALS[i] = next.total(i);
        revision++;
    }

    /** The world's age when it was loaded, to notice what a crash undid. */
    private static long loaded;
    static void started(MinecraftServer running) {
        server = running;
        loaded = running.overworld().getGameTime();
    }

    static void forget() {
        if (server != null) PROFILES.forEach((id, profile) -> { if (profile.moved) keep(server, id, profile); });
        server = null;
        PROFILES.clear();
        GUARDED.clear();
        MOVED.clear();
        CHOOSING.clear();
        QUIET.clear();
        acting = null;
    }

    // ------------------------------------------------------------------ in the world

    /** The companion's name in the records, or null for anything else. */
    public static String key(Entity entity) {
        if (!(entity instanceof TamableAnimal)) return null;
        String key = KEYS.get(entity.getType());
        if (key == null) {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            KEYS.put(entity.getType(), key = CompanionRewards.PROVIDERS.contains(id.getNamespace()) ? id.toString() : "");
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
        if (owner != null && companion.isAlive()) {
            var profile = profile(companion.getServer(), owner);
            if (!profile.broken) {
                if (profile.ledger.leftover(bearer.cobblegacha$id(), bearer.cobblegacha$life())) {
                    // She was revived or refunded since; this is what an older save of the world still had of her.
                    companion.discard();
                    return;
                }
                if (com.cobbleserverutils.mode.CardCollection.rules().outsideCompanions && companion.getOwner() instanceof ServerPlayer here)
                    com.cobbleserverutils.mode.CardCollection.companion(here, key, false);
                if (carries(companion, key, owner, profile) && rules.enabled) stars = Math.clamp(profile.stars.getOrDefault(key, 0), 0, StarRules.STARS);
            }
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

    /** Whether the stars are hers. Only one of a kind has them: the first one seen, until the player chooses another. */
    private static boolean carries(TamableAnimal companion, String key, UUID owner, Profile profile) {
        var bearer = (StarBearer) companion;
        // Companions from before this update, or from elsewhere, count as owned once they are out.
        bearer.cobblegacha$mourned(false);
        boolean changed = profile.owned.add(key);
        var bond = profile.ledger.bonds.get(key);
        String body = companion.getStringUUID();
        if (bearer.cobblegacha$id().isEmpty()) {
            // After a crash the world may not know the id she was given, but her body is the same.
            if (bond != null && bond.seen.equals(body)) bearer.cobblegacha$id(bond.id, profile.ledger.lives.getOrDefault(bond.id, ""));
            else bearer.cobblegacha$id(UUID.randomUUID().toString(), "");
        }
        changed |= profile.ledger.stands(bearer.cobblegacha$id());
        if (bond == null) {
            profile.ledger.bind(key, bearer.cobblegacha$id(), body, companion.getServer().overworld().getGameTime());
            bond = profile.ledger.bonds.get(key);
            changed = true;
        }
        boolean hers = bond.id.equals(bearer.cobblegacha$id());
        if (hers && !bond.seen.equals(body)) {
            var other = loaded(companion.getServer(), bond.seen);
            if (other instanceof StarBearer twin && other != companion && other.isAlive() && twin.cobblegacha$id().equals(bond.id)
                    && !profile.ledger.leftover(twin.cobblegacha$id(), twin.cobblegacha$life())) {
                // A copy made by a command or a creative player is somebody else.
                bearer.cobblegacha$id(UUID.randomUUID().toString(), "");
                hers = false;
            } else bond.seen = body;
        }
        if (hers) {
            bond.world = companion.level().dimension().location().toString();
            bond.x = companion.getBlockX();
            bond.y = companion.getBlockY();
            bond.z = companion.getBlockZ();
            profile.moved = true;
        }
        if (changed) keep(companion.getServer(), owner, profile);
        if (!hers) beckon(companion, key, owner);
        return hers;
    }

    private static Entity loaded(MinecraftServer server, String body) {
        if (body.isEmpty()) return null;
        var id = UUID.fromString(body);
        for (var level : server.getAllLevels()) {
            var found = level.getEntity(id);
            if (found != null) return found;
        }
        return null;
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
        // In proportion, so that moving the stars back and forth does not heal anyone.
        if (after != before && before > 0 && companion.isAlive()) companion.setHealth(Math.max(.1f, companion.getHealth() * after / before));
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

    // ------------------------------------------------------------------ the fallen

    private static final int MOST_BODY = 200_000;
    private static final long MOVE_WAIT = 20 * 60;
    private static final Map<String, Long> MOVED = new HashMap<>();

    private static Profile mourner(LivingEntity entity, String key) {
        if (key == null || entity.level().isClientSide || !(entity instanceof TamableAnimal companion) || companion.getOwnerUUID() == null
                || CompanionRewards.comesBack(key) || !CompanionRewards.summoned(key)) return null;
        var profile = profile(entity.getServer(), companion.getOwnerUUID());
        return profile.broken ? null : profile;
    }

    /** Before a companion dies. When she can be revived she keeps what she carries, so none of it may also drop. */
    public static void dying(LivingEntity entity) {
        var bearer = (StarBearer) entity;
        if (!bearer.cobblegacha$mourned()) bearer.cobblegacha$kept(rules.revive && mourner(entity, key(entity)) != null && body(entity, false).length() <= MOST_BODY);
    }

    /** After it. A death that another mod prevented does not get here. */
    public static void died(LivingEntity entity) {
        String key = key(entity);
        var profile = mourner(entity, key);
        var bearer = (StarBearer) entity;
        // Some mods let the same body die twice, and by then she carries nothing.
        if (profile == null || !entity.isDeadOrDying() || bearer.cobblegacha$mourned()) return;
        bearer.cobblegacha$mourned(true);
        if (bearer.cobblegacha$id().isEmpty()) bearer.cobblegacha$id(UUID.randomUUID().toString(), "");
        var one = new CompanionLedger.Fallen();
        one.id = bearer.cobblegacha$id();
        one.life = bearer.cobblegacha$life();
        one.key = key;
        String name = entity.getName().getString();
        one.name = name.substring(0, Math.min(name.length(), 64));
        one.died = entity.getServer().overworld().getGameTime();
        boolean kept = bearer.cobblegacha$kept();
        one.body = body(entity, !kept);
        if (kept) {
            // Her body lies there for a second, and someone may still be looking into her pack.
            for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) entity.setItemSlot(slot, ItemStack.EMPTY);
            CompanionRewards.emptyPack(entity);
            // Whatever could not be taken from her must not be in both places.
            if (strip(saved(entity))) one.body = body(entity, true);
        }
        UUID owner = ((TamableAnimal) entity).getOwnerUUID();
        profile.owned.add(key);
        if (!profile.ledger.fall(one)) return;
        keep(entity.getServer(), owner, profile);
        var player = entity.getServer().getPlayerList().getPlayer(owner);
        if (player == null) return;
        if (rules.revive) player.sendSystemMessage(Component.literal(one.name + " can be revived for " + cost(one) + " on the Constellations page."));
        else if (payback(profile, key) > 0) player.sendSystemMessage(Component.literal(one.name + " can be refunded on the Constellations page."));
    }

    /** When a companion is gone for good or put away. Most mods bring back someone new, who may then have the stars. */
    public static void leaves(LivingEntity entity) {
        String key = key(entity);
        if (key == null || entity.level().isClientSide || ((TamableAnimal) entity).getOwnerUUID() == null || !CompanionRewards.forgets(key)) return;
        var profile = PROFILES.get(((TamableAnimal) entity).getOwnerUUID());
        if (profile == null || profile.broken) return;
        var bond = profile.ledger.bonds.get(key);
        if (bond == null || !bond.id.equals(((StarBearer) entity).cobblegacha$id())) return;
        profile.ledger.bonds.remove(key);
        profile.moved = true;
    }

    private static CompoundTag saved(LivingEntity entity) { return entity.saveWithoutId(new CompoundTag()); }

    /** Everything about her that is worth keeping, as text. */
    private static String body(LivingEntity entity, boolean bare) {
        var tag = saved(entity);
        for (String name : List.of("UUID", "Pos", "Motion", "Rotation", "Passengers", "leash", "Leash", "Fire", "Air", "FallDistance", "OnGround", "PortalCooldown",
                "TicksFrozen", "Health", "HurtTime", "HurtByTimestamp", "DeathTime", "FallFlying", "AbsorptionAmount", "active_effects", "SleepingX", "SleepingY", "SleepingZ"))
            tag.remove(name);
        if (bare) strip(tag);
        var out = new java.io.ByteArrayOutputStream();
        try {
            NbtIo.writeCompressed(tag, out);
        } catch (IOException impossible) {
            throw new java.io.UncheckedIOException(impossible);
        }
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    /** Removes every item from saved data, and tells whether there was any. */
    private static boolean strip(Tag tag) {
        boolean found = false;
        if (tag instanceof CompoundTag compound) {
            for (String name : List.copyOf(compound.getAllKeys())) {
                if (item(compound.get(name))) {
                    compound.remove(name);
                    found = true;
                } else found |= strip(compound.get(name));
            }
        } else if (tag instanceof ListTag list) {
            for (int i = 0; i < list.size(); i++) {
                if (item(list.get(i))) {
                    list.set(i, new CompoundTag());
                    found = true;
                } else found |= strip(list.get(i));
            }
        }
        return found;
    }
    private static boolean item(Tag tag) {
        return tag instanceof CompoundTag one && one.contains("id", Tag.TAG_STRING) && (one.contains("count") || one.contains("Count"));
    }

    private static String cost(CompanionLedger.Fallen one) {
        return one.paid || rules.price == 0 ? "free" : rules.price + " " + StarRules.currencyName(rules.currency);
    }
    private static int payback(Profile profile, String key) { return profile.ledger.credits.getOrDefault(key, 0) > 0 ? rules.payback : 0; }

    /** A copy to work on. It replaces the player's records only once everything went well. */
    private static Profile draft(Profile profile) {
        var copy = JSON.fromJson(JSON.toJson(profile), Profile.class);
        copy.moved = profile.moved;
        return copy;
    }

    private static CompanionLedger.Fallen mourned(ServerPlayer player, Profile profile, String key) {
        if (profile.broken) throw new IllegalArgumentException("Your companions could not be read. Tell an administrator.");
        var one = profile.ledger.latest(key);
        if (one == null) throw new IllegalArgumentException("None of your " + StarItem.nameOf(key).getString() + " has fallen.");
        if (!player.isAlive() || player.isSpectator()) throw new IllegalArgumentException("You cannot do that right now.");
        return one;
    }

    private static String revive(ServerPlayer player, String key, int shown) {
        if (!rules.revive) throw new IllegalArgumentException("Reviving companions is turned off on this server.");
        var draft = draft(profile(player.server, player.getUUID()));
        var one = mourned(player, draft, key);
        int price = one.paid ? 0 : rules.price;
        if (shown != price) throw new IllegalArgumentException("The price is " + cost(one) + " now. Click again if you agree.");
        String currency = rules.currency, life = UUID.randomUUID().toString().substring(0, 8);
        var level = player.serverLevel();
        var companion = awaken(player, one, life);
        draft.ledger.revive(one, life, player.server.overworld().getGameTime());
        var bond = draft.ledger.bonds.get(key);
        if (bond != null && bond.id.equals(one.id)) bond.seen = companion.getStringUUID();
        if (!CompanionMoney.take(player, currency, price)) throw new IllegalArgumentException("You need " + cost(one) + " to revive " + one.name + ".");
        var before = profile(player.server, player.getUUID());
        boolean here = false;
        try {
            if (!keep(player.server, player.getUUID(), draft)) throw new IllegalArgumentException("The revival could not be saved, so nothing was taken. Tell an administrator.");
            PROFILES.put(player.getUUID(), draft);
            here = level.addFreshEntity(companion);
            if (!here) throw new IllegalArgumentException(one.name + " cannot appear here, so nothing was taken. Try another place.");
        } finally {
            if (!here) {
                companion.discard();
                PROFILES.put(player.getUUID(), before);
                keep(player.server, player.getUUID(), before);
                CompanionMoney.give(player, currency, price);
            }
        }
        revision++;
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, companion.getX(), companion.getY(.5), companion.getZ(), 40, .4, .6, .4, .3);
        level.playSound(null, companion.getX(), companion.getY(), companion.getZ(), SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, .6f, 1.2f);
        return one.name + " is back" + (price == 0 ? "." : " for " + price + " " + StarRules.currencyName(currency) + ".");
    }

    private static TamableAnimal awaken(ServerPlayer player, CompanionLedger.Fallen one, String life) {
        var type = EntityType.byString(one.key).orElse(null);
        if (type == null || !(type.create(player.serverLevel()) instanceof TamableAnimal companion)) throw new IllegalArgumentException("The mod of this companion is not installed any more.");
        try {
            companion.load(NbtIo.readCompressed(new java.io.ByteArrayInputStream(Base64.getDecoder().decode(one.body)), NbtAccounter.unlimitedHeap()));
        } catch (IOException | RuntimeException damaged) {
            ServerSettings.log("Cannot read the fallen companion " + one.name + " of " + player.getUUID(), damaged);
            throw new IllegalArgumentException("The record of " + one.name + " is damaged. Nothing was taken. Tell an administrator.");
        }
        companion.setOwnerUUID(player.getUUID());
        companion.setTame(true, false);
        ((StarBearer) companion).cobblegacha$id(one.id, life);
        companion.setHealth(companion.getMaxHealth());
        // Beside the player when there is room, else where the player stands.
        var look = net.minecraft.world.phys.Vec3.directionFromRotation(0, player.getYRot()).scale(1.6);
        companion.moveTo(player.getX() + look.x, player.getY(), player.getZ() + look.z, player.getYRot() + 180, 0);
        if (!player.serverLevel().noCollision(companion) || player.serverLevel().getBlockState(companion.blockPosition().below()).isAir())
            companion.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        return companion;
    }

    private static String refund(ServerPlayer player, String key, int shown) {
        if (rules.revive) throw new IllegalArgumentException("Companions can be revived on this server, so there are no refunds.");
        var before = profile(player.server, player.getUUID());
        var draft = draft(before);
        var one = mourned(player, draft, key);
        int amount = payback(draft, key);
        if (amount == 0) throw new IllegalArgumentException("Only companions won from the gacha are refunded.");
        if (shown != amount) throw new IllegalArgumentException("The refund is " + amount + " " + StarRules.currencyName(rules.currency) + " now. Click again if you agree.");
        draft.ledger.refund(one);
        if (!keep(player.server, player.getUUID(), draft)) throw new IllegalArgumentException("The refund could not be saved. Nothing changed. Tell an administrator.");
        try {
            CompanionMoney.give(player, rules.currency, amount);
        } catch (RuntimeException failed) {
            keep(player.server, player.getUUID(), before);
            if (failed instanceof IllegalArgumentException) throw failed;
            ServerSettings.log("Cannot pay the refund of " + player.getUUID(), failed);
            throw new IllegalArgumentException("The refund could not be paid. Nothing changed. Tell an administrator.");
        }
        PROFILES.put(player.getUUID(), draft);
        return "You were refunded " + amount + " " + StarRules.currencyName(rules.currency) + " for " + one.name + ".";
    }

    /** The player's companions close by that do not have the stars of their kind. */
    private static Map<String, TamableAnimal> nearby(ServerPlayer player, Profile profile) {
        var found = new HashMap<String, TamableAnimal>();
        for (var one : player.serverLevel().getEntitiesOfClass(TamableAnimal.class, player.getBoundingBox().inflate(REACH),
                one -> one.isAlive() && player.getUUID().equals(one.getOwnerUUID()) && key(one) != null)) {
            var bond = profile.ledger.bonds.get(key(one));
            String id = ((StarBearer) one).cobblegacha$id();
            if (bond == null || id.isEmpty() || bond.id.equals(id)) continue;
            found.merge(key(one), one, (a, b) -> a.distanceToSqr(player) <= b.distanceToSqr(player) ? a : b);
        }
        return found;
    }

    private static final int REACH = 48, CHOOSE_TIME = 20 * 30;
    /** Someone who clicked the button and may now click a companion. Dying or leaving makes another player object, which ends it. */
    private record Choice(ServerPlayer player, String key, long until) {}
    private static final Map<UUID, Choice> CHOOSING = new HashMap<>();
    /** The second half of a click must not open her menu. */
    private static final Map<UUID, Long> QUIET = new HashMap<>();

    private static Choice choice(MinecraftServer server, UUID player) {
        var choice = CHOOSING.get(player);
        if (choice == null) return null;
        if (choice.player.isAlive() && !choice.player.isSpectator() && server.getPlayerList().getPlayer(player) == choice.player && server.getTickCount() < choice.until) return choice;
        CHOOSING.remove(player);
        return null;
    }

    private static void mayMove(ServerPlayer player, String key) {
        Long last = MOVED.get(player.getUUID() + " " + key);
        long now = player.server.getTickCount();
        if (last != null && now - last < MOVE_WAIT) throw new IllegalArgumentException("The stars just moved. Wait " + (MOVE_WAIT - now + last + 19) / 20 + " seconds.");
    }

    /** Lets the player click who gets the stars. Nothing changes until that click. */
    private static void choose(ServerPlayer player, String key) {
        var profile = profile(player.server, player.getUUID());
        if (profile.broken) throw new IllegalArgumentException("Your companions could not be read. Tell an administrator.");
        if (!rules.enabled) throw new IllegalArgumentException("Constellations are turned off on this server.");
        if (!player.isAlive() || player.isSpectator()) throw new IllegalArgumentException("You cannot do that right now.");
        if (!nearby(player, profile).containsKey(key)) throw new IllegalArgumentException("There is no other " + StarItem.nameOf(key).getString() + " of yours close by.");
        mayMove(player, key);
        CHOOSING.put(player.getUUID(), new Choice(player, key, player.server.getTickCount() + CHOOSE_TIME));
        player.displayClientMessage(Component.literal("Right-click the " + StarItem.nameOf(key).getString() + " that should have the stars."), true);
    }

    /** While the player chooses, everyone who could get the stars sparkles for that player. */
    private static void beckon(TamableAnimal companion, String key, UUID owner) {
        if (CHOOSING.isEmpty()) return;
        var choice = choice(companion.getServer(), owner);
        if (choice == null || !choice.key.equals(key) || choice.player.level() != companion.level()) return;
        ((ServerLevel) companion.level()).sendParticles(choice.player, ParticleTypes.HAPPY_VILLAGER, false, companion.getX(), companion.getY() + companion.getBbHeight() + .3, companion.getZ(), 12, .3, .2, .3, 0);
        choice.player.displayClientMessage(Component.literal("Right-click the " + StarItem.nameOf(key).getString() + " that should have the stars (" + (choice.until - companion.getServer().getTickCount() + 19) / 20 + ")"), true);
    }

    /** A right-click on anything. True when it was about the stars and must do nothing else. */
    public static boolean clicked(ServerPlayer player, Entity entity) {
        if (CHOOSING.isEmpty() && QUIET.isEmpty()) return false;
        Long quiet = QUIET.get(player.getUUID());
        if (quiet != null) {
            if (player.server.getTickCount() < quiet) return true;
            QUIET.remove(player.getUUID());
        }
        var choice = choice(player.server, player.getUUID());
        String key = key(entity);
        if (choice == null || key == null) return false;
        QUIET.put(player.getUUID(), player.server.getTickCount() + 5L);
        String message;
        try {
            message = move(player, (TamableAnimal) entity, key, choice);
            CHOOSING.remove(player.getUUID());
        } catch (IllegalArgumentException refused) {
            message = refused.getMessage();
        }
        player.displayClientMessage(Component.literal(message), true);
        // The client may have fed her the item in hand already.
        player.containerMenu.sendAllDataToRemote();
        return true;
    }

    private static String move(ServerPlayer player, TamableAnimal next, String key, Choice choice) {
        String kind = StarItem.nameOf(choice.key).getString();
        if (!key.equals(choice.key)) throw new IllegalArgumentException("Choose one of your " + kind + ".");
        if (!next.isAlive() || next.isRemoved()) throw new IllegalArgumentException("This one has fallen. Choose another.");
        if (!player.getUUID().equals(next.getOwnerUUID())) throw new IllegalArgumentException("This " + kind + " is not yours.");
        if (!rules.enabled) throw new IllegalArgumentException("Constellations are turned off on this server.");
        mayMove(player, key);
        // She may have been tamed a moment ago, or be a leftover that is about to disappear.
        look(next, key);
        if (next.isRemoved()) throw new IllegalArgumentException("This one is gone. Choose another.");
        var profile = profile(player.server, player.getUUID());
        if (profile.broken) throw new IllegalArgumentException("Your companions could not be read. Tell an administrator.");
        String id = ((StarBearer) next).cobblegacha$id(), name = next.getName().getString();
        var bond = profile.ledger.bonds.get(key);
        if (bond != null && bond.id.equals(id)) throw new IllegalArgumentException(name + " already has the stars. Choose another.");
        var draft = draft(profile);
        draft.ledger.bind(key, id, next.getStringUUID(), player.server.overworld().getGameTime());
        if (!keep(player.server, player.getUUID(), draft)) throw new IllegalArgumentException("That could not be saved, so the stars stay where they are. Tell an administrator.");
        PROFILES.put(player.getUUID(), draft);
        MOVED.put(player.getUUID() + " " + key, (long) player.server.getTickCount());
        revision++;
        look(next, key);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, next.getX(), next.getY(.5), next.getZ(), 30, .4, .7, .4, .08);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.2f);
        ActivityLog.add(player.server, "REWARD", ActivityLog.name(player), "Move stars", name + " has them now", -1);
        return name + " has the stars now.";
    }

    private static String place(MinecraftServer server, Profile profile, String key) {
        var bond = profile.ledger.bonds.get(key);
        if (bond == null) return "";
        for (var one : profile.ledger.fallen) if (one.id.equals(bond.id)) return "Fallen";
        var body = loaded(server, bond.seen);
        boolean here = body instanceof LivingEntity living && living.isAlive();
        if (bond.world.isEmpty()) return "";
        String world = bond.world.substring(bond.world.indexOf(':') + 1).replace("the_", "").replace('_', ' ');
        return (here ? "Alive at " + body.getBlockX() + " " + body.getBlockY() + " " + body.getBlockZ() : "Last seen at " + bond.x + " " + bond.y + " " + bond.z) + " (" + world + ")";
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
                if (loaded == null || loaded.stars == null || loaded.owned == null || loaded.ledger == null || !loaded.ledger.complete()) throw new IOException("The file is incomplete");
            }
            loaded.ledger.count(loaded.owned);
            loaded.ledger.restart(Constellations.loaded);
        } catch (IOException | RuntimeException error) {
            loaded = new Profile();
            loaded.broken = true;
            ServerSettings.log("Cannot read " + file + "; this player's stars are off until it is repaired and the server restarted", error);
        }
        PROFILES.put(player, loaded);
        return loaded;
    }

    /** The companions a player has won, without the looks they were dressed in. */
    public static List<String> owned(ServerPlayer player) {
        var found = new TreeSet<String>();
        for (String one : profile(player.server, player.getUUID()).owned) found.add(one.indexOf('#') < 0 ? one : one.substring(0, one.indexOf('#')));
        return List.copyOf(found);
    }

    private static boolean keep(MinecraftServer server, UUID player, Profile profile) {
        if (profile.broken) return false;
        profile.ledger.tidy(server.overworld().getGameTime());
        Path file = file(server, player);
        try {
            Files.createDirectories(file.getParent());
            Path pending = file.resolveSibling(player + ".tmp");
            Files.writeString(pending, JSON.toJson(profile));
            Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING);
            profile.moved = false;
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
        if (id != null) com.cobbleserverutils.mode.CardCollection.companion(player, id.toString(), true);
        if (id != null) com.cobbleserverutils.quest.QuestGoals.countLater(player, "PULL_COMPANION", Map.of("COMPANION", id.toString()), count);
        var profile = id == null ? null : profile(player.server, player.getUUID());
        if (profile == null || profile.broken || !rules.enabled) {
            if (profile != null && !profile.broken) {
                profile.ledger.credit(id.toString(), count);
                keep(player.server, player.getUUID(), profile);
            }
            for (int i = 0; i < count; i++) Util.INSTANCE.giveStack(player, CompanionRewards.prize(reward).copyWithCount(1));
            return;
        }
        String key = id.toString();
        var look = CompanionRewards.settings(reward);
        // A companion dressed for a banner is worth having even when the plain one is already here.
        String copy = look.isEmpty() ? key : key + "#" + Integer.toHexString(look.toString().hashCode());
        int extra = 0;
        for (int i = 0; i < count; i++) {
            boolean fresh = profile.owned.add(copy);
            if (fresh || !rules.duplicates) {
                profile.owned.add(key);
                profile.ledger.credit(key, 1);
                keep(player.server, player.getUUID(), profile);
                Util.INSTANCE.giveStack(player, CompanionRewards.prize(reward).copyWithCount(1));
            } else extra++;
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
        com.cobbleserverutils.quest.QuestGoals.countLater(player, "LIGHT_STAR", Map.of("COMPANION", key), 1);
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
                case "STARS_REVIVE" -> message = revive(player, key, request.amount);
                case "STARS_REFUND" -> message = refund(player, key, request.amount);
                case "STARS_BIND" -> {
                    choose(player, key);
                    var view = new MachineWire.View();
                    view.section = "CONSTELLATIONS";
                    view.session = "stars";
                    view.stars = new Page();
                    view.stars.choosing = true;
                    MachineWire.reply.accept(player, view);
                    return true;
                }
                default -> throw new IllegalArgumentException("Unknown constellation action");
            }
        } catch (IllegalArgumentException refused) {
            message = refused.getMessage();
        } catch (RuntimeException failed) {
            ServerSettings.log("A request from the Constellations page failed", failed);
            message = "That did not work. See the server log.";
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
            token = CompanionRewards.ownedCopy(token);
            find(player, fragment ? key : "").shrink(1);
            // A fragment is a copy that was won. A Universal Star may have been bought, and must not turn into a refund.
            if (fragment && !profile.broken) {
                profile.ledger.credit(key, 1);
                keep(player.server, player.getUUID(), profile);
            }
            String name = CompanionRewards.title(token);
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
        try {
            page.balance = CompanionMoney.balance(player, rules.currency);
        } catch (RuntimeException closed) {
            page.balance = 0;
        }
        var close = nearby(player, profile);
        var fragments = new TreeMap<String, Integer>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            String companion = StarItem.companion(stack);
            if (!companion.isEmpty()) fragments.merge(companion, stack.getCount(), Integer::sum);
        }
        var ids = new TreeSet<>(profile.stars.keySet());
        ids.addAll(fragments.keySet());
        for (var one : profile.ledger.fallen) ids.add(one.key);
        for (String owned : profile.owned) if (owned.indexOf('#') < 0) ids.add(owned);
        for (String id : ids) {
            var entry = new Entry();
            entry.id = id;
            entry.stars = profile.stars.getOrDefault(id, 0);
            entry.fragments = fragments.getOrDefault(id, 0);
            entry.nearby = close.containsKey(id);
            entry.place = place(player.server, profile, id);
            var fallen = profile.ledger.latest(id);
            if (fallen != null) {
                entry.fallen = profile.ledger.count(id);
                entry.name = fallen.name;
                entry.price = fallen.paid ? 0 : rules.price;
                entry.payback = payback(profile, id);
            }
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
