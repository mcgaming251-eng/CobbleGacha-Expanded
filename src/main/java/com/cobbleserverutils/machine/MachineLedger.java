package com.cobbleserverutils.machine;

import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Server-owned machine ledger. Serialized with the block entity; never trusts client quantities. */
public final class MachineLedger {
    public enum Mode { UNCONFIGURED, ADMIN, USER, GACHA_UI }
    public enum Kind { ITEM, POKEMON }
    public enum Phase { IDLE, ANIMATING, AWAITING_COLLECTION }
    public Mode mode = Mode.UNCONFIGURED;
    public UUID owner;
    private String pinSalt = "", pinHash = "";
    public String payment = "";
    public int paymentCount = 1;
    public long proceeds;
    public List<Reward> rewards = new ArrayList<>();
    public Reservation pending;
    public static final class Reward {
        public UUID id = UUID.randomUUID();
        public Kind kind = Kind.ITEM;
        /** ItemStack codec JSON or exact Pokemon NBT JSON, rather than a lossy species name. */
        public String payload = "", label = "", grouping = "", icon = "", detail = "";
        public double weight = 1;
        public int quantity = 1;
        /** Admin supply is counted in prize bundles; user stock always remains real escrow. */
        public int limit=-1,remaining=-1;
        public String restock="NONE";
        public long nextRestock;
        public List<String> stock = new ArrayList<>();
        public Map<String,Integer> stats = new LinkedHashMap<>();
        public Reward copy() {
            Reward r = new Reward(); r.id=id;r.kind=kind;r.payload=payload;r.label=label;r.grouping=grouping;
            r.limit=limit;r.remaining=remaining;r.restock=restock;r.nextRestock=nextRestock;
            r.icon=icon;r.detail=detail;r.weight=weight;r.quantity=quantity;r.stock=new ArrayList<>(stock);r.stats=new LinkedHashMap<>(stats);return r;
        }
    }
    public static final class Reservation {
        public UUID player, rewardId;
        public String payload;
        public Kind kind;
        public boolean limitedAdmin;
        public int quantity;
        public long readyAt;
    }
    public record View(UUID id, String label, Kind kind, double probability, int remaining, Map<String,Integer> stats) {}
    public record StatRange(int minimum, int maximum) {}
    public void configure(UUID actor, boolean op, Mode target, String pin) {
        Objects.requireNonNull(actor);Objects.requireNonNull(target);
        if(mode != Mode.UNCONFIGURED) throw new IllegalStateException("Machine is already configured");
        if(target == Mode.UNCONFIGURED) throw new IllegalArgumentException("Choose a machine mode");
        if(target != Mode.USER && !op) throw new SecurityException("Operator permission required");
        if(target == Mode.USER) setPinInternal(pin);
        owner=actor;mode=target;
    }
    public boolean ownerPin(UUID actor,String pin) {return mode==Mode.USER && Objects.equals(owner,actor) && verifyPin(pin);}
    /** Mode changes must never erase valuables. */
    public void changeMode(UUID actor,boolean op,Mode target,String pin) {
        if(!op)throw new SecurityException("Operator permission required to change machine mode");
        if(mode!=Mode.GACHA_UI)throw new IllegalStateException("Only Gacha UI access cabinets can switch mode here");
        if(target!=Mode.ADMIN&&target!=Mode.USER)throw new IllegalArgumentException("Choose Admin or User mode");
        if(pending!=null||proceeds!=0||rewards.stream().anyMatch(r->!r.stock.isEmpty()))throw new IllegalStateException("Withdraw stock, payments and pending prizes first");
        if(target==Mode.USER)setPinInternal(pin);
        owner=actor;mode=target;
    }
    public boolean mayEdit(UUID actor, boolean op, String pin) {
        if(mode == Mode.UNCONFIGURED) return false;
        if(op) return true;
        return mode == Mode.USER && Objects.equals(owner,actor) && verifyPin(pin);
    }
    public void requireEditor(UUID actor, boolean op, String pin) {
        if(!mayEdit(actor,op,pin))throw new SecurityException("Machine access denied");
        if(pending != null)throw new IllegalStateException("Collect the pending prize before editing");
    }
    public void changePin(UUID actor, boolean op, String oldPin, String newPin) {
        requireEditor(actor,op,oldPin);setPinInternal(newPin);
    }
    private void setPinInternal(String pin) {
        if(pin == null || !pin.matches("[0-9]{4,8}"))throw new IllegalArgumentException("Use a 4 to 8 digit PIN");
        byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);pinSalt=HexFormat.of().formatHex(salt);pinHash=hash(pin);
    }
    private String hash(String pin) {
        try {
            var spec=new javax.crypto.spec.PBEKeySpec(pin.toCharArray(),HexFormat.of().parseHex(pinSalt),120000,256);
            try { return HexFormat.of().formatHex(javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded()); }
            finally {spec.clearPassword();}
        }catch(GeneralSecurityException e){throw new IllegalStateException(e);}
    }
    private boolean verifyPin(String pin) {
        return pin != null && !pinHash.isEmpty() && MessageDigest.isEqual(hash(pin).getBytes(StandardCharsets.US_ASCII),pinHash.getBytes(StandardCharsets.US_ASCII));
    }
    public List<View> preview() {
        double total=eligible().stream().mapToDouble(r -> r.weight).sum();
        return rewards.stream().map(r -> new View(r.id,r.label,r.kind,
            available(r) && total>0 ? r.weight/total : 0, mode==Mode.ADMIN ? (r.limit<0?-1:r.remaining) : r.stock.size(),Map.copyOf(r.stats))).toList();
    }
    /** Set by the server: whether a reward of an admin machine belongs to the gacha mode. Player machines always give what was put in. */
    public static java.util.function.Predicate<Reward> inMode = r -> true;
    public boolean offered(Reward r) {return mode!=Mode.ADMIN || inMode.test(r);}
    private boolean available(Reward r) {return offered(r) && r.weight>0 && Double.isFinite(r.weight) && (mode==Mode.ADMIN ? r.limit<0 || r.remaining>0 : !r.stock.isEmpty());}
    private List<Reward> eligible() {return rewards.stream().filter(this::available).toList();}
    /** Select and reserve before any payment is removed. Caller must commit or cancel on the server thread. */
    public Reservation reserve(UUID player, long tick, double random) {
        if(mode!=Mode.ADMIN && mode!=Mode.USER)throw new IllegalStateException("Machine cannot dispense in this mode");
        if(pending!=null)throw new IllegalStateException("A prize is waiting to be collected");
        if(payment.isBlank() || paymentCount<1)throw new IllegalStateException("Payment is not configured");
        if(!Double.isFinite(random) || random<0 || random>=1)throw new IllegalArgumentException("Invalid random value");
        List<Reward> pool=eligible();double total=pool.stream().mapToDouble(r -> r.weight).sum();
        if(pool.isEmpty() || !Double.isFinite(total))throw new IllegalStateException("Machine is out of stock");
        double choice=random*total;Reward selected=pool.getLast();
        for(Reward r:pool){choice-=r.weight;if(choice<0){selected=r;break;}}
        Reservation p=new Reservation();p.player=Objects.requireNonNull(player);p.rewardId=selected.id;p.kind=selected.kind;
        p.quantity=selected.quantity;p.payload=mode==Mode.ADMIN?selected.payload:selected.stock.removeFirst();p.readyAt=tick+120;
        if(mode==Mode.ADMIN && selected.limit>=0){selected.remaining--;p.limitedAdmin=true;}
        pending=p;return p;
    }
    /** Cancel only when payment failed, before the animation begins. */
    public void cancel(Reservation reservation) {
        if(pending!=reservation)throw new IllegalStateException("Reservation changed");
        if(pending.limitedAdmin){var r=rewards.stream().filter(e->e.id.equals(pending.rewardId)).findFirst().orElseThrow();r.remaining=Math.min(r.limit,r.remaining+1);}
        if(mode==Mode.USER)rewards.stream().filter(r -> r.id.equals(pending.rewardId)).findFirst().orElseThrow().stock.addFirst(pending.payload);
        pending=null;
    }
    public Phase phase(long tick) {return pending==null?Phase.IDLE:tick<pending.readyAt?Phase.ANIMATING:Phase.AWAITING_COLLECTION;}
    public Reservation collectible(UUID player, boolean op, long tick) {
        if(phase(tick)!=Phase.AWAITING_COLLECTION)throw new IllegalStateException("Prize is not ready");
        if(!op && !pending.player.equals(player))throw new SecurityException("This prize belongs to another player");
        return pending;
    }
    /** Clear only after the exact item/Pokemon was accepted by the destination. */
    public void collected(Reservation reservation) {
        if(pending!=reservation)throw new IllegalStateException("Reservation changed");
        pending=null;
    }
    /** Templates intentionally exclude ownership, PIN, stock, proceeds and pending prizes. */
    public MachineLedger template() {
        MachineLedger t=new MachineLedger();t.payment=payment;t.paymentCount=paymentCount;
        for(Reward r:rewards){Reward c=r.copy();c.stock.clear();c.remaining=c.limit;c.nextRestock=0;t.rewards.add(c);}return t;
    }
    public void applyTemplate(MachineLedger template, UUID actor, boolean op, String pin) {
        requireEditor(actor,op,pin);
        if(rewards.stream().anyMatch(r -> !r.stock.isEmpty()))throw new IllegalStateException("Withdraw stock before replacing the loot table");
        payment=template.payment;paymentCount=template.paymentCount;rewards=new ArrayList<>();
        for(Reward r:template.rewards){Reward c=r.copy();c.id=UUID.randomUUID();c.stock.clear();c.remaining=c.limit;c.nextRestock=0;rewards.add(c);}
    }
    public void setSupply(Reward reward,int limit,String cycle,long now) {
        if(mode!=Mode.ADMIN)throw new SecurityException("Automatic stock is only available to admin machines");
        if(pending!=null)throw new IllegalStateException("Collect the waiting prize before changing stock");
        if(!rewards.contains(reward))throw new IllegalArgumentException("Unknown reward");
        if(limit< -1 || limit==0 || limit>1000000)throw new IllegalArgumentException("Choose unlimited or a limit from 1 to 1000000");
        if(!Set.of("NONE","DAILY","WEEKLY","MONTHLY").contains(cycle))throw new IllegalArgumentException("Unknown restock cycle");
        reward.limit=limit;reward.remaining=limit;reward.restock=limit<0?"NONE":cycle;reward.nextRestock=nextReset(now,reward.restock);
    }
    public void restock(Reward reward,long now) {
        if(mode!=Mode.ADMIN)throw new SecurityException("User stock must be supplied by its owner");
        if(pending!=null)throw new IllegalStateException("Collect the waiting prize before restocking");
        reward.remaining=reward.limit;reward.nextRestock=nextReset(now,reward.restock);
    }
    /** Wall-clock UTC calendar boundaries; unloaded machines catch up on their next use. */
    public boolean refreshStock(long now) {
        if(mode!=Mode.ADMIN)return false;boolean changed=false;
        for(var reward:rewards){
            if(reward.limit<0 || reward.restock.equals("NONE"))continue;
            if(reward.nextRestock==0){reward.nextRestock=nextReset(now,reward.restock);changed=true;}
            else if(now>=reward.nextRestock){reward.remaining=reward.limit;reward.nextRestock=nextReset(now,reward.restock);changed=true;}
        }
        return changed;
    }
    public static long nextReset(long now,String cycle) {
        var date=java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneOffset.UTC).toLocalDate();
        return switch(cycle){
            case "DAILY" -> date.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
            case "WEEKLY" -> date.with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
            case "MONTHLY" -> date.withDayOfMonth(1).plusMonths(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
            default -> 0;
        };
    }
    public static Map<String,StatRange> ranges(List<Reward> group) {
        Map<String,StatRange> result=new LinkedHashMap<>();
        for(Reward r:group)r.stats.forEach((key,n) -> result.compute(key,(k,v) -> v==null?new StatRange(n,n):new StatRange(Math.min(v.minimum,n),Math.max(v.maximum,n))));
        return result;
    }
}
