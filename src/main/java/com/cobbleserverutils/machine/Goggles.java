package com.cobbleserverutils.machine;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Star Goggles: worn or held, they show the stats of whatever the player looks at, and what its stars add. */
public final class Goggles extends Item implements Equipable {
    public static final int REACH = 32;
    public static Item item;

    /** Read from the living entity, so the bonuses are the ones really in effect. */
    public static final class Stats {
        public int entity, stars = -1, hitAge = -1;
        public String owner = "";
        public double health, armor, attack, speed, knockback;
        public double healthBonus, armorBonus, attackBonus, speedBonus, knockbackBonus;
        public float hit, hitBonus;
    }

    private Goggles() { super(new Properties().stacksTo(1).rarity(Rarity.RARE)); }
    public static Item make() { return item = new Goggles(); }

    @Override public EquipmentSlot getEquipmentSlot() { return EquipmentSlot.HEAD; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) { return swapWithEquipmentSlot(this, level, player, hand); }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Shows the stats and star bonuses of what you look at.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Wear them, or hold them in either hand.").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static boolean used(Player player) {
        return item != null && (player.getItemBySlot(EquipmentSlot.HEAD).is(item) || player.getMainHandItem().is(item) || player.getOffhandItem().is(item));
    }

    static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (!request.action.equals("GOGGLES_LOOK")) return false;
        int id;
        try { id = Integer.parseInt(request.value); } catch (NumberFormatException broken) { return true; }
        if (!used(player) || !(player.serverLevel().getEntity(id) instanceof LivingEntity target) || target.isInvisibleTo(player)
                || player.distanceToSqr(target) > (REACH + 8) * (REACH + 8)) return true;
        var view = new MachineWire.View();
        view.section = "GOGGLES";
        view.session = "goggles";
        view.goggles = read(target);
        MachineWire.reply.accept(player, view);
        return true;
    }

    static Stats read(LivingEntity target) {
        var stats = new Stats();
        stats.entity = target.getId();
        stats.health = target.getMaxHealth();
        stats.armor = value(target, Attributes.ARMOR);
        stats.attack = value(target, Attributes.ATTACK_DAMAGE);
        stats.speed = value(target, Attributes.MOVEMENT_SPEED);
        stats.knockback = value(target, Attributes.KNOCKBACK_RESISTANCE);
        if (Constellations.key(target) == null) return stats;
        var bearer = (StarBearer) target;
        stats.stars = bearer.cobblegacha$stars();
        stats.healthBonus = bonus(target, Attributes.MAX_HEALTH);
        stats.armorBonus = bonus(target, Attributes.ARMOR);
        stats.speedBonus = bonus(target, Attributes.MOVEMENT_SPEED);
        stats.knockbackBonus = bonus(target, Attributes.KNOCKBACK_RESISTANCE);
        // Star damage is added to the blow itself, not to the attack attribute.
        stats.attackBonus = stats.attack <= 0 ? 0 : StarRules.damage(stats.attack, Constellations.damagePercent(stats.stars), true);
        stats.attack += stats.attackBonus;
        if (bearer.cobblegacha$hitTick() > 0) {
            stats.hit = bearer.cobblegacha$hit();
            stats.hitBonus = bearer.cobblegacha$hitBonus();
            stats.hitAge = Math.max(0, target.tickCount - bearer.cobblegacha$hitTick());
        }
        var owner = ((TamableAnimal) target).getOwnerUUID();
        var cache = target.getServer().getProfileCache();
        if (owner != null) {
            var online = target.getServer().getPlayerList().getPlayer(owner);
            stats.owner = online != null ? online.getGameProfile().getName() : cache == null ? "Unknown" : cache.get(owner).map(profile -> profile.getName()).orElse("Unknown");
        }
        return stats;
    }

    private static double value(LivingEntity target, Holder<Attribute> attribute) {
        var instance = target.getAttribute(attribute);
        return instance == null ? 0 : instance.getValue();
    }
    private static double bonus(LivingEntity target, Holder<Attribute> attribute) {
        var instance = target.getAttribute(attribute);
        var star = instance == null ? null : instance.getModifier(Constellations.ID);
        if (star == null) return 0;
        return star.operation() == AttributeModifier.Operation.ADD_VALUE ? star.amount() : star.amount() * instance.getBaseValue();
    }
}
