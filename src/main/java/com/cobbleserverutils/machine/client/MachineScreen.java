package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.machine.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import java.util.function.Consumer;

/** Themed service, stock and public-odds panels; all changes are server requests. */
public final class MachineScreen extends Screen implements com.cobbleserverutils.client.NeonEditor {
    public static Consumer<MachineWire.Request> sender=r->{};
    private static final Set<String> DISMISSED=new LinkedHashSet<>();
    private boolean closed;
    private MachineWire.View view;
    private MachineWire.Row selected;
    private String query="",amount="1",weight="1",pin="",local="",selectedTemplate="";
    private boolean grouped,shared,waiting,customStats,customGroup;
    private MachineWire.PokemonDraft draft;
    private final Map<String,String> customValues=new HashMap<>();
    private final Map<String,EditBox> customFields=new HashMap<>();
    private String optionKind="",pendingAction="";
    private int optionPage;
    private String supplyCount="20",supplyCycle="NONE",templateName="";
    private boolean supplyUnlimited=true;
    private EditBox supplyField,templateField;
    private static final String[] STATS={"HP","ATK","DEF","SpA","SpD","SPE"};
    private long sentAt;
    private int x,y,w,h;
    private double uiScale=1;
    private EditBox search,count,odds,secret;
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final List<Hit> hits=new ArrayList<>();
    private final MenuHelp help=new MenuHelp();
    private record Hit(int x,int y,int w,int h,MachineWire.Row row) {}
    private MachineScreen(MachineWire.View view){super(Component.literal("Machine Service"));this.view=view;}
    public static void receive(String json) {
        MachineWire.View view=MachineWire.JSON.fromJson(json,MachineWire.View.class);
        if(DISMISSED.contains(view.session))return;
        var mc=Minecraft.getInstance();
        if (view.section.equals("GACHA_PROFILE")) {
            if (mc.screen instanceof GachaProfileScreen screen) screen.update(view);
            else mc.setScreen(new GachaProfileScreen(mc.screen, view));
            return;
        }
        if(view.section.equals("COLLECTION")){com.cobbleserverutils.client.CardGallery.accept(view);if(mc.screen instanceof CollectionScreen screen)screen.update(view);return;}
        if(view.section.equals("BANNER_SETS")){if(mc.screen instanceof BannerSetsScreen screen)screen.update(view);return;}
        if(view.section.equals("REWARD_STATS")){com.cobbleserverutils.client.RewardStatsPage.accept(view);return;}
        if(view.section.equals("GOGGLES")){com.cobbleserverutils.client.GogglesHud.accept(view);return;}
        if(view.section.equals("CONSTELLATIONS")){com.cobbleserverutils.client.ConstellationScreen.accept(view);return;}
        if(view.section.equals("SERVER_SETTINGS")&&mc.screen instanceof ItemEditorScreen screen){screen.update(view);return;}
        if(view.section.equals("SERVER_SETTINGS")||view.section.equals("ACTIVITY_LOG")){if(mc.screen instanceof ServerSettingsScreen screen)screen.update(view);return;}
        if(view.section.equals("SCHEDULE_BOARD")){if(mc.screen instanceof ScheduleScreen screen)screen.update(view);else{var screen=new ScheduleScreen(mc.screen);mc.setScreen(screen);screen.update(view);}return;}
        if(view.section.equals("EVENT_MANAGER")){if(mc.screen instanceof EventScreen screen)screen.update(view);else{var screen=new EventScreen(mc.screen);mc.setScreen(screen);screen.update(view);}return;}
        if(view.section.equals("BANNER_SIMULATION")){if(mc.screen instanceof SimulationScreen screen)screen.update(view);else{var screen=new SimulationScreen(mc.screen);mc.setScreen(screen);screen.update(view);}return;}
        if(view.section.equals("BANNER_CHECK")){com.cobbleserverutils.banner.BannerEditorHooks.acceptFacts(view);return;}
        if(view.section.equals("BANNER_FEATURED")){com.cobbleserverutils.banner.BannerEditorHooks.acceptFeatured(view);return;}
        if(view.section.equals("BANNER_ITEM")){com.cobbleserverutils.client.BannerItemEditor.acceptServerCopy(view.rows.isEmpty()?"":view.rows.getFirst().id,view.message);return;}
        if(view.section.equals("BANNER_SETTINGS")){if(mc.screen instanceof MachineBannerScreen screen)screen.update(view);else mc.setScreen(new MachineBannerScreen(view,mc.screen));return;}
        if(view.section.equals("MANAGER")){if(mc.screen instanceof MachineManagerScreen screen)screen.update(view);else mc.setScreen(new MachineManagerScreen(view,mc.screen));return;}
        if(!view.editor){if(mc.screen instanceof MachinePrizesScreen screen)screen.update(view);else mc.setScreen(new MachinePrizesScreen(view));return;}
        if(mc.screen instanceof MachineScreen screen && screen.view.session.equals(view.session)){
            screen.capture();String completed=screen.pendingAction;
            if(completed.equals("CREATE_POKEMON") && view.message.startsWith("Reward added")){screen.local="";screen.draft=null;screen.customValues.clear();}
            if(completed.equals("SAVE_TEMPLATE") && view.message.equals("Machine saved as template."))screen.local="";
            if(!screen.view.section.equals(view.section)){screen.query="";screen.selected=null;}
            if(screen.selected!=null){String selectedId=screen.selected.id;screen.selected=view.rows.stream().filter(r->r.id.equals(selectedId)).findFirst().orElse(null);}
            if(screen.local.equals("SUPPLY") && screen.selected==null)screen.local="";
            if(completed.equals("SUPPLY") && view.message.equals("Stock limit and restock schedule saved.") && screen.selected!=null){screen.supplyUnlimited=screen.selected.limit<0;screen.supplyCycle=screen.selected.restock;screen.supplyCount=""+(screen.selected.limit<0?20:screen.selected.limit);}
            screen.pendingAction="";screen.view=view;screen.icons.clear();screen.waiting=false;screen.init();
        }
        else mc.setScreen(new MachineScreen(view));
    }
    public static void dismiss(String session){DISMISSED.add(session);while(DISMISSED.size()>64)DISMISSED.remove(DISMISSED.iterator().next());}
    public static void openManager(){var request=new MachineWire.Request();request.action="MANAGER_LIST";sender.accept(request);}
    private void capture(){if(supplyField!=null)supplyCount=supplyField.getValue();if(templateField!=null)templateName=templateField.getValue();customFields.forEach((key,field)->customValues.put(key,field.getValue()));if(search!=null)query=search.getValue();if(count!=null)amount=count.getValue();if(odds!=null)weight=odds.getValue();if(secret!=null)pin=secret.getValue();}
    private void request(String action,String value,String id) {
        if(waiting)return;capture();
        var r=new MachineWire.Request();r.session=view.session;r.action=action;r.value=value;r.id=id;r.query=query;r.group=grouped;
        try{if(Set.of("PAYMENT","PAYMENT_ID","ADD_ITEM","CREATE_ITEM","QUANTITY").contains(action))r.amount=Integer.parseInt(amount);if(Set.of("WEIGHT","ADD_ITEM","ADD_POKEMON","CREATE_ITEM","CREATE_POKEMON").contains(action))r.weight=Double.parseDouble(weight);}catch(Exception ex){view.message="Enter a valid quantity and weight.";return;}
        waiting=true;pendingAction=action;sentAt=System.currentTimeMillis();sender.accept(r);
    }
    private void section(String name){capture();if(name.equals("PAYMENT"))amount=""+view.paymentCount;local="";selected=null;query="";if(search!=null)search.setValue("");request("SECTION",name,"");}
    private void button(int bx,int by,int bw,String text,Runnable action){
        var widget=addRenderableWidget(new Button(bx,by,bw,20,Component.literal(text),b->{if(!waiting)action.run();},supplier->supplier.get()){
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                MachineTheme.button(g,getX(),getY(),getWidth(),getHeight(),getMessage().getString(),!waiting,isHoveredOrFocused());
            }
        });
        help.add(widget,text,MenuHelp.describe(text));
    }
    private EditBox field(int bx,int by,int bw,String value,boolean masked){
        EditBox box=MachineTheme.field(font,bx,by,bw,18,Component.literal(masked?"PIN":"Value"));box.setMaxLength(masked?8:1024);box.setValue(value);
        if(masked)box.setFormatter((s,n)->net.minecraft.util.FormattedCharSequence.forward("*".repeat(s.length()),net.minecraft.network.chat.Style.EMPTY));
        addRenderableWidget(box);return box;
    }
    @Override protected void init() {
        clearWidgets();help.clear();hits.clear();customFields.clear();supplyField=templateField=null;search=count=odds=secret=null;
        uiScale=Math.min(1,Math.min(width/900.0,height/540.0));
        int logicalWidth=(int)(width/uiScale),logicalHeight=(int)(height/uiScale);
        w=Math.min(790,logicalWidth-20);h=Math.min(440,logicalHeight-16);x=(logicalWidth-w)/2;y=(logicalHeight-h)/2;
        button(x+w-77,y+10,65,"Close",this::onClose);if(view.op)button(x+w-184,y+10,100,"Machines",MachineScreen::openManager);
        if(view.mode.equals("UNCONFIGURED")) {
            if(!view.editor)return;
            secret=field(x+20,y+94,180,pin,true);
            button(x+20,y+130,Math.min(230,w-40),"USER MODE",()->{capture();request("SETUP","USER",pin);});
            if(view.op){button(x+20,y+158,Math.min(230,w-40),"ADMIN MODE",()->request("SETUP","ADMIN",""));button(x+20,y+186,Math.min(230,w-40),"GACHA UI ACCESS",()->request("SETUP","GACHA_UI",""));}
            return;
        }
        if(view.editor && !view.unlocked && !view.mode.equals("GACHA_UI")){secret=field(x+20,y+94,180,pin,true);button(x+20,y+124,180,"Unlock service panel",()->{capture();request("UNLOCK",pin,"");});if(view.op)button(x+20,y+153,180,"Operator recovery access",()->request("OP_UNLOCK","",""));return;}
        if(view.editor && view.mode.equals("GACHA_UI")) {
            button(x+20,y+102,220,"Open wish menu",()->request("PLAY","",""));
            if(view.op){
                button(x+20,y+162,220,"Switch to ADMIN MODE",()->request("MODE","ADMIN",""));
                secret=field(x+20,y+211,180,pin,true);
                button(x+20,y+244,220,"Switch to USER MODE",()->{capture();request("MODE","USER",pin);});
            }
            return;
        }
        if(local.equals("CUSTOM")){buildCustom();return;}
        if(local.equals("CUSTOM_OPTIONS")){buildCustomOptions();return;}
        if(local.equals("SUPPLY")){buildSupply();return;}
        if(local.equals("SAVE_TEMPLATE")){buildTemplateSave();return;}
        String[] names={"Rewards","Stock","Pokemon / PC","Payment item","Earnings","Templates","Refresh"};
        String[] sections={"LOOT","STOCK","POKEMON","PAYMENT","PROCEEDS","TEMPLATES",""};
        int tabWidth=(w-40)/(view.pokemonAvailable ? names.length : names.length-1);
        int tab=0;
        for (int i=0;i<names.length;i++) {
            String destination=sections[i];
            if (!view.pokemonAvailable && destination.equals("POKEMON")) continue;
            int left=x+16+tab++*tabWidth;
            if (!view.unlocked && i>0 && i<names.length-1) continue;
            button(left,y+43,tabWidth-4,names[i],()->{
                if (destination.isEmpty()) request("REFRESH","",""); else section(destination);
            });
        }
        if(local.equals("IMPORT_POKEMON")) {
            button(x+20,y+116,250,"Keep as an individual Pokemon",()->{grouped=false;local="";request("ADD_POKEMON","",selected.id);});
            button(x+20,y+144,250,"Group with identical species / form",()->{grouped=true;local="";request("ADD_POKEMON","",selected.id);});
            button(x+20,y+180,150,"Cancel",()->{local="";init();});return;
        }
        if(local.equals("PIN")){
            secret=field(x+20,y+104,150,pin,true);count=field(x+190,y+104,150,amount,true);
            button(x+20,y+138,150,"Save new PIN",()->{capture();request("PIN",amount,pin);local="";});button(x+190,y+138,150,"Back",()->{local="";init();});return;
        }
        if(view.section.equals("PAYMENT")) {
            count=field(x+20,y+110,90,amount,false);
            button(x+125,y+109,230,"Use held item as token",()->request("PAYMENT","",""));
            search=field(x+20,y+150,w-220,query,false);
            button(x+w-185,y+149,165,"Find item ID",()->{capture();request("SECTION","TOKENS","");});
            button(x+20,y+180,230,"Use typed ID / components",()->{capture();request("PAYMENT_ID",query,"");});
            if(view.mode.equals("USER"))button(x+20,y+210,230,"Change service PIN",()->{local="PIN";amount="";pin="";init();});return;
        }
        boolean lootPage=Set.of("MAIN","LOOT").contains(view.section);
        if(lootPage && view.unlocked){
            button(x+20,y+77,160,"Save as template",()->{capture();local="SAVE_TEMPLATE";init();});
            button(x+190,y+77,160,"Make copy",()->request("DUPLICATE","",""));
            if(view.mode.equals("ADMIN"))button(x+360,y+77,w-380,"Stock / restock",()->{if(selected==null){view.message="Select a reward first.";return;}supplyUnlimited=selected.limit<0;supplyCount=""+(selected.limit<0?20:selected.limit);supplyCycle=selected.restock;capture();local="SUPPLY";init();});
        }
        int searchY=lootPage?110:84;
        search=field(x+20,y+searchY,Math.max(100,w-220),query,false);
        button(x+w-190,y+searchY-1,80,"Search",()->{capture();request("SEARCH","","");});
        if(view.unlocked){button(x+w-104,y+searchY-1,84,"Clear",()->{query="";search.setValue("");request("SEARCH","","");});}
        if(view.section.equals("TEMPLATES")) {
            int ty=y+113;for(String template:view.templates.subList(0,Math.min(view.templates.size(),6))){button(x+20,ty,w-40,template,()->{selectedTemplate=template.substring(template.indexOf(": ")+2);shared=template.startsWith("Shared:");query=selectedTemplate;init();});ty+=24;}
            int bottom=y+h-87;
            button(x+20,bottom,130,"Save template",()->{capture();grouped=shared;request("SAVE_TEMPLATE",query,"");});
            button(x+158,bottom,130,"Load selected",()->{capture();grouped=shared;request("LOAD_TEMPLATE",query,"");});
            button(x+296,bottom,130,"Delete selected",()->{capture();grouped=shared;request("DELETE_TEMPLATE",query,"");});
            if(view.op)button(x+20,bottom+26,200,shared?"Scope: SHARED":"Scope: PRIVATE",()->{shared=!shared;capture();init();});
            button(x+w-165,y+h-30,65,"<",()->page(view.page-1));button(x+w-92,y+h-30,65,">",()->page(view.page+1));return;
        }
        int bottom=y+h-88;
        if(view.unlocked){
            if(!Set.of("STOCK","PROCEEDS","SPECIES").contains(view.section)){count=field(x+20,bottom,65,amount,false);if(!view.section.equals("TOKENS"))odds=field(x+97,bottom,65,weight,false);}
            if(local.equals("HELD_PICK")) {
                button(x+20,bottom-1,230,"Use selected held item",()->{if(selected!=null){draft.heldItem=selected.id.substring(9);customValues.put("held",draft.heldItem);local="CUSTOM";init();}});
                button(x+20,bottom+26,180,"Back to Pokemon editor",()->{local="CUSTOM";init();});
            }else if(view.section.equals("SPECIES")) {
                button(x+20,bottom-1,230,"Use selected species",()->{if(selected!=null){draft.species=selected.id;draft.form="";draft.ability="";customValues.put("species",draft.species);view.customPreview=null;local="CUSTOM";init();}});
                button(x+20,bottom+26,180,"Back to Pokemon editor",()->{local="CUSTOM";init();});
            }else if(view.section.equals("PROCEEDS")) {
                button(x+20,bottom-1,250,"Withdraw collected payments",()->request("PROCEEDS","",""));
            }else if(view.section.equals("STOCK")) {
                button(x+20,bottom-1,175,"Add from inventory",()->section("ITEMS"));
                button(x+210,bottom-1,150,"Withdraw selected",()->{if(selected!=null)request("WITHDRAW","",selected.id);});
                if(view.mode.equals("ADMIN"))button(x+20,bottom+26,230,"Find item ID / components",()->section("REGISTRY"));
            }else if(view.section.equals("TOKENS")) {
                button(x+177,bottom-1,230,"Use selected payment item",()->{if(selected!=null)request("PAYMENT_ID",selected.id.substring(9),"");});
                button(x+20,bottom+26,230,"Use typed ID / components",()->{capture();request("PAYMENT_ID",query,"");});
            }else if(view.section.equals("REGISTRY")) {
                button(x+177,bottom-1,220,"Add selected item to loot",()->{if(selected!=null)request("CREATE_ITEM",selected.id.substring(9),"");});
                button(x+20,bottom+26,260,"Add typed item ID / components",()->{capture();request("CREATE_ITEM",query,"");});
            }else if(view.section.equals("ITEMS")) {
                button(x+177,bottom-1,Math.min(175,w-200),"Transfer selected item",()->{if(selected!=null){if(selected.id.startsWith("registry:"))request("CREATE_ITEM",selected.id.substring(9),"");else request("ADD_ITEM","",selected.id);}});
                button(x+20,bottom+26,180,"Back to machine stock",()->section("STOCK"));
            }else if(view.section.equals("POKEMON") || view.section.equals("POKEMON_MEMBERS")) {
                button(x+177,bottom-1,Math.min(175,w-200),selected!=null&&selected.members.size()>1?"Choose Pokemon in group":"Transfer selected Pokemon",()->{if(selected!=null){if(selected.members.size()>1)request("EXPAND_GROUP",selected.group,"");else{local="IMPORT_POKEMON";init();}}});
                button(x+20,bottom+26,230,view.section.equals("POKEMON_MEMBERS")?"Back to all Pokemon":"Group identical: "+(view.pickerGrouped?"ON":"OFF"),()->{if(view.section.equals("POKEMON_MEMBERS"))section("POKEMON");else{capture();grouped=!view.pickerGrouped;request("PICKER_GROUPS","","");}});
                if(view.mode.equals("ADMIN"))button(x+260,bottom+26,Math.min(240,w-280),"Add custom Pokemon",this::openCustom);
            }else {
                button(x+177,bottom-1,100,"Set weight",()->{if(selected!=null)request("WEIGHT","",selected.id);});
                button(x+285,bottom-1,110,"Withdraw one",()->{if(selected!=null)request("WITHDRAW","",selected.id);});
                button(x+403,bottom-1,Math.min(100,w-425),"Remove row",()->{if(selected!=null)request("REMOVE","",selected.id);});
                if(view.mode.equals("ADMIN"))button(x+265,bottom+26,220,"Set prize quantity",()->{if(selected!=null)request("QUANTITY","",selected.id);});
                button(x+20,bottom+26,230,grouped?"Customer grouping: ON":"Customer grouping: OFF",()->{capture();grouped=!grouped;if(selected!=null && selected.pokemon)request("GROUP","",selected.id);else init();});
            }
        }else {
            button(x+20,bottom,150,view.mode.equals("GACHA_UI")?"Open wish menu":view.phase.equals("IDLE")?"Insert token / Play":"Collect reward",()->request(view.phase.equals("IDLE")?"PLAY":"COLLECT","",""));
        }
        button(x+w-165,y+h-30,65,"<",()->page(view.page-1));button(x+w-92,y+h-30,65,">",()->page(view.page+1));
    }
    private void buildSupply(){
        button(x+20,y+103,240,supplyUnlimited?"Supply: UNLIMITED":"Supply: LIMITED",()->{capture();supplyUnlimited=!supplyUnlimited;init();});
        supplyField=field(x+20,y+160,130,supplyCount,false);supplyField.setEditable(!supplyUnlimited);
        button(x+20,y+197,260,"Auto restock: "+supplyCycle,()->{capture();String[] cycles={"NONE","DAILY","WEEKLY","MONTHLY"};supplyCycle=cycles[(Arrays.asList(cycles).indexOf(supplyCycle)+1)%cycles.length];init();});
        button(x+20,y+h-48,140,"Back",()->{capture();local="";init();});
        button(x+175,y+h-48,180,"Save stock settings",()->{
            if(waiting)return;capture();var request=new MachineWire.Request();request.session=view.session;request.action="SUPPLY";request.id=selected.id;request.value=supplyCycle;
            try{request.limit=supplyUnlimited?-1:Integer.parseInt(supplyCount);}catch(Exception ex){view.message="Enter a valid stock limit.";return;}
            waiting=true;pendingAction="SUPPLY";sentAt=System.currentTimeMillis();sender.accept(request);
        });
        button(x+370,y+h-48,Math.max(130,w-390),"Restock saved limit now",()->request("RESTOCK","",selected.id));
    }
    private void buildTemplateSave(){
        templateField=field(x+20,y+104,w-40,templateName,false);
        if(view.op)button(x+20,y+146,220,shared?"Scope: SHARED":"Scope: PRIVATE",()->{capture();shared=!shared;init();});
        button(x+20,y+h-48,150,"Back",()->{capture();local="";init();});
        button(x+w-220,y+h-48,200,"Save current machine",()->{capture();grouped=shared;request("SAVE_TEMPLATE",templateName,"");});
    }
    private void openCustom(){capture();draft=new MachineWire.PokemonDraft();customValues.clear();customStats=false;customGroup=false;view.customPreview=null;local="CUSTOM";init();}
    private void customField(String key,String value,int bx,int by,int bw){var input=field(bx,by,bw,customValues.getOrDefault(key,value),false);customFields.put(key,input);String hint=key.startsWith("iv")?"Individual value for this stat. Enter -1 for random or a fixed value from 0 to 31.":key.startsWith("ev")?"Effort value for this stat: 0 to 252. The combined total across all six stats cannot exceed 510.":switch(key){case "species"->"Pokemon species ID. Browse installed species to choose one, including Pokemon added by compatible packs.";case "held"->"Optional held item ID. The Pokemon receives this item when created. Leave blank for no held item.";case "level"->"Level of the created Pokemon, from 1 to 100.";case "weight"->"Relative chance of winning this prize. Weight 2 is twice as likely as weight 1 while both rewards are available.";default->"";};help.add(input,key.toUpperCase(Locale.ROOT),hint);}
    private boolean readCustom(){
        capture();try {
            draft.species=customValues.getOrDefault("species",draft.species).trim();draft.heldItem=customValues.getOrDefault("held",draft.heldItem).trim();
            draft.level=Integer.parseInt(customValues.getOrDefault("level",""+draft.level));
            for(int i=0;i<6;i++){String iv=customValues.getOrDefault("iv"+i,""+draft.ivs[i]).trim();draft.ivs[i]=iv.isBlank()||iv.equalsIgnoreCase("random")?-1:Integer.parseInt(iv);draft.evs[i]=Integer.parseInt(customValues.getOrDefault("ev"+i,""+draft.evs[i]));}
            return true;
        }catch(Exception ex){view.message="Enter valid level, IV and EV values.";return false;}
    }
    private void customRequest(String action,String value){
        if(waiting||!readCustom())return;
        var r=new MachineWire.Request();r.session=view.session;r.action=action;r.value=value;r.pokemon=draft;r.group=customGroup;
        try{r.weight=Double.parseDouble(customValues.getOrDefault("weight","1"));}catch(Exception ex){view.message="Enter a valid reward weight.";return;}
        waiting=true;pendingAction=action;sentAt=System.currentTimeMillis();sender.accept(r);
    }
    private String show(String value,String fallback){return value.isBlank()?fallback:value;}
    private void chooseOption(String kind){if(!readCustom())return;optionKind=kind;optionPage=0;local="CUSTOM_OPTIONS";customRequest("POKEMON_OPTIONS",kind);}
    private void buildCustom(){
        button(x+20,y+43,160,"Details",()->{capture();customStats=false;init();});button(x+188,y+43,160,"IVs / EVs",()->{capture();customStats=true;init();});
        if(!customStats){
            customField("species",draft.species,x+220,y+91,w-330);
            button(x+w-100,y+90,80,"Browse",()->{capture();local="SPECIES_PICK";query="";if(search!=null)search.setValue("");request("SECTION","SPECIES","");});
            customField("level",""+draft.level,x+220,y+129,80);
            button(x+310,y+128,130,draft.shiny?"Shiny: ON":"Shiny: OFF",()->{capture();draft.shiny=!draft.shiny;init();});
            button(x+450,y+128,w-470,"Gender: "+show(draft.gender,"Any"),()->{capture();String[] genders={"","MALE","FEMALE","GENDERLESS"};draft.gender=genders[(Arrays.asList(genders).indexOf(draft.gender)+1)%genders.length];init();});
            int half=(w-250)/2;
            button(x+220,y+163,half,"Form: "+font.plainSubstrByWidth(show(draft.form,"Default"),half-40),()->chooseOption("FORM"));
            button(x+230+half,y+163,half,"Nature: "+font.plainSubstrByWidth(show(draft.nature,"Random"),half-50),()->chooseOption("NATURE"));
            button(x+220,y+194,w-240,"Ability: "+show(draft.ability,"Random"),()->chooseOption("ABILITY"));
            customField("held",draft.heldItem,x+220,y+231,w-340);
            button(x+w-110,y+230,90,"Held item",()->{capture();local="HELD_PICK";query="";request("SECTION","REGISTRY","");});
            customField("weight","1",x+220,y+269,90);
            button(x+320,y+268,w-340,customGroup?"Group matching prizes: ON":"Group matching prizes: OFF",()->{capture();customGroup=!customGroup;init();});
        }else {
            int col=(w-50)/2;
            for(int i=0;i<6;i++){
                final int stat=i;int bx=x+20+(i%2)*(col+10),by=y+99+(i/2)*52;
                customField("iv"+i,""+draft.ivs[i],bx,by,65);customField("ev"+i,""+draft.evs[i],bx+75,by,65);
                boolean random=customValues.getOrDefault("iv"+i,""+draft.ivs[i]).equals("-1");
                button(bx+150,by-1,Math.min(120,col-155),random?"Random IV":"Fixed IV",()->{capture();customValues.put("iv"+stat,random?"31":"-1");init();});
            }
            button(x+20,y+260,180,"Perfect IVs (31)",()->{capture();for(int i=0;i<6;i++)customValues.put("iv"+i,"31");init();});
            button(x+210,y+260,160,"Clear EVs",()->{capture();for(int i=0;i<6;i++)customValues.put("ev"+i,"0");init();});
        }
        button(x+20,y+h-32,160,"Cancel",()->{local="";draft=null;customValues.clear();section("POKEMON");});
        button(x+220,y+h-32,160,"Preview Pokemon",()->customRequest("PREVIEW_POKEMON",""));
        button(x+w-200,y+h-32,180,"Add Pokemon",()->customRequest("CREATE_POKEMON",""));
    }
    private void buildCustomOptions(){
        int col=(w-50)/3,start=optionPage*18;
        for(int i=start;i<Math.min(view.options.size(),start+18);i++){
            String value=view.options.get(i);int index=i-start;
            button(x+20+(index%3)*(col+5),y+80+(index/3)*27,col,show(value,"Default / random"),()->{switch(optionKind){case "FORM"-> {draft.form=value;draft.ability="";}case "NATURE"->draft.nature=value;case "ABILITY"->draft.ability=value;}local="CUSTOM";init();});
        }
        button(x+20,y+h-32,160,"Back to editor",()->{local="CUSTOM";init();});
        button(x+w-165,y+h-32,65,"<",()->{optionPage=Math.max(0,optionPage-1);init();});button(x+w-92,y+h-32,65,">",()->{if((optionPage+1)*18<view.options.size())optionPage++;init();});
    }
    private void renderCustom(GuiGraphics g,int mx,int my){
        if(customStats){
            int col=(w-50)/2;
            for(int i=0;i<6;i++){int bx=x+20+(i%2)*(col+10),by=y+99+(i/2)*52;g.drawString(font,STATS[i]+" IV",bx,by-13,NeonSkin.BODY,false);g.drawString(font,"EV",bx+75,by-13,NeonSkin.BODY,false);}
            g.drawString(font,"IV: -1=random, 0-31=fixed. EV: 0-252 each, 510 total.",x+20,y+235,NeonSkin.BODY,false);return;
        }
        g.drawString(font,"Species",x+220,y+77,NeonSkin.BODY,false);g.drawString(font,"Level (1-100)",x+220,y+115,NeonSkin.BODY,false);g.drawString(font,"Held item ID (optional)",x+220,y+217,NeonSkin.BODY,false);g.drawString(font,"Loot weight",x+220,y+255,NeonSkin.BODY,false);
        NeonSkin.card(g,x+20,y+78,180,197,NeonSkin.Tone.VIOLET);
        if(view.customPreview!=null){var preview=view.customPreview;g.drawString(font,font.plainSubstrByWidth(preview.label,164),x+28,y+87,NeonSkin.Tone.GOLD.color,false);
            try {var icon=icons.computeIfAbsent(preview.icon,data->MachineService.stack(data,minecraft.level.registryAccess()));g.pose().pushPose();g.pose().translate(x+65,y+112,0);g.pose().scale(5,5,1);try{g.renderItem(icon,0,0);}finally{g.pose().popPose();}}catch(Exception ignored){}
            int line=y+204;for(String detail:preview.detail.split(" / ")){if(line>y+260)break;g.drawString(font,font.plainSubstrByWidth(detail,164),x+28,line,NeonSkin.BODY,false);line+=12;}

        }else{g.drawString(font,"Pokemon preview",x+28,y+90,NeonSkin.Tone.GOLD.color,false);g.drawString(font,"Choose species, then",x+28,y+130,NeonSkin.BODY,false);g.drawString(font,"Preview Pokemon.",x+28,y+143,NeonSkin.BODY,false);}
        g.drawString(font,"Random values roll when saved.",x+20,y+285,NeonSkin.LABEL,false);
    }
    private void page(int page){if(waiting || page<0 || page>=view.pages)return;var r=new MachineWire.Request();r.session=view.session;r.action="PAGE";r.page=page;waiting=true;sentAt=System.currentTimeMillis();sender.accept(r);}
    @Override public void tick(){if(waiting && System.currentTimeMillis()-sentAt>8000){waiting=false;view.message="No response. Refresh or reopen the panel.";}}
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        NeonSkin.backdrop(g,width,height);g.pose().pushPose();g.pose().scale((float)uiScale,(float)uiScale,1);mx=(int)(mx/uiScale);my=(int)(my/uiScale);MachineTheme.panel(g,x,y,w,h);NeonSkin.rule(g,x+14,y+35,w-28);
        NeonSkin.title(g,font.plainSubstrByWidth((view.editor?"Machine service ":"Machine prizes ")+view.machine,(int)((view.op?w-250:w-135)/1.3f)),x+16,y+11,1.3f);
        if(view.mode.equals("UNCONFIGURED")){g.drawString(font,"First-time setup — choose how this machine operates.",x+20,y+58,NeonSkin.BODY,false);g.drawString(font,"User mode: set a 4–8 digit owner PIN",x+20,y+79,NeonSkin.BODY,false);}
        else if(view.editor&&!view.unlocked&&!view.mode.equals("GACHA_UI")){g.drawString(font,"Owner PIN required. Operators may access the service panel.",x+20,y+68,NeonSkin.BODY,false);}
        else if(view.editor && view.mode.equals("GACHA_UI")) {
            g.drawString(font,"Currently in Gacha UI Access mode.",x+20,y+67,NeonSkin.BODY,false);
            g.drawString(font,"Using the front opens the Wish Collection menu.",x+20,y+84,NeonSkin.BODY,false);
            if(view.op)g.drawString(font,"User mode: choose a new 4-8 digit service PIN",x+20,y+192,NeonSkin.BODY,false);
        }
        else if(local.equals("IMPORT_POKEMON")){g.drawString(font,"Choose how this Pokemon appears in the public reward list.",x+20,y+84,NeonSkin.BODY,false);g.drawString(font,"Grouped entries show stat ranges. The exact Pokemon is preserved.",x+20,y+99,NeonSkin.BODY,false);}
        else if(local.equals("PIN")){g.drawString(font,"Current PIN",x+20,y+87,NeonSkin.BODY,false);g.drawString(font,"New PIN (4–8 digits)",x+190,y+87,NeonSkin.BODY,false);}
        else if(!local.equals("CUSTOM") && view.section.equals("PAYMENT")) {
            g.drawString(font,"Choose the currency item by ID or copy it from your hand.",x+20,y+78,NeonSkin.BODY,false);
            g.drawString(font,"Quantity per play",x+20,y+96,NeonSkin.BODY,false);
            g.drawString(font,"Item ID / optional [components]",x+20,y+136,NeonSkin.BODY,false);
            if(!view.payment.isEmpty())try{var token=icons.computeIfAbsent(view.payment,data->MachineService.stack(data,minecraft.level.registryAccess()));g.renderItem(token,x+20,y+248);g.drawString(font,"Current token: "+token.getHoverName().getString()+" x"+view.paymentCount,x+44,y+252,NeonSkin.Tone.GOLD.color,false);}catch(Exception ignored){}
        }else if(local.equals("CUSTOM")){renderCustom(g,mx,my);}
        else if(local.equals("SUPPLY")){
            g.drawString(font,"Reward supply / "+font.plainSubstrByWidth(selected.label,w-160),x+20,y+48,NeonSkin.Tone.GOLD.color,false);
            g.drawString(font,"Stock is counted in prize bundles, not individual items.",x+20,y+78,NeonSkin.BODY,false);
            g.drawString(font,"Bundles available per restock",x+20,y+144,NeonSkin.BODY,false);
            g.drawString(font,"Daily: midnight UTC / Weekly: Monday / Monthly: first day",x+20,y+236,NeonSkin.BODY,false);
            g.drawString(font,"Current stock: "+(selected.count<0?"Unlimited":""+selected.count),x+20,y+260,NeonSkin.Tone.GOLD.color,false);
            if(selected.nextRestock>0)g.drawString(font,"Next reset: "+java.time.Instant.ofEpochMilli(selected.nextRestock),x+20,y+275,NeonSkin.BODY,false);
        }
        else if(local.equals("SAVE_TEMPLATE")){
            g.drawString(font,"Save this machine as a template",x+20,y+48,NeonSkin.Tone.GOLD.color,false);
            g.drawString(font,"Template name",x+20,y+88,NeonSkin.BODY,false);
            g.drawString(font,"Settings only. No stocked items, Pokemon, payments or PIN are copied.",x+20,y+207,NeonSkin.BODY,false);
        }
        else if(local.equals("CUSTOM_OPTIONS")){g.drawString(font,"Choose "+optionKind.toLowerCase(Locale.ROOT),x+20,y+48,NeonSkin.BODY,false);}
        else if(!view.section.equals("TEMPLATES")) {
            hits.clear();int cols=w<530?2:3;int cellw=(w-40)/cols;int rows=(view.rows.size()+cols-1)/cols;int rowh=Math.min(31,Math.max(19,(h-(Set.of("MAIN","LOOT").contains(view.section)?237:211))/Math.max(1,rows)));
            for(int i=0;i<view.rows.size();i++){
                var row=view.rows.get(i);int bx=x+20+(i%cols)*cellw,by=y+(Set.of("MAIN","LOOT").contains(view.section)?137:111)+(i/cols)*rowh;
                boolean hover=mx>=bx&&mx<bx+cellw-4&&my>=by&&my<by+rowh-2;
                NeonSkin.row(g,bx,by,cellw-4,rowh-1,selected!=null&&selected.id.equals(row.id)?NeonSkin.Tone.MINT:NeonSkin.Tone.ICE,hover||selected!=null&&selected.id.equals(row.id));
                try{if(!row.icon.isEmpty())g.renderItem(icons.computeIfAbsent(row.icon,data->MachineService.stack(data,minecraft.level.registryAccess())),bx+3,by+2);}catch(Exception ignored){}
                g.drawString(font,font.plainSubstrByWidth(row.label,cellw-31),bx+25,by+2,NeonSkin.BODY,false);
                String meta=view.section.equals("PROCEEDS")?"Stored payments: "+view.proceeds:view.section.equals("ITEMS")||view.section.equals("POKEMON")||view.section.equals("POKEMON_MEMBERS")||view.section.equals("SPECIES")||view.section.equals("REGISTRY")||view.section.equals("TOKENS")?row.detail.isEmpty()?"Available: "+row.count:row.detail:String.format(Locale.ROOT,"%.2f%% / %s",row.chance*100,row.count<0?"Unlimited":row.count+" left");
                if(rowh>22)g.drawString(font,font.plainSubstrByWidth(meta,cellw-30),bx+25,by+13,NeonSkin.LABEL,false);
                hits.add(new Hit(bx,by,cellw-4,rowh-2,row));
            }
            if(view.unlocked && !Set.of("STOCK","PROCEEDS","SPECIES").contains(view.section)){g.drawString(font,"Qty",x+20,y+h-101,NeonSkin.LABEL,false);if(!view.section.equals("TOKENS"))g.drawString(font,"Weight",x+97,y+h-101,NeonSkin.LABEL,false);}
            g.drawString(font,(view.page+1)+" / "+view.pages,x+w-225,y+h-24,NeonSkin.LABEL,false);
        }
        super.render(g,mx,my,dt);
        if(local.equals("CUSTOM") && !customStats && view.customPreview!=null && mx>=x+20&&mx<x+200&&my>=y+78&&my<y+275){var lines=new ArrayList<Component>();view.customPreview.stats.forEach((key,value)->lines.add(Component.literal(key+": "+value)));g.renderComponentTooltip(font,lines,mx,my);}
        for(var hit:hits)if(mx>=hit.x&&mx<hit.x+hit.w&&my>=hit.y&&my<hit.y+hit.h){var lines=new ArrayList<Component>();lines.add(Component.literal(hit.row.label));lines.add(Component.literal(String.format(Locale.ROOT,"Chance: %.3f%% / %s",hit.row.chance*100,hit.row.count<0?"Unlimited":hit.row.count+" left")));if(!hit.row.detail.isBlank())for(String line:hit.row.detail.split(" / "))lines.add(Component.literal(line));if(hit.row.ranges.isEmpty())hit.row.stats.forEach((k,v)->lines.add(Component.literal(k+": "+v)));else hit.row.ranges.forEach((k,v)->lines.add(Component.literal(k+": "+v)));g.renderComponentTooltip(font,lines,mx,my);break;}
        g.drawString(font,font.plainSubstrByWidth(view.message.isEmpty()?"Hover over controls for help. Select a reward before changing it.":view.message,w-240),x+18,y+h-10,view.message.isEmpty()?NeonSkin.LABEL:NeonSkin.Tone.GOLD.color,false);
        if(waiting)g.drawString(font,"Saving…",x+w-155,y+15,NeonSkin.Tone.MINT.color,false);
        if(search!=null)help.add(search,view.section.equals("PAYMENT")?"Currency item ID":"Search",view.section.equals("PAYMENT")?"Enter the currency's namespace:item_id, optionally followed by data components. Browse items to search the registry, or copy a complete item from your hand.":"Search by name or namespace:item_id. Only results in this section are shown.");
        if(count!=null)help.add(count,local.equals("PIN")?"New service PIN":view.section.equals("PAYMENT")||view.section.equals("TOKENS")?"Items charged per play":"Quantity",local.equals("PIN")?"Choose a new 4-8 digit PIN. Reopening the machine service panel requires this PIN.":view.section.equals("PAYMENT")||view.section.equals("TOKENS")?"Number of currency items a player pays for one play. Setting the token does not take items from your inventory.":Set.of("LOOT","MAIN").contains(view.section)?"Number of items in one winning prize bundle. Select a reward, enter the quantity, then use Set prize quantity. Stock limits count bundles separately.":"Number of items to transfer from your inventory to this machine.");
        if(odds!=null)help.add(odds,"Reward weight",MenuHelp.describe("Weight"));
        if(secret!=null)help.add(secret,local.equals("PIN")?"Current service PIN":"Service PIN","Enter a 4-8 digit service PIN. In player mode the service panel locks again whenever it is closed.");
        if(supplyField!=null)help.add(supplyField,"Prize bundles per refill","Maximum number of times this reward can be won after a refill. For example, 20 bundles of 5 items allows 20 wins, giving 100 items in total. Ignored for unlimited stock.");
        if(templateField!=null)help.add(templateField,"Template name","Choose a name for this reusable machine setup. Stocked resources, Pokemon, earnings and service PINs are not copied.");
        help.draw(g,font,mx,my,(int)(width/uiScale),(int)(height/uiScale));
        g.pose().popPose();
    }
    @Override public boolean mouseClicked(double mx,double my,int button) {
        mx/=uiScale;my/=uiScale;
        if(super.mouseClicked(mx,my,button))return true;
        if(button==0)for(var hit:hits)if(mx>=hit.x&&mx<hit.x+hit.w&&my>=hit.y&&my<hit.y+hit.h){com.cobbleserverutils.client.GachaOptions.click();capture();selected=hit.row;if(Set.of("LOOT","MAIN").contains(view.section))amount=""+selected.quantity;weight=""+selected.weight;if(selected.weight==0)weight="1";grouped=!selected.group.isEmpty();init();return true;}
        return false;
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){return super.mouseDragged(mx/uiScale,my/uiScale,button,dx/uiScale,dy/uiScale);}
    @Override public boolean mouseReleased(double mx,double my,int button){return super.mouseReleased(mx/uiScale,my/uiScale,button);}
    @Override public void renderBackground(GuiGraphics graphics,int mouseX,int mouseY,float partialTick) {}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void removed(){
        if(!closed){closed=true;DISMISSED.add(view.session);while(DISMISSED.size()>64)DISMISSED.remove(DISMISSED.iterator().next());
            var r=new MachineWire.Request();r.session=view.session;r.action="CLOSE";if(minecraft!=null && minecraft.getConnection()!=null)sender.accept(r);pin="";if(secret!=null)secret.setValue("");}
        super.removed();
    }
    @Override public void onClose(){minecraft.setScreen(null);}
}
