package com.cobbleserverutils.machine;

import com.google.gson.Gson;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

/** Loader-neutral channel and deliberately limited client views. No stock/PIN payloads sent publicly. */
public final class MachineWire {
    public static final Gson JSON=new Gson();
    public static java.util.function.Consumer<String> clientReply=json->{};
    public static java.util.function.BiConsumer<ServerPlayer,View> reply=(p,v)->{};
    public static final class Request {
        public String session="", action="REFRESH", value="", id="", query="";
        public int amount=1,page,limit=-1;
        public double weight=1;
        public boolean group;
        public PokemonDraft pokemon;
        public BannerTuning.Settings tuning;
        public EventStore.Draft event;
        public SchedulePlan.Draft schedule;
        public int[] counters;
        public ServerSettings.Data settings;
        public com.cobbleserverutils.mode.CollectionRules.Data collection;
    }
    public static final class PokemonDraft {
        public String species="",form="",nature="",ability="",gender="",heldItem="";
        public int level=5;
        public boolean shiny;
        public int[] ivs={-1,-1,-1,-1,-1,-1},evs={0,0,0,0,0,0};
    }
    public static final class Row {
        public String id="",label="",icon="",detail="",group="";
        public double chance,weight;
        public int count,quantity=1,limit=-1;
        public String restock="NONE";
        public long nextRestock;
        public boolean pokemon;
        public List<String> members=new ArrayList<>();
        public Map<String,String> ranges=new LinkedHashMap<>();
        public Map<String,Integer> stats=new LinkedHashMap<>();
    }
    /** One of the default banner sets. The states belong to its banners, in order: HERE, CHANGED, DELETED, WAITING or nothing. */
    public static final class BannerSet {public String id="";public boolean available,on,fits;public List<String> states=new ArrayList<>();}
    /** A mod on the server whose rewards CobbleGacha can use. */
    public static final class Mod {public String id="",name="";public boolean companion;}
    public static final class View {
        public String session="",mode="UNCONFIGURED",section="MAIN",message="",payment="",phase="IDLE",machine="";
        public boolean editor,op,unlocked,owner,pickerGrouped;
        public boolean machinesEnabled=true,disabled;
        public boolean pokemonAvailable=true;
        public boolean firstSetup, rewardPreview;
        public List<MachineAdmin.Entry> machines=new ArrayList<>();
        public BannerTuning.Settings tuning;
        public EventManager.View events;
        public BannerSchedule.View schedule;
        public PullSimulation.Report simulation;
        public Row customPreview;
        public List<String> options=new ArrayList<>();
        public List<Mod> mods=new ArrayList<>();
        public ServerSettings.Data settings;
        public Constellations.Page stars;
        public com.cobbleserverutils.mode.CardCollection.Page collection;
        public Goggles.Stats goggles;
        public BannerCheck.Facts banner;
        public List<BannerSet> sets=new ArrayList<>();public boolean automatic,shared;
        public List<String> backups=new ArrayList<>();
        public List<ActivityLog.Entry> log=new ArrayList<>();
        public int logTotal;
        public int page,pages=1,paymentCount=1;
        public long proceeds;
        public List<Row> rows=new ArrayList<>();
        public List<String> templates=new ArrayList<>();
    }
    public record Action(String json) implements CustomPacketPayload {
        public static final Type<Action> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleserverutils","machine_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=StreamCodec.ofMember((p,b)->b.writeUtf(p.json,16384),b->new Action(b.readUtf(16384)));
        public Type<Action> type(){return TYPE;}
    }
    public record Reply(String json) implements CustomPacketPayload {
        public static final Type<Reply> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleserverutils","machine_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Reply> CODEC=StreamCodec.ofMember((p,b)->b.writeUtf(p.json,262144),b->new Reply(b.readUtf(262144)));
        public Type<Reply> type(){return TYPE;}
    }
}
