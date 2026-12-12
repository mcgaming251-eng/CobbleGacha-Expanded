package com.cobbleserverutils.machine.client;
import com.cobbleserverutils.machine.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
public final class SimulationScreen extends AdminScreenBase {
    private List<String> banners=List.of();private int selected,count=10_000,batch=1,offset;private boolean guaranteed,advanced;private String seed="";private String[] pity={"0","0","0"};private EditBox seedField;private final List<EditBox> counters=new ArrayList<>();private PullSimulation.Report report;
    public SimulationScreen(Screen parent){super("TEST BANNER ODDS",parent);}
    public static void open(){var mc=Minecraft.getInstance();var screen=new SimulationScreen(mc.screen);mc.setScreen(screen);screen.send(false);}
    public void update(MachineWire.View reply){capture();waiting=false;message=reply.message;if(!reply.options.isEmpty())banners=reply.options;if(reply.simulation!=null){report=reply.simulation;offset=0;}init();}
    private void capture(){if(seedField!=null)seed=seedField.getValue();for(int i=0;i<counters.size();i++)pity[i]=counters.get(i).getValue();}
    protected void layout(){
        selected=Math.clamp(selected,0,Math.max(0,banners.size()-1));button(812,20,120,"Back",this::onClose);
        button(26,82,45,"<","Select the previous saved banner.",()->{capture();selected=Math.floorMod(selected-1,Math.max(1,banners.size()));init();});
        button(80,82,793,banners.isEmpty()?"No saved banners loaded":banners.get(selected),"The test uses this banner's SAVED settings, including enabled tiers, weights, pity and Pokemon overrides. Save changes in the banner editor before testing.",()->{});
        button(883,82,49,">","Select the next saved banner.",()->{capture();selected=(selected+1)%Math.max(1,banners.size());init();});
        button(40,167,140,String.format(Locale.ROOT,"%,d wishes",count),"How many wishes to simulate. Click to cycle between 1,000, 10,000 and 100,000. Larger tests give steadier estimates for rare rewards.",()->{capture();count=count==1000?10_000:count==10_000?100_000:1000;init();});
        button(194,167,140,batch==1?"Single wishes":batch+" at a time","Simulate single wishes or groups of 5 or 10. Groups follow the mod's multi-pull guarantee rules, including disabled rarity tiers.",()->{capture();batch=batch==1?5:batch==5?10:1;init();});
        seedField=field(40,225,294,seed,22,"Repeatable test seed","Optional whole number. The same seed, saved banner and starting settings produce the same test sequence. Leave blank to choose a random seed.");
        seedField.setHint(net.minecraft.network.chat.Component.literal("Random"));
        button(40,270,294,advanced?"Hide starting conditions":"Starting conditions...","Optional: begin with existing pity counters or a guaranteed featured reward. Normal tests start with all counters at zero.",()->{capture();advanced=!advanced;init();});
        counters.clear();if(advanced){String[] labels={"Epic pity","Ultra pity","Legendary pity"};for(int i=0;i<3;i++)counters.add(field(40+i*102,321,90,pity[i],6,labels[i],"Number of wishes already counted toward "+labels[i].toLowerCase(Locale.ROOT)+" at the start of the test. 0 starts fresh. This does not change any player's pity."));
            button(40,357,294,"Featured guarantee: "+(guaranteed?"On":"Off"),"Start as if the player's previous featured 50/50 was lost. The next eligible featured reward follows the banner's guarantee rules.",()->{capture();guaranteed=!guaranteed;init();});
            button(40,390,294,"Reset starting conditions","Set all starting pity counters to zero and turn off the featured guarantee. No player data changes.",()->{capture();pity=new String[]{"0","0","0"};guaranteed=false;init();});}
        button(26,498,170,"Reload saved banners","Reload the server's saved banner list. Save banner editor changes before using this.",()->send(false));
        button(714,498,218,"Run test","Simulate the selected number of wishes. No wishes are spent, no prizes are given and no player data is modified.",()->send(true));
    }
    private void send(boolean run){capture();try{var r=new MachineWire.Request();r.action=run?"SIM_RUN":"SIM_OPEN";if(run){if(banners.isEmpty()){message="No banners loaded. Save a banner first, then reload the list.";return;}r.id=banners.get(selected);r.amount=count;r.limit=batch;r.query=seed.trim();r.group=guaranteed;r.counters=Arrays.stream(pity).mapToInt(Integer::parseInt).toArray();}waiting=true;sent=System.currentTimeMillis();MachineScreen.sender.accept(r);}catch(Exception e){waiting=false;message="Use whole numbers for starting pity and the optional test seed.";}}
    protected void draw(GuiGraphics g){
        card(g,26,125,322,327,"TEST SETUP");card(g,370,125,562,327,"RESULTS");
        text(g,"Test size",40,151,0xffa4c1d1,140);text(g,"Wish group size",194,151,0xffa4c1d1,140);text(g,"Test seed (optional)",40,208,0xffa4c1d1,294);
        if(advanced){String[] labels={"Epic pity","Ultra pity","Legendary pity"};for(int i=0;i<3;i++)text(g,labels[i],40+i*102,305,0xffa4c1d1,96);}
        else{text(g,"Starting pity (Epic / Ultra / Legendary)",40,311,0xffa4c1d1,294);text(g,pity[0]+" / "+pity[1]+" / "+pity[2],40,330,0xffa4c1d1,294);text(g,"Featured guarantee: "+(guaranteed?"On":"Off"),40,349,0xffa4c1d1,294);text(g,"This is a safe test: no wishes are spent",40,390,0xff8fe0c7,294);text(g,"and players receive no rewards.",40,409,0xff8fe0c7,294);}
        if(report==null){text(g,"1. Choose a saved banner above.",386,178,0xffeddaa3,530);text(g,"2. Set the number of test wishes.",386,207,0xffa4c1d1,530);text(g,"3. Click Run test to see the results here.",386,236,0xffa4c1d1,530);text(g,"Save banner editor changes before running a test.",386,286,0xffa4c1d1,530);return;}
        text(g,report.banner+" - "+String.format(Locale.ROOT,"%,d test wishes",report.completed),386,151,0xff8fe0c7,530);
        help.add(386,148,530,18,"Test details","Seed: "+report.seed+". Ending pity - Epic: "+report.endingPity[0]+", Ultra: "+report.endingPity[1]+", Legendary: "+report.endingPity[2]+". Guaranteed featured rewards: "+report.guaranteedFeatured+".");
        if(!report.valid){int y=183;text(g,"This banner needs attention before it can be tested:",386,y,0xffffb8a2,530);y+=25;for(int i=offset;i<Math.min(report.warnings.size(),offset+9);i++){text(g,report.warnings.get(i),386,y,0xffffb8a2,530);y+=22;}return;}
        int left=386;for(int i=0;i<5;i++){int yy=179+i*19;text(g,BannerTuning.TIERS[i].toUpperCase(Locale.ROOT),left,yy,0xffa4c1d1,146);text(g,String.format(Locale.ROOT,"%,d  (%.3f%%)",report.tiers[i],report.tiers[i]*100.0/Math.max(1,report.completed)),left+150,yy,0xff8fe0c7,370);}
        help.add(386,174,530,100,"Rarity results","How many test wishes awarded each rarity. Percentages are observed results, so they can differ slightly from configured odds. Pity guarantees affect these totals.");
        text(g,"Pokemon: "+report.pokemon+"   Items: "+report.items+"   Shiny: "+report.shiny,386,282,0xffa4c1d1,530);
        text(g,"Featured: "+report.featured+"   50/50 wins: "+report.wins+"   Losses: "+report.losses,386,300,0xffa4c1d1,530);
        help.add(386,280,530,32,"Pokemon and featured rewards","Shiny counts are a subset of Pokemon rewards. A 50/50 win means the normal featured check succeeded; guaranteed featured rewards are counted separately.");
        text(g,"Pity awards: Epic "+report.pity[0]+", Ultra "+report.pity[1]+", Legendary "+report.pity[2],386,318,0xffa4c1d1,530);
        help.add(386,315,530,18,"Pity awards","Number of rewards forced by each rarity's pity rule during the test. Disabled tiers do not trigger pity.");
        g.fill(386,341,916,342,0xff3e6173);text(g,"REWARDS  -  scroll here to see more",386,348,0xffeddaa3,530);
        int y=367;for(int i=offset;i<Math.min(report.rows.size(),offset+3);i++){var row=report.rows.get(i);text(g,row.label,386,y,0xffe4e7e8,300);text(g,String.format(Locale.ROOT,"%,d  /  %.3f%%",row.pulls,row.percent),700,y,0xff8fe0c7,215);y+=23;}
        help.add(386,365,530,75,"Reward results","Each row shows how often that reward won and its percentage of all test wishes. Scroll to inspect more rewards. Up to 200 entries are listed; rarity totals include every draw.");
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(x/scale<370)return false;int size=report==null?0:report.valid?report.rows.size():report.warnings.size();offset=Math.clamp(offset-(int)Math.signum(dy),0,Math.max(0,size-(report!=null&&report.valid?3:9)));return true;}
}
