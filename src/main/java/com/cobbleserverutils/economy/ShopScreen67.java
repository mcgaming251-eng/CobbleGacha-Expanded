package com.cobbleserverutils.economy;

import com.cobbleserverutils.client.CelestialKit;
import com.cobbleserverutils.client.NeonEditor;
import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.client.ScheduleSkin;
import com.cobbleserverutils.client.UiStyle36;
import net.minecraft.*;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import java.util.*;
import static com.cobbleserverutils.economy.ShopModel67.*;

public final class ShopScreen67 extends net.minecraft.client.gui.screens.Screen implements NeonEditor {
    /** Offer, Prism, Auto Shop and quest reward editing use the editor kit; the players' exchange uses the celestial one. */
    public boolean neon(){return state.mode.equals("EDIT")||autoManagement||settings||questRewardSave!=null;}
    private boolean celestial(){return UiStyle36.modern()&&!neon();}
    /** Pages laid out for 900 pixels sit in the middle of a wider exchange. */
    private int shift(){return (w-900)/2;}
    public static void refreshWishMode(){if(net.minecraft.client.Minecraft.getInstance().screen instanceof ShopScreen67 s)ShopClient67.open(s.state.mode.equals("EDIT"));}
    java.util.function.Consumer<Offer> questRewardSave;
    State state;final net.minecraft.client.gui.screens.Screen previous;String exchange="WISHLIGHT";WishKind27 conversionKind=WishKind27.GACHA;int page,conversionAmount=1;Offer editing,details;
    int w=900;final int h=600;double scale,ox,oy;boolean waiting,settings,autoManagement,confirmReset,draggingDaySlider;AutoShopSettings autoDraft;long revealStart,stateReceivedNanos=System.nanoTime();
    private boolean wideShop(){return UiStyle36.modern()&&state.mode.equals("SHOP")&&questRewardSave==null;}
    private int offerWidth(){return wideShop()?ShopLayout37.offerWidth(w):280;}
    private int offerX(int index){return wideShop()?ShopLayout37.offerX(w,index):24+(index%3)*288;}
    final Map<String,net.minecraft.client.gui.components.EditBox> fields=new LinkedHashMap<>();final ShopPreview69 previews=new ShopPreview69();String choosing;List<String> choices=List.of();
    ShopScreen67(State state,net.minecraft.client.gui.screens.Screen previous){super(net.minecraft.network.chat.Component.literal("Wish Exchange"));this.state=state;this.previous=previous;this.autoDraft=copyAuto(state.autoShop);this.stateReceivedNanos=System.nanoTime();}
    public static void editQuestReward(Offer reward,java.util.function.Consumer<Offer> save){
        State state=new State();state.mode="EDIT";state.admin=true;
        ShopScreen67 screen=new ShopScreen67(state,net.minecraft.client.Minecraft.getInstance().screen);
        screen.questRewardSave=save;screen.editing=reward==null?new Offer():Economy67.JSON.fromJson(Economy67.JSON.toJson(reward),Offer.class);
        screen.editing.id="quest_reward";screen.editing.price=1;
        net.minecraft.client.Minecraft.getInstance().setScreen(screen);
    }
    private void buildQuestReward(){
        input("Reward name",editing.name,40,148,512);
        action(40,201,512,26,"SELECT "+editing.kind+"...",()->{if(capture())ShopPicker68.open(this);});
        input("Quantity",String.valueOf(editing.quantity),40,263,245);
        if(editing.kind.equals("POKEMON"))input("Pokemon level",String.valueOf(editing.level),300,263,252);
        if (state.pokemonAvailable) action(40,324,512,28,"REWARD: "+editing.kind+" / CHANGE",()->{if(capture()){editing.kind=editing.kind.equals("ITEM")?"POKEMON":"ITEM";editing.value=editing.kind.equals("ITEM")?"minecraft:diamond":"cobblemon:eevee";editing.name="";editing.quantity=1;init();}});
        if(editing.kind.equals("POKEMON")){
            action(40,383,245,28,editing.shiny?"APPEARANCE: SHINY":"APPEARANCE: NORMAL",()->{if(capture()){editing.shiny=!editing.shiny;init();}});
            action(300,383,252,28,"POKEMON EDITOR",()->{if(capture()){settings=true;init();}});
        }
        action(40,530,240,28,"USE THIS QUEST REWARD",()->{if(capture())try{ShopModel67.validate(editing);questRewardSave.accept(Economy67.JSON.fromJson(Economy67.JSON.toJson(editing),Offer.class));minecraft.setScreen(previous);}catch(Exception ex){state.message=ex.getMessage();}});
        action(302,530,130,28,"CANCEL",()->minecraft.setScreen(previous));
    }
    void update(State next){state=next;stateReceivedNanos=System.nanoTime();waiting=false;previews.clear();if(autoManagement){autoDraft=copyAuto(next.autoShop);confirmReset=false;}if(editing!=null&&next.message.equals("Offer saved")){String id=editing.id;next.offers.stream().filter(o->o.id.equals(id)).findFirst().ifPresent(o->editing=Economy67.JSON.fromJson(Economy67.JSON.toJson(o),Offer.class));}if(next.purchase!=null){editing=null;details=null;settings=false;autoManagement=false;revealStart=System.nanoTime();}init();}
    private void send(String action,String id,Offer offer){if(waiting)return;Request r=new Request();r.action=action;r.id=id;r.offer=offer;r.nonce=state.nonce;waiting=true;ClientPlayNetworking.send(new ShopRequest67(Economy67.JSON.toJson(r)));}
    private void sendAuto(String action){if(waiting)return;Request r=new Request();r.action=action;r.nonce=state.nonce;r.autoShop=copyAuto(autoDraft);waiting=true;ClientPlayNetworking.send(new ShopRequest67(Economy67.JSON.toJson(r)));}
    /** Asks the server for the Potential Prism settings, or changes them; the answer opens the item editor. */
    public static void prism(String action,String nonce,PotentialPrismSettings settings){Request r=new Request();r.action=action;r.nonce=nonce;r.prismSettings=settings==null?null:copyPrism(settings);ClientPlayNetworking.send(new ShopRequest67(Economy67.JSON.toJson(r)));}
    private static AutoShopSettings copyAuto(AutoShopSettings in){return ShopDefaults86.copySettings(in);}
    private static PotentialPrismSettings copyPrism(PotentialPrismSettings in){return PotentialPrismRules25.copySettings(in);}
    public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int mouseX,int mouseY,float delta){}
    public boolean isPauseScreen(){return false;}
    public void onClose(){if(state.purchase!=null){state.purchase=null;init();return;}if(choosing!=null){choosing=null;init();return;}if(settings){if(captureSettings()){settings=false;init();}return;}if(autoManagement&&wishManagement){wishManagement=false;autoDraft=copyAuto(state.autoShop);init();return;}if(autoManagement){autoManagement=false;confirmReset=false;autoDraft=copyAuto(state.autoShop);init();return;}if(details!=null){details=null;init();return;}if(questRewardSave!=null){minecraft.setScreen(previous);return;}if(editing!=null){editing=null;init();return;}minecraft.setScreen(previous);if(previous instanceof com.cobbleserverutils.GachaScreen)ClientPlayNetworking.send(new com.cobbleserverutils.OpenGachaC2S());}
    protected void init(){
        if(state.mode.equals("PRISM_ADMIN")){com.cobbleserverutils.machine.client.ItemEditorScreen.accept(state,previous);return;}
        clearWidgets();fields.clear();w=900;scale=Math.min(width/900d,height/600d);if(wideShop()){scale=height/600d;w=ShopLayout37.canvasWidth(width,height);}ox=(width-w*scale)/2;oy=(height-h*scale)/2;
        if(state.purchase!=null){action(350+shift(),548,200,26,"CONTINUE",()->{state.purchase=null;init();});return;}
        if(celestial())action(w-ShopLayout37.MARGIN-62,27,62,25,"CLOSE",this::onClose);else action(w-78,16,58,22,"CLOSE",this::onClose);
        if(state.mode.equals("IV")){PotentialPrismSettings cfg=copyPrism(state.prismSettings);for(int i=0;i<state.party.size();i++){PartyEntry p=state.party.get(i);int x=44+(i%3)*274,y=120+(i/3)*170;String label="UPGRADE "+cfg.statsPerUse+" IV"+(cfg.statsPerUse==1?"":"S")+" TO "+cfg.targetIv;Action a=action(x+10,y+119,244,26,label,()->send("IV",p.uuid,null));a.active=cfg.enabled&&state.prismUsesRemaining!=0&&!eligible(p.ivs,cfg.targetIv).isEmpty();}return;}
        if(settings){buildSettings();return;}
        if(autoManagement){buildAutoManagement();return;}
        if(details!=null){boolean available=offerAvailable(details);String buyLabel=!available?(details.rotatingLimited?"EXPIRED":"PURCHASE LIMIT REACHED"):"BUY / "+details.price+" "+currencyShort(details.currency);Action buy=action(270+shift(),532,260,28,buyLabel,()->send("BUY",details.id,null));if(available)buy.price("Buy",currencyIcon(details.currency),details.price,balance(details)>=details.price);buy.active=available&&balance(details)>=details.price;action(548+shift(),532,100,28,"BACK",()->{details=null;init();});return;}
        if(questRewardSave!=null){buildQuestReward();return;}
        boolean wide=wideShop();int tabW=wide?ShopLayout37.tabWidth(w):185,tabGap=wide?ShopLayout37.GAP:10,tabX=wide?ShopLayout37.MARGIN:24,tabY=wide?ShopLayout37.TAB_Y:76,tabH=wide?28:26;
        action(tabX,tabY,tabW,tabH,"WISHLIGHT EXCHANGE",()->{exchange="WISHLIGHT";page=0;editing=null;init();}).tab(CelestialKit.Tone.ICE,exchange.equals("WISHLIGHT")).icon(2);
        action(tabX+tabW+tabGap,tabY,tabW,tabH,"WISHPRISM EXCHANGE",()->{exchange="WISHPRISM";page=0;editing=null;init();}).tab(CelestialKit.Tone.VIOLET,exchange.equals("WISHPRISM")).icon(3);
        if(state.mode.equals("EDIT")){
            action(505,76,205,26,"AUTO SHOP MANAGEMENT",()->{autoManagement=true;wishManagement=false;confirmReset=false;autoDraft=copyAuto(state.autoShop);init();});
            action(726,76,150,26,"+ NEW OFFER",()->{editing=new Offer();editing.currency=exchange;init();});
        }
        if(editing!=null){buildForm();return;}
        if(!state.mode.equals("EDIT")){
            action(wide?tabX+2*(tabW+tabGap):414,tabY,tabW,tabH,"WISHSTONE CONVERTER",()->{exchange="CONVERT";page=0;init();}).tab(CelestialKit.Tone.GOLD,exchange.equals("CONVERT")).icon(0);
            if(exchange.equals("CONVERT")){buildConversion();return;}
        }
        List<Offer> list=list();int pages=Math.max(1,(list.size()+5)/6);page=Math.max(0,Math.min(page,pages-1));
        for(int i=0;i<6&&page*6+i<list.size();i++){Offer o=list.get(page*6+i);int x=offerX(i),y=wide?ShopLayout37.offerY(i):118+(i/3)*214;
            Action open=action(x+12,y+(wide?ShopLayout37.OFFER_H-38:178),offerWidth()-24,wide?26:24,state.mode.equals("EDIT")?"EDIT OFFER":"VIEW / "+o.price+" "+currencyShort(o.currency),()->{if(state.mode.equals("EDIT")){editing=Economy67.JSON.fromJson(Economy67.JSON.toJson(o),Offer.class);}else details=o;init();}).tone(exchange.equals("WISHPRISM")?CelestialKit.Tone.VIOLET:CelestialKit.Tone.ICE);
            if(!state.mode.equals("EDIT"))open.price("",currencyIcon(o.currency),o.price,balance(o)>=o.price);
        }
        if(wide){
            action(ShopLayout37.MARGIN,540,78,25,"< PREVIOUS",()->{page--;init();}).active=page>0;
            action(w-ShopLayout37.MARGIN-78,540,78,25,"NEXT >",()->{page++;init();}).active=page+1<pages;
        }else{
            action(24,566,42,22,"<",()->{page--;init();}).active=page>0;
            action(w-66,566,42,22,">",()->{page++;init();}).active=page+1<pages;
        }
    }
    private long conversionBank(){return state.wishBanks.getOrDefault(conversionKind.name(),conversionKind==WishKind27.GACHA?state.bankedWishes:0L);}
    private long conversionLimit(){return Math.max(0,Math.min(10000,Math.min(state.wishstone/Wishstone17.RATE,Wishstone17.LIMIT-conversionBank())));}
    private void buildConversion(){
        int s=shift();
        if(state.regularWishOnly)conversionKind=WishKind27.GACHA;
        action(230+s,185,440,26,conversionKind.label+(state.regularWishOnly?"":" / CHANGE"),()->{conversionKind=WishKind27.values()[(conversionKind.ordinal()+1)%4];conversionAmount=1;init();}).active=!state.regularWishOnly;
        long max=conversionLimit();conversionAmount=(int)Math.max(1,Math.min(conversionAmount,max));
        action(256+s,414,54,25,"-10",()->{conversionAmount=Math.max(1,conversionAmount-10);init();}).active=conversionAmount>1;
        action(320+s,414,54,25,"-",()->{conversionAmount--;init();}).active=conversionAmount>1;
        action(384+s,414,54,25,"+",()->{conversionAmount++;init();}).active=conversionAmount<max;
        action(448+s,414,54,25,"+10",()->{conversionAmount=(int)Math.min(max,conversionAmount+10);init();}).active=conversionAmount<max;
        action(512+s,414,132,25,"MAX: "+max,()->{conversionAmount=(int)max;init();}).active=max>0;
        action(285+s,491,330,27,"CONVERT / "+((long)conversionAmount*160)+" WISHSTONE",()->{
            if(waiting)return;Request request=new Request();request.action="CONVERT";request.wishType=conversionKind.name();request.amount=conversionAmount;request.nonce=state.nonce;waiting=true;
            ClientPlayNetworking.send(new ShopRequest67(Economy67.JSON.toJson(request)));
        }).tone(CelestialKit.Tone.GOLD).price("Convert",0,(long)conversionAmount*160,state.wishstone>=(long)conversionAmount*160).active=max>=conversionAmount;
    }
    private long balance(Offer o){return o.currency.equals("WISHLIGHT")?state.wishlight:state.wishprism;}
    private List<Offer> list(){return state.offers.stream().filter(o->o.currency.equals(exchange)).toList();}
    private String currencyShort(String c){return c.equals("WISHLIGHT")?"Wishlight":"Wishprism";}
    private static int currencyIcon(String currency){return currency.equals("WISHLIGHT")?2:3;}
    private long serverNow(){return state.serverEpochMs<=0?System.currentTimeMillis():state.serverEpochMs+Math.max(0,(System.nanoTime()-stateReceivedNanos)/1_000_000L);}
    private long timeLeft(long end){return Math.max(0,end-serverNow());}
    private boolean offerAvailable(Offer o){if(o==null)return false;if(o.remaining==0)return false;return !o.rotatingLimited||timeLeft(o.endsAtEpochMs)>0;}
    private String duration(long ms){long s=Math.max(0,ms/1000),d=s/86400;s%=86400;long h=s/3600;s%=3600;long m=s/60,sec=s%60;return d>0?d+"d "+String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",h,m,sec):String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",h,m,sec);}
    private String status(Offer o){
        if(o.rotatingLimited)return timeLeft(o.endsAtEpochMs)<=0?"LIMITED \u2022 EXPIRED":"ENDS IN "+duration(timeLeft(o.endsAtEpochMs));
        if(o.wishOffer&&o.remaining>=0)return state.autoShop.wishCycle+" / "+o.remaining+" LEFT";
        if(o.weeklyLimit>0)return "WEEKLY \u2022 "+Math.max(0,o.remaining)+" / "+o.weeklyLimit+" LEFT";
        if(o.builtin)return "NO LIMIT";
        return "";
    }
    private void buildForm(){
        input("Offer ID",editing.id,40,148,242);input("Display name",editing.name,302,148,250);
        action(40,201,512,26,"SELECT "+editing.kind+"...",()->{if(capture())ShopPicker68.open(this);});
        input("Price",String.valueOf(editing.price),40,263,155);input("Quantity",String.valueOf(editing.quantity),215,263,155);if(editing.kind.equals("POKEMON"))input("Pokemon level",String.valueOf(editing.level),390,263,162);
        if (state.pokemonAvailable) action(40,324,245,28,"REWARD: "+editing.kind,()->{if(capture()){editing.kind=editing.kind.equals("ITEM")?"POKEMON":"ITEM";editing.value=editing.kind.equals("ITEM")?"minecraft:diamond":"cobblemon:eevee";editing.quantity=1;init();}});
        action(300,324,252,28,"PAY WITH: "+editing.currency,()->{if(capture()){editing.currency=editing.currency.equals("WISHLIGHT")?"WISHPRISM":"WISHLIGHT";init();}});
        if(editing.kind.equals("POKEMON")){
            action(40,383,245,28,editing.shiny?"APPEARANCE: SHINY":"APPEARANCE: NORMAL",()->{if(capture()){editing.shiny=!editing.shiny;init();}});
            action(300,383,252,28,"POKEMON EDITOR",()->{if(capture()){settings=true;init();}});
        }
        action(40,530,145,28,"SAVE OFFER",()->{if(capture())send("SAVE",editing.id,editing);});
        action(200,530,110,28,"DELETE",()->{send("DELETE",editing.id,null);editing=null;});
        action(326,530,110,28,"BACK",()->{editing=null;init();});
    }
    private boolean wishManagement;
    private String wishRulesCurrency="WISHLIGHT";

    private void buildWishManagement(){
        action(140,158,275,27,"WISH REFRESH: "+autoDraft.wishCycle,()->{
            if(captureWishRules()){
                autoDraft.wishCycle=autoDraft.wishCycle.equals("WEEKLY")?"MONTHLY":"WEEKLY";
                init();
            }
        });
        action(435,158,325,27,autoDraft.wishCycle.equals("MONTHLY")?"FIRST OF MONTH / 00:00 UTC":dayName(WishShopLimits.weekday(autoDraft))+" / 00:00 UTC",()->{
            if(captureWishRules()){
                autoDraft.wishResetDay=WishShopLimits.weekday(autoDraft)%7+1;
                init();
            }
        }).active=autoDraft.wishCycle.equals("WEEKLY");
        input("Wishlight shared budget",String.valueOf(autoDraft.wishlightBudget),140,216,275);
        input("Wishprism shared budget",String.valueOf(autoDraft.wishprismBudget),435,216,325);
        action(140,268,275,26,"EDITING "+currencyShort(wishRulesCurrency),()->{
            if(captureWishRules()){
                wishRulesCurrency=wishRulesCurrency.equals("WISHLIGHT")?"WISHPRISM":"WISHLIGHT";
                init();
            }
        });
        for(WishKind27 kind:WishKind27.values()){
            var rule=WishShopLimits.setting(autoDraft,wishRulesCurrency,kind);
            int y=330+kind.ordinal()*45;
            input(kind.label+" price",String.valueOf(rule.price),305,y,130);
            input(kind.label+" cap",String.valueOf(rule.limit),455,y,130);
            action(605,y,155,23,rule.enabled?"ENABLED":"DISABLED",()->{
                if(captureWishRules()){
                    var saved=WishShopLimits.setting(autoDraft,wishRulesCurrency,kind);
                    saved.enabled=!saved.enabled;
                    init();
                }
            });
        }
        action(500,534,150,30,"SAVE SETTINGS",()->{if(captureWishRules())sendAuto("AUTO_SAVE");});
        action(666,534,114,30,"BACK",()->{if(captureWishRules()){wishManagement=false;init();}});
    }

    private boolean captureWishRules(){
        try{
            var draft=copyAuto(autoDraft);
            draft.wishlightBudget=Integer.parseInt(text("Wishlight shared budget"));
            draft.wishprismBudget=Integer.parseInt(text("Wishprism shared budget"));
            for(WishKind27 kind:WishKind27.values()){
                var rule=WishShopLimits.setting(draft,wishRulesCurrency,kind);
                rule.price=Integer.parseInt(text(kind.label+" price"));
                rule.limit=Integer.parseInt(text(kind.label+" cap"));
                draft.wishOffers.put(WishShopLimits.id(wishRulesCurrency,kind),rule);
            }
            WishShopLimits.validate(draft);
            autoDraft=draft;
            return true;
        }catch(IllegalArgumentException e){
            state.message="Enter a price of 1-1,000,000 and a budget or cap of 0-1,000,000.";
            return false;
        }
    }

    private void buildAutoManagement(){
        if(wishManagement){buildWishManagement();return;}
        action(515,462,245,28,"WISH PURCHASE RULES",()->{
            if(captureAutoPrice()){wishManagement=true;confirmReset=false;init();}
        });
        if (state.pokemonAvailable) {
            action(140,150,620,28,autoDraft.bannerPokemonEnabled?"AUTO BANNER POKEMON: ENABLED":"AUTO BANNER POKEMON: DISABLED",()->{if(captureAutoPrice()){autoDraft.bannerPokemonEnabled=!autoDraft.bannerPokemonEnabled;confirmReset=false;init();}});
            action(140,198,620,28,autoDraft.bannerPokemonMaxIvs?"BANNER POKEMON IVS: MAX (31)":"BANNER POKEMON IVS: RANDOM",()->{if(captureAutoPrice()){autoDraft.bannerPokemonMaxIvs=!autoDraft.bannerPokemonMaxIvs;confirmReset=false;init();}});
            action(140,246,620,28,autoDraft.bannerPokemonShiny?"BANNER POKEMON: ALWAYS SHINY":"BANNER POKEMON: NORMAL SHINY RULE",()->{if(captureAutoPrice()){autoDraft.bannerPokemonShiny=!autoDraft.bannerPokemonShiny;confirmReset=false;init();}});
            input("Banner Pokemon Wishprism price",String.valueOf(autoDraft.bannerPokemonPrice),140,320,405);
            action(565,320,195,23,"APPLY POKEMON PRICE",()->{if(captureAutoPrice()){confirmReset=false;init();}});
        }
        action(140,462,360,28,confirmReset?"CONFIRM RESET FOR EVERYONE":"RESET EVERYONE'S BUY LIMITS",()->{if(confirmReset){if(captureAutoPrice())sendAuto("RESET_LIMITS");}else{confirmReset=true;init();}});
        action(500,534,150,30,"SAVE SETTINGS",()->{if(captureAutoPrice())sendAuto("AUTO_SAVE");});
        action(666,534,114,30,"BACK",()->{autoManagement=false;confirmReset=false;autoDraft=copyAuto(state.autoShop);init();});
    }
    private boolean captureAutoPrice(){if(!state.pokemonAvailable)return true;try{String v=text("Banner Pokemon Wishprism price");int price=Integer.parseInt(v);if(price<1||price>1_000_000)throw new IllegalArgumentException();autoDraft.bannerPokemonPrice=price;return true;}catch(Exception e){state.message="Banner Pokemon price must be a whole number from 1 to 1,000,000 Wishprism.";return false;}}
    private static String dayName(int day){return switch(day){case 1->"MONDAY";case 2->"TUESDAY";case 3->"WEDNESDAY";case 4->"THURSDAY";case 5->"FRIDAY";case 6->"SATURDAY";default->"SUNDAY";};}
    private void setSliderDay(double localX){double x0=166,x1=734;int d=1+(int)Math.round(Math.max(0,Math.min(1,(localX-x0)/(x1-x0)))*6);autoDraft.weeklyResetDay=Math.max(1,Math.min(7,d));confirmReset=false;}

    private void choose(String kind){if(!captureSettings())return;try{
        List<String> values=new ArrayList<>();values.add("");
        var species=com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByIdentifier(net.minecraft.resources.ResourceLocation.parse(editing.value));if(species==null)species=com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByName(editing.value.substring(editing.value.indexOf(':')+1));if(species!=null)for(var f:species.getForms())values.add(f.getName());
        choosing=kind;choices=values.stream().distinct().toList();init();
    }catch(Exception e){state.message="Choose a valid Pokemon first.";}}
    private void buildSettings(){
        if(choosing!=null){for(int i=0;i<choices.size();i++){String value=choices.get(i);action(40+(i%3)*276,130+(i/3)*34,260,26,value.isBlank()?"DEFAULT / RANDOMISED":value,()->{switch(choosing){case "Form"->editing.form=value;case "Nature"->editing.nature=value;case "Ability"->editing.ability=value;}choosing=null;previews.clear();init();});}action(700,540,160,28,"BACK",()->{choosing=null;init();});return;}

        action(330,94,532,28,"DELIVERY: "+(editing.statMode.equals("EXACT")?"EXACT POKEMON":"RANDOMISED STATS"),()->{if(captureSettings()){editing.statMode=editing.statMode.equals("EXACT")?"RANDOM":"EXACT";if(editing.statMode.equals("EXACT")){for(int i=0;i<6;i++)if(editing.ivs[i]<0)editing.ivs[i]=16;if(editing.nature.isBlank())editing.nature="hardy";}init();}});
        input("Form (blank = default)",editing.form,330,155,177);
        action(514,155,71,23,"SELECT",()->choose("Form"));
        selector(605,155,"NATURE",editing.nature,"NATURE");selector(330,208,"ABILITY",editing.ability,"ABILITY");selector(605,208,"HELD ITEM",editing.heldItem,"ITEM");
        action(330,253,255,26,"GENDER: "+(editing.gender.isBlank()?"RANDOMISED":editing.gender),()->{if(captureSettings()){String[] choices={"","MALE","FEMALE","GENDERLESS"};editing.gender=choices[(Arrays.asList(choices).indexOf(editing.gender)+1)%choices.length];init();}});
        action(605,253,257,26,editing.shiny?"APPEARANCE: SHINY":"APPEARANCE: NORMAL",()->{if(captureSettings()){editing.shiny=!editing.shiny;init();}});
        for(int i=0;i<6;i++){final int idx=i;int x=330+(i%2)*275,y=318+(i/2)*60;input(ShopPokemon69.LABELS[i]+" IV",editing.ivs[i]<0?"Randomised":String.valueOf(editing.ivs[i]),x,y,155);action(x+165,y,92,22,editing.ivs[i]<0?"RND ON":"RND OFF",()->{if(captureSettings()){editing.ivs[idx]=editing.ivs[idx]<0?16:-1;if(editing.ivs[idx]<0)editing.statMode="RANDOM";init();}});}
        action(40,540,130,28,"RESET SETTINGS",()->{editing.form="";editing.nature="";editing.ability="";editing.gender="";editing.heldItem="";editing.statMode="RANDOM";Arrays.fill(editing.ivs,-1);init();});
        action(712,540,150,28,"DONE",()->{if(captureSettings()){settings=false;init();}});
    }
    private void selector(int x,int y,String label,String selected,String kind){
        action(x,y,174,23,font.plainSubstrByWidth(value(selected,kind.equals("ITEM")?"NONE":"RANDOM / DEFAULT"),158),()->{if(captureSettings())ShopSettingsPicker70.open(this,kind);});
        action(x+180,y,77,23,"SELECT",()->{if(captureSettings())ShopSettingsPicker70.open(this,kind);});
    }
    private boolean captureSettings(){try{
        editing.form=text("Form (blank = default)");editing.previewStats=null;
        int[] next=new int[6];for(int i=0;i<6;i++){String v=text(ShopPokemon69.LABELS[i]+" IV");next[i]=v.equalsIgnoreCase("Randomised")?-1:Integer.parseInt(v);if(next[i]<-1||next[i]>31)throw new IllegalArgumentException();}
        editing.ivs=next;if(editing.statMode.equals("EXACT"))for(int i=0;i<6;i++)if(editing.ivs[i]<0)editing.ivs[i]=16;
        previews.clear();return true;
    }catch(Exception e){state.message="IVs must be 0-31 or Randomised.";return false;}}
    private String text(String key){return fields.get(key).getValue().trim();}
    private boolean capture(){try{if(questRewardSave!=null){editing.id="quest_reward";editing.price=1;editing.name=text("Reward name");editing.quantity=Integer.parseInt(text("Quantity"));if(editing.kind.equals("POKEMON"))editing.level=Integer.parseInt(text("Pokemon level"));previews.clear();return true;}editing.id=text("Offer ID");editing.name=text("Display name");editing.price=Integer.parseInt(text("Price"));editing.quantity=Integer.parseInt(text("Quantity"));if(editing.kind.equals("POKEMON"))editing.level=Integer.parseInt(text("Pokemon level"));previews.clear();return true;}catch(Exception e){state.message=questRewardSave!=null?"Quantity and level must be whole numbers.":"Price, quantity and level must be whole numbers.";return false;}}
    private void input(String label,String value,int x,int y,int width){net.minecraft.client.gui.components.EditBox f=NeonSkin.field(font,x,y,width,23,net.minecraft.network.chat.Component.literal(label));f.setMaxLength(120);f.setValue(value);fields.put(label,f);addRenderableWidget(f);}
    private Action action(int x,int y,int width,int height,String label,Runnable run){return addRenderableWidget(new Action(x,y,width,height,label,run));}
    private final class Action extends net.minecraft.client.gui.components.Button {
        final int x,y,w,h;final String label;float hover;private CelestialKit.Tone tone=CelestialKit.Tone.ICE;private boolean tab,chosen;
        /** The currency drawn beside the label or the price, or -1, and the price that replaces the label. */
        private int icon=-1;private String verb,amount;private boolean affordable=true;
        Action tone(CelestialKit.Tone value){tone=value;return this;}
        Action icon(int value){icon=value;return this;}
        Action price(String value,int currency,long cost,boolean enough){verb=value;icon=currency;amount=number(cost);affordable=enough;return this;}
        private void celestialLabel(net.minecraft.client.gui.GuiGraphics g){
            int size=Math.min(18,h-8);
            if(tab){
                String text=ScheduleSkin.display(label);float k=Math.min(1.1f,(w-size-26)/(float)Math.max(1,CelestialKit.width(text)));
                float wide=CelestialKit.width(text)*k,left=x+(w-wide-size-6)/2f;
                CurrencyTextures18.draw(g,icon,Math.round(left),y+(h-size)/2,size);
                CelestialKit.label(g,text,left+size+6,y+(h-8*k)/2f,k,active?tone.color:CelestialKit.OFF);return;
            }
            int lead=verb.isEmpty()?0:font.width(verb)+7,left=x+(w-lead-size-5-font.width(amount))/2,ty=y+(h-7)/2;
            if(lead>0)g.drawString(font,verb,left,ty,active?CelestialKit.BODY:CelestialKit.OFF,active);
            CurrencyTextures18.draw(g,icon,left+lead,y+(h-size)/2,size);
            g.drawString(font,amount,left+lead+size+5,ty,!affordable?CelestialKit.Tone.BRONZE.color:active?CelestialKit.BODY:CelestialKit.OFF,true);
        }
        Action tab(CelestialKit.Tone value,boolean selected){tone=value;tab=true;chosen=selected;return this;}
        Action(int x,int y,int w,int h,String label,Runnable run){super(x,y,w,h,net.minecraft.network.chat.Component.literal(label),b->{if(!waiting)run.run();},DEFAULT_NARRATION);this.x=x;this.y=y;this.w=w;this.h=h;this.label=label;}
        public void renderWidget(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){hover+=(mx>=x&&mx<x+w&&my>=y&&my<y+h?1-hover:-hover)*.25f;
            if(celestial()){
                boolean over=mx>=x&&mx<x+w&&my>=y&&my<y+h||isFocused();
                boolean own=icon>=0;
                if(tab)CelestialKit.tab(g,x,y,w,h,own?"":ScheduleSkin.display(label),tone,active,chosen,over);else CelestialKit.button(g,x,y,w,h,own?"":label,tone,active,over);
                if(own)celestialLabel(g);
                return;
            }
            if(tab&&chosen&&neon()){NeonSkin.button(g,x,y,w,h,"> "+label,active,hover>.1);return;}
            int accent=label.contains("WISHPRISM")?0xffbb9ae2:label.contains("RANDOM")||label.contains("RND ON")?0xff75cfb3:label.contains("EXACT")?0xffe3c983:0xff8399bb;
            com.cobbleserverutils.client.EditorSkin43.widget(g,x,y,w,h,label,accent,active,hover>.1);}
    }
    public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
        if(neon())NeonSkin.backdrop(g,width,height);else if(celestial())CelestialKit.backdrop(g,width,height);else g.fillGradient(0,0,width,height,0xff0b1327,0xff243951);var pose=g.pose();pose.pushPose();pose.translate(ox,oy,0);pose.scale((float)scale,(float)scale,1);
        try{
            double themeTime=System.nanoTime()*1e-9;boolean premium=exchange.equals("WISHPRISM");
            if(celestial())celestialHeader(g);
            else{
            if(!neon())ShopTheme72.background(g,premium,themeTime,w);
            header(g,questRewardSave!=null&&!settings?"QUEST REWARD EDITOR":state.mode.equals("IV")?"POTENTIAL PRISM":autoManagement?"AUTO SHOP MANAGEMENT":settings?"POKEMON SETTINGS":state.mode.equals("EDIT")?"WISH EXCHANGE / EDITOR":exchange.equals("CONVERT")?"WISHSTONE CONVERTER":"WISH EXCHANGE",24,24,0xfff2d991);
            if(state.mode.equals("SHOP")&&editing==null&&!settings&&choosing==null&&details==null&&state.purchase==null){title(g,"Gacha Wishes "+state.wishes+"  (bank "+state.bankedWishes+")",24,43,0xffbacde5);
            if(!exchange.equals("CONVERT")&&state.wishResetAtEpochMs>0)title(g,"WISHES / "+state.autoShop.wishCycle+" RESET  "+duration(timeLeft(state.wishResetAtEpochMs)),24,55,0xff9fc9df);
            int cx=wideShop()?310:320,step=wideShop()?(w-310)/3:185;
            currency(g,null,"Wishstone "+state.wishstone,cx,46);WishstoneArt17.icon(g,cx,41,1);currency(g,Economy67.WISHLIGHT,"Wishlight "+state.wishlight,cx+step,46);currency(g,Economy67.WISHPRISM,"Wishprism "+state.wishprism,cx+step*2,46);}
            }
            if(state.purchase!=null){pose.pushPose();pose.translate(shift(),0,0);try{receipt(g);}finally{g.flush();pose.popPose();}}
            else if(state.mode.equals("IV")){PotentialPrismSettings cfg=copyPrism(state.prismSettings);String effect=(cfg.statSelection.equals("LOWEST")?"Lowest":"Random")+" "+cfg.statsPerUse+" eligible IV"+(cfg.statsPerUse==1?"":"s")+" -> "+cfg.targetIv+" / costs "+cfg.prismsPerUse+" prism"+(cfg.prismsPerUse==1?"":"s")+".";title(g,effect,44,76,0xffb9cbe0);String limit=state.prismUsesRemaining<0?"Server use limit: unlimited":(cfg.useLimitPeriod+" uses: "+state.prismUsesThisPeriod+" / "+cfg.useLimit+(state.prismUseResetAtEpochMs>0?" / resets in "+duration(timeLeft(state.prismUseResetAtEpochMs)):""));title(g,limit,44,91,state.prismUsesRemaining==0?0xffffa090:0xff9fd6e9);if(!cfg.enabled)title(g,"Potential Prism use is disabled by the server.",500,91,0xffff9b9b);for(int i=0;i<state.party.size();i++){PartyEntry p=state.party.get(i);int x=44+(i%3)*274,y=120+(i/3)*170;if(celestial())CelestialKit.quest(g,x,y,264,155,CelestialKit.Tone.VIOLET,false);else panel(g,x,y,264,155,0xffbaa4ed);title(g,p.name,x+12,y+16,0xfff0dbad);title(g,"HP / ATK / DEF / SpA / SpD / SPE",x+8,y+53,0xff92a2bf);title(g,Arrays.toString(p.ivs),x+12,y+80,0xffd7e0f1);}}
            else if(autoManagement&&wishManagement){
                panel(g,105,112,690,420,0xff7f95bb);
                title(g,"WISH PURCHASE RULES",140,126,0xffffe2a4);
                title(g,"0 means unlimited. Offer and shared caps both apply.",140,248,0xffa8bfd8);
                title(g,"WISH TYPE",140,311,0xffa8bfd8);
                title(g,"PRICE",305,311,0xffa8bfd8);
                title(g,"PER-PLAYER CAP",455,311,0xffa8bfd8);
                for(WishKind27 kind:WishKind27.values())
                    title(g,kind.label,140,337+kind.ordinal()*45,0xff000000|kind.color);
                title(g,"Wish purchases already made in the selected cycle count toward the new limits.",140,516,0xffa8bfd8);
                for(var entry:fields.entrySet())if(entry.getKey().endsWith("budget")){
                    var f=entry.getValue();title(g,entry.getKey(),f.getX(),f.getY()-12,0xffa8bfd8);
                }
            }
            else if(autoManagement){
                panel(g,105,112,690,420,0xff7f95bb);
                title(g,"AUTOMATIC SHOP RULES",140,126,0xffffe2a4);
                title(g,"Controls built-in rotating offers and the shared weekly stock cycle.",140,140,0xffa8bfd8);
                if (state.pokemonAvailable) {
                    title(g,autoDraft.bannerPokemonEnabled?"Live limited-banner rate-up Pokemon automatically appear in Wishprism Exchange.":"Live limited-banner Pokemon cards are disabled.",140,181,autoDraft.bannerPokemonEnabled?0xff9edfc9:0xffb7a7ad);
                    title(g,autoDraft.bannerPokemonMaxIvs?"Every automatic banner Pokemon is delivered with all six IVs at 31.":"Automatic banner Pokemon roll normal random IVs.",140,229,0xffb4c9df);
                    title(g,autoDraft.bannerPokemonShiny?"Every automatic banner Pokemon is forced Shiny.":"Automatic banner Pokemon are not forced Shiny.",140,277,0xffb4c9df);
                    title(g,"Current: "+autoDraft.bannerPokemonPrice+" Wishprism",610,308,0xffd7c2f2);
                }
                title(g,"GLOBAL WEEKLY REFRESH DAY",140,354,0xffffdfa1);
                title(g,dayName(autoDraft.weeklyResetDay)+" \u2022 00:00 UTC",610,354,0xff9fd6e9);
                int sx=166,sy=382,sw=568;
                for(int i=0;i<7;i++){int xx=sx+i*sw/6;boolean sel=i+1==autoDraft.weeklyResetDay;if(!sel)g.fill(xx,sy-8,xx+1,sy+9,0xff3d6282);String name=new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}[i];title(g,name,xx-font.width(name)/2,sy+14,sel?0xffffdf91:0xff9fb4cc);}
                NeonSkin.drawSlider(g,sx-6,sy,sw+12,(autoDraft.weeklyResetDay-1)/6d,NeonSkin.Tone.GOLD,draggingDaySlider?"pressed":(mx-ox)/scale>=150&&(mx-ox)/scale<=750&&(my-oy)/scale>=370&&(my-oy)/scale<=394?"hover":"idle");
                title(g,"Click or drag the slider. Saving a different day starts a fresh weekly cycle for everyone.",140,420,0xff93aec9);
                title(g,"Manual reset clears purchase counts only; it does NOT move the current refresh timer.",140,497,0xffd3ba9a);
                labels(g);
            }
            else if(settings&&choosing!=null){title(g,"SELECT "+choosing.toUpperCase(java.util.Locale.ROOT),40,98,0xffe3d4ae);}
            else if(settings){panel(g,24,84,288,440,0xff8b9bbc);previews.draw(g,editing,40,130,256,270,false);title(g,font.plainSubstrByWidth(editing.name,256),40,105,0xfff1dfb1);title(g,"LIVE FORM PREVIEW",40,416,0xffedd18e);title(g,"Level "+editing.level+" / "+editing.statMode,40,437,0xffbdcce0);title(g,editing.statMode.equals("EXACT")?"Defaults are fixed when saved.":questRewardSave!=null?"Unspecified values roll when claimed.":"Unspecified values roll on purchase.",40,463,0xff9ab3ce);title(g,"Type a value from 0 to 31; RND allows a fresh roll.",330,482,0xffa9b9d3);title(g,"NATURE",605,143,0xffc0d2e8);title(g,"ABILITY",330,196,0xffc0d2e8);title(g,"HELD ITEM",605,196,0xffc0d2e8);labels(g);}
            else if(details!=null)drawDetails(g,(mx-ox)/scale,(my-oy)/scale);
            else if(editing!=null){panel(g,24,118,542,395,0xff7186aa);panel(g,580,118,296,395,0xff8a7bb5);title(g,questRewardSave!=null?"REWARD PREVIEW":"OFFER PREVIEW",596,134,0xffe6d29d);previews.draw(g,editing,596,155,264,225,false);title(g,font.plainSubstrByWidth(editing.name,250),596,395,0xffe9e3d4);title(g,editing.kind.equals("POKEMON")?"Lv. "+editing.level+" / "+editing.statMode:"Quantity: "+editing.quantity,596,416,0xffc2d1e7);title(g,questRewardSave!=null?"Granted when this quest is claimed":"Price: "+editing.price+" "+currencyShort(editing.currency),596,438,0xffd3c2f1);title(g,"Selected: "+font.plainSubstrByWidth(editing.value,460),40,187,0xffb5c9df);title(g,"Choose the reward players receive.",40,360,0xffa9bdd7);if(questRewardSave==null)title(g,"Choose the currency spent at checkout.",300,360,0xffa9bdd7);title(g,editing.kind.equals("POKEMON")?"Pokemon Editor controls form, nature, ability and IVs.":"Items are delivered directly to the inventory.",40,432,0xffaec4db);labels(g);}
            else if(exchange.equals("CONVERT")&&celestial())celestialConversion(g,themeTime);
            else if(exchange.equals("CONVERT")&&!state.mode.equals("EDIT")){
                g.fill(422,103,591,105,0xffb8e6ed);
                WishstoneArt17.panel(g,state.wishstone,conversionBank(),conversionAmount,themeTime);
                g.drawCenteredString(font,"1 "+conversionKind.label,620,324,0xff000000|conversionKind.color);
                var wishPose=g.pose();wishPose.pushPose();
                try{wishPose.translate(588,231,0);wishPose.scale(4,4,1);g.renderItem(new net.minecraft.world.item.ItemStack(WishTypes27.item(conversionKind)),0,0);g.flush();}
                finally{wishPose.popPose();}
            }
            else if(celestial())celestialOffers(g,list(),(mx-ox)/scale,(my-oy)/scale);
            else {
                List<Offer> list=list();if(!neon())ShopTabs44.draw(g,premium,w,wideShop()?ShopLayout37.tabWidth(w):185);if(list.isEmpty()){
                    if(neon())NeonSkin.panel(g,125,135,650,400);else ShopTheme72.empty(g,premium,themeTime);
                    g.drawCenteredString(font,premium?"WISHPRISM EXCHANGE":"WISHLIGHT EXCHANGE",450,162,0xffd7c296);
                    g.drawCenteredString(font,"NEW DISCOVERIES AWAIT",450,352,0xffffe4ad);
                    g.drawCenteredString(font,"There are no offers in this exchange yet.",450,376,0xffbccfdf);
                    g.drawCenteredString(font,"Keep your rewards for the next discovery.",450,395,0xff7f9db5);
                    currency(g,Economy67.WISHLIGHT,"EARN WISHLIGHT",141,451);
                    title(g,"Every wish grants 5 Wishlight.",142,478,0xffb3cddd);
                    currency(g,Economy67.WISHPRISM,"EARN WISHPRISM",473,451);
                    title(g,"Rare and higher pulls grant Wishprism.",474,478,0xffb3cddd);
                }
                for(int i=0;i<6&&page*6+i<list.size();i++){Offer o=list.get(page*6+i);int x=offerX(i),y=118+(i/3)*214,cw=offerWidth();if(neon())NeonSkin.card(g,x,y,cw,208,premium?NeonSkin.Tone.VIOLET:NeonSkin.Tone.ICE);else ShopTheme72.card(g,x,y,cw,premium,(mx-ox)/scale>=x&&(mx-ox)/scale<x+cw&&(my-oy)/scale>=y&&(my-oy)/scale<y+208,themeTime,i);previews.draw(g,o,x+10,y+10,cw-22,103,!neon());g.drawCenteredString(font,font.plainSubstrByWidth(o.name,cw-24),x+cw/2,y+118,0xfff5e9d1);String sub=o.rotatingLimited?"LIMITED \u2022 "+font.plainSubstrByWidth(o.bannerName,cw-40):(o.kind.equals("POKEMON")?"Lv. "+o.level+" / "+o.statMode+(o.shiny?" / SHINY":""):"ITEM / x"+o.quantity);g.drawCenteredString(font,sub,x+cw/2,y+142,o.rotatingLimited?0xffffd08a:0xffb8cadf);String st=status(o);if(!st.isEmpty())g.drawCenteredString(font,st,x+cw/2,y+159,o.rotatingLimited?0xffffaa88:(o.weeklyLimit>0?0xff9fd6e9:0xff8ea6bf));}
                g.drawCenteredString(font,"Page "+(page+1)+" / "+Math.max(1,(list.size()+5)/6),w/2,573,0xffaebed5);
            }
            super.render(g,(int)((mx-ox)/scale),(int)((my-oy)/scale),dt);
            if(!state.message.isEmpty()&&state.purchase==null)g.drawCenteredString(font,font.plainSubstrByWidth(state.message,800),w/2,messageY(),0xffffd98e);
            if(waiting)g.drawCenteredString(font,"Processing...",w/2,messageY(),0xffffd98e);
            g.flush();
        }finally{pose.popPose();}
        if(showingOffer())com.cobbleserverutils.client.RewardStatsPage.tooltip(g,mx,my);
    }
    /** Whether the stats page of an offer is open, whose model can be turned with the mouse. */
    private boolean showingOffer(){return details!=null&&celestial()&&state.mode.equals("SHOP")&&state.purchase==null&&editing==null;}
    private boolean turning;
    private void receipt(net.minecraft.client.gui.GuiGraphics g){
        Purchase r=state.purchase;double elapsed=(System.nanoTime()-revealStart)/1e9;double t=r.animated?Math.min(1,elapsed/.8):1;
        var pose=g.pose();pose.pushPose();try{
        if(t<1){pose.translate(450,0,0);pose.scale((float)Math.max(.035,Math.abs(Math.cos(t*Math.PI))),1,1);pose.translate(-450,0,0);if(t<.5){panel(g,260,95,380,430,0xffc4afff);g.drawCenteredString(font,"REVEALING...",450,300,0xffedddff);return;}}
        panel(g,24,83,852,446,0xffb4a5e4);previews.draw(g,r.pokemon,40,100,345,400,!celestial());title(g,"POKEMON RECEIVED",422,102,0xffffe2a4);info(g,r.pokemon,422,124,430);
        title(g,font.plainSubstrByWidth("Moves: "+String.join(", ",r.moves),430),422,316,0xffaebfd4);
        title(g,"STAT          VALUE       IV       EV",422,349,0xffe1c4fb);
        for(int i=0;i<6;i++)title(g,String.format(java.util.Locale.ROOT,"%-5s         %-3d         %-2d       %d",ShopPokemon69.LABELS[i],r.stats[i],r.ivs[i],r.evs[i]),422,372+i*19,0xffd8e4ee);
        if(r.animated&&elapsed<1.5){for(int i=0;i<16;i++){double a=i*Math.PI/8;int x=450+(int)(Math.cos(a)*(80+elapsed*170)),y=290+(int)(Math.sin(a)*(40+elapsed*100));g.fill(x,y,x+2,y+2,0xffd9c5ff);}}
        }finally{g.flush();pose.popPose();}
    }
    private void info(net.minecraft.client.gui.GuiGraphics g,Offer o,int x,int y,int width){
        title(g,font.plainSubstrByWidth(o.name,width),x,y,0xffffe7af);int off=0;
        if(o.rotatingLimited){title(g,"LIMITED TIME \u2022 "+font.plainSubstrByWidth(o.bannerName,width-115),x,y+22,0xffffc27d);title(g,"Ends in "+duration(timeLeft(o.endsAtEpochMs)),x,y+42,0xffffa58e);off=40;}
        else if(o.wishOffer&&o.remaining>=0){title(g,status(o),x,y+22,0xff9fd6e9);off=22;}
        else if(o.weeklyLimit>0){title(g,"Weekly stock: "+Math.max(0,o.remaining)+" / "+o.weeklyLimit+" remaining",x,y+22,0xff9fd6e9);off=22;}
        if(!o.kind.equals("POKEMON")){title(g,"Quantity: "+o.quantity,x,y+28+off,0xffdbe4ef);if(o.id.equals("builtin_wl_exp_xxl"))title(g,"Bundle contains 2 \u00D7 XL EXP Candy.",x,y+50+off,0xffa9bdd7);return;}
        title(g,"Level "+o.level+" / "+(o.shiny?"Shiny":"Normal")+" / "+o.statMode,x,y+22+off,0xffc7d7eb);
        title(g,"Form: "+value(o.form,"Default"),x,y+47+off,0xffdbe4ef);title(g,"Nature: "+value(o.nature,"Randomised"),x,y+69+off,0xffdbe4ef);title(g,"Ability: "+value(o.ability,"Randomised"),x,y+91+off,0xffdbe4ef);title(g,"Gender: "+value(o.gender,"Randomised"),x,y+113+off,0xffdbe4ef);title(g,"Held item: "+value(o.heldItem,"None"),x,y+135+off,0xffdbe4ef);
        if(state.purchase==null){int[] values=o.statMode.equals("EXACT")?previews.stats(o):null;for(int i=0;i<6;i++){int xx=x+(i%2)*205,yy=y+177+off+(i/2)*48;title(g,ShopPokemon69.LABELS[i]+": "+(values==null?(o.statMode.equals("EXACT")?"After saving":"Randomised"):values[i]),xx,yy,0xffcbbfeb);title(g,"IV: "+(o.ivs[i]<0?"Randomised":o.ivs[i]),xx,yy+15,0xffa2b8cd);}}
    }
    private static String value(String s,String fallback){return s.isBlank()?fallback:s;}
    private void currency(net.minecraft.client.gui.GuiGraphics g,net.minecraft.world.item.Item item,String label,int x,int y){int cw=wideShop()?(w-310)/3-7:180;
        if(y==46&&UiStyle36.modern()){int accent=label.startsWith("Wishprism")?0xffc3a4eb:label.startsWith("Wishlight")?0xff91dfeb:0xffb5b8f0;
            g.fillGradient(x-6,y-9,x+cw-6,y+15,0xec243d4e,0xf00c1c2b);g.fill(x-6,y-6,x-4,y+12,accent);
            if(item!=null)g.renderItem(new net.minecraft.world.item.ItemStack(item),x,y-4);title(g,font.plainSubstrByWidth(label,cw-29),x+23,y,0xffe1e9e9);return;}
        if(y==46){g.fill(x-6,y-6,x+cw-6,y+16,0xff354861);g.fill(x-5,y-5,x+cw-7,y+15,0xff101d31);}if(item!=null)g.renderItem(new net.minecraft.world.item.ItemStack(item),x,y-3);title(g,font.plainSubstrByWidth(label,cw-29),x+23,y,0xffd2c0f4);}

    private void labels(net.minecraft.client.gui.GuiGraphics g){for(var e:fields.entrySet())title(g,e.getKey(),e.getValue().getX(),e.getValue().getY()-12,0xffc0d2e8);}
    private void title(net.minecraft.client.gui.GuiGraphics g,String text,int x,int y,int color){
        if(neon()){
            boolean caps=text.length()>3&&text.equals(text.toUpperCase(java.util.Locale.ROOT))&&!text.equals(text.toLowerCase(java.util.Locale.ROOT));
            int rgb=color&0xffffff;
            boolean section=rgb==0xffe2a4||rgb==0xffe0a3||rgb==0xe4c8ff||rgb==0xffdfa1||rgb==0xe6d29d||rgb==0xedd18e||rgb==0xe3d4ae;
            if(caps&&section)NeonSkin.heading(g,ScheduleSkin.display(text),x,y-1);else NeonSkin.text(g,text,x,y,color);
        }else g.drawString(font,celestial()?ScheduleSkin.display(text):text,x,y,color);
    }
    private void header(net.minecraft.client.gui.GuiGraphics g,String text,int x,int y,int color){
        if(neon())NeonSkin.title(g,ScheduleSkin.display(text),x,y-3,1.6f);else title(g,text,x,y,color);
    }
    /** The server's answer sits just inside the bottom edge of the page. */
    private int messageY(){return celestial()?569:587;}
    private static CelestialKit.Tone offerTone(Offer o){
        String id=(o.value+" "+o.name).toLowerCase(java.util.Locale.ROOT);
        if(id.contains("solar"))return CelestialKit.Tone.GOLD;
        if(id.contains("lunar")||id.contains("wishstone"))return CelestialKit.Tone.VIOLET;
        if(id.contains("verdant"))return CelestialKit.Tone.MINT;
        if(o.rotatingLimited||o.shiny)return CelestialKit.Tone.GOLD;
        return o.kind.equals("POKEMON")?CelestialKit.Tone.VIOLET:CelestialKit.Tone.ICE;
    }
    private static String number(long value){return String.format(java.util.Locale.ROOT,"%,d",value);}
    /** The gold window, the page title and, on the exchange itself, the balances and reset clock. */
    private void celestialHeader(net.minecraft.client.gui.GuiGraphics g){
        int left=ShopLayout37.MARGIN,right=w-ShopLayout37.MARGIN;
        CelestialKit.window(g,14,8,w-28,584);
        CelestialKit.title(g,state.mode.equals("IV")?"Potential Prism":details!=null?"Offer details":exchange.equals("CONVERT")?"Wishstone converter":"Wish exchange",left,32);
        CelestialKit.rule(g,left,61,right-left);
        if(!state.mode.equals("SHOP")||state.purchase!=null)return;
        String[] names={"Wishstone","Wishlight","Wishprism"};long[] amounts={state.wishstone,state.wishlight,state.wishprism};
        CelestialKit.Tone[] tones={CelestialKit.Tone.VIOLET,CelestialKit.Tone.ICE,CelestialKit.Tone.GOLD};int[] icons={0,2,3};
        int x=right-70;
        for(int i=2;i>=0;i--){
            String amount=number(amounts[i]);int cw=CelestialKit.walletWidth(names[i],amount);
            x-=cw;CelestialKit.wallet(g,x,27,cw,25,names[i],amount,tones[i]);CurrencyTextures18.draw(g,icons[i],x+9,31,17);x-=8;
        }
        if(details!=null)return;
        g.drawString(font,"Gacha Wishes "+number(state.wishes)+"  /  Bank "+number(state.bankedWishes),left,69,CelestialKit.MUTED,false);
        if(!exchange.equals("CONVERT")&&state.wishResetAtEpochMs>0){
            String reset=ScheduleSkin.display(state.autoShop.wishCycle)+" reset in "+duration(timeLeft(state.wishResetAtEpochMs));
            g.drawString(font,reset,right-font.width(reset),69,CelestialKit.MUTED,false);
        }
    }
    private void celestialOffers(net.minecraft.client.gui.GuiGraphics g,List<Offer> list,double mx,double my){
        com.cobbleserverutils.client.RewardStatsPage.closeOffer();
        if(list.isEmpty()){
            int x=ShopLayout37.MARGIN;
            CelestialKit.Tone tone=exchange.equals("WISHPRISM")?CelestialKit.Tone.VIOLET:CelestialKit.Tone.ICE;
            CelestialKit.offer(g,x,ShopLayout37.OFFER_Y,w-x*2,405,tone,false);
            CelestialKit.orbit(g,w/2f,240,170,tone);
            CurrencyTextures18.draw(g,tone==CelestialKit.Tone.ICE?2:3,w/2-32,208+Math.round(CelestialKit.bob(3)),64);
            CelestialKit.labelCentred(g,"New discoveries await",w/2f,352,1.5f,CelestialKit.TITLE);
            g.drawCenteredString(font,"There are no offers in this exchange yet.",w/2,380,CelestialKit.BODY);
            g.drawCenteredString(font,"Every wish grants 5 Wishlight. Rare and higher pulls grant Wishprism.",w/2,400,CelestialKit.MUTED);
        }
        for(int i=0;i<6&&page*6+i<list.size();i++){
            Offer o=list.get(page*6+i);int x=offerX(i),y=ShopLayout37.offerY(i),cw=offerWidth(),ch=ShopLayout37.OFFER_H;CelestialKit.Tone tone=offerTone(o);
            boolean pokemon=o.kind.equals("POKEMON");
            CelestialKit.offer(g,x,y,cw,ch,tone,mx>=x&&mx<x+cw&&my>=y&&my<y+ch);
            CelestialKit.orbit(g,x+cw/2f,y+57,96,tone);
            // Only the reward floats; the rings stay put.
            if(pokemon)previews.draw(g,o,x+12,y+8,cw-24,100,false);else floating(g,o,x+12,y+17,cw-24,80,3);
            g.drawCenteredString(font,font.plainSubstrByWidth(o.name,cw-24),x+cw/2,y+114,CelestialKit.BODY);
            String about=o.rotatingLimited?"Limited / "+font.plainSubstrByWidth(o.bannerName,cw-70):pokemon?"Lv. "+o.level+" / "+(o.statMode.equals("EXACT")?"Fixed stats":"Random stats")+(o.shiny?" / Shiny":""):"x"+o.quantity;
            String stock=o.rotatingLimited?(timeLeft(o.endsAtEpochMs)<=0?"Expired":"Ends in "+duration(timeLeft(o.endsAtEpochMs))):o.remaining==0?"Sold out":
                o.wishOffer&&o.remaining>=0?o.remaining+(state.autoShop.wishCycle.equals("MONTHLY")?" left this month":" left this week"):o.weeklyLimit>0?Math.max(0,o.remaining)+" / "+o.weeklyLimit+" left this week":o.builtin?"No limit":"";
            g.drawCenteredString(font,font.plainSubstrByWidth(about,cw-24),x+cw/2,y+129,CelestialKit.MUTED);
            if(!stock.isEmpty())g.drawCenteredString(font,stock,x+cw/2,y+143,o.remaining==0?CelestialKit.Tone.BRONZE.color:o.rotatingLimited?CelestialKit.Tone.GOLD.color:CelestialKit.MUTED);
        }
        g.drawCenteredString(font,"Page "+(page+1)+" / "+Math.max(1,(list.size()+5)/6),w/2,549,CelestialKit.MUTED);
    }
    private void floating(net.minecraft.client.gui.GuiGraphics g,Offer o,int x,int y,int width,int height,float distance){
        var pose=g.pose();pose.pushPose();
        try{pose.translate(0,CelestialKit.bob(distance),0);previews.draw(g,o,x,y,width,height,false);g.flush();}finally{pose.popPose();}
    }
    private void drawDetails(net.minecraft.client.gui.GuiGraphics g,double mx,double my){
        if(!celestial()){previews.draw(g,details,40,100,350,390);info(g,details,425,120,420);return;}
        CelestialKit.Tone tone=offerTone(details);
        int left=ShopLayout37.MARGIN,room=w-left*2;
        CelestialKit.offer(g,left,74,room,448,tone,false);
        float k=Math.min((room-40)/(float)com.cobbleserverutils.client.RewardStatsPage.OFFER_WIDTH,412f/com.cobbleserverutils.client.RewardStatsPage.OFFER_HEIGHT);
        List<String> chips=new ArrayList<>();
        if(details.rotatingLimited){chips.add("Limited");if(!details.bannerName.isBlank())chips.add(font.plainSubstrByWidth(ScheduleSkin.display(details.bannerName),150));}
        if(details.shiny)chips.add("Shiny");
        boolean expired=timeLeft(details.endsAtEpochMs)<=0;
        String[] stock=details.rotatingLimited?new String[]{expired?"Offer":"Ends in",expired?"Expired":duration(timeLeft(details.endsAtEpochMs))}
            :new String[]{"Stock",details.remaining==0?"Sold out":details.wishOffer&&details.remaining>=0?details.remaining+(state.autoShop.wishCycle.equals("MONTHLY")?" left this month":" left this week")
                :details.weeklyLimit>0?Math.max(0,details.remaining)+" / "+details.weeklyLimit+" left this week":"No limit"};
        String gives=details.id.equals("builtin_wl_exp_xxl")?"2 x XL EXP Candy":details.kind.equals("POKEMON")?"1":String.valueOf(details.quantity);
        com.cobbleserverutils.client.RewardStatsPage.offer(g,details,previews.stack(details),tone.color,chips,new String[][]{stock,{"You receive",gives}},
            (w-com.cobbleserverutils.client.RewardStatsPage.OFFER_WIDTH*k)/2,92,k,mx,my);
    }
    private void celestialConversion(net.minecraft.client.gui.GuiGraphics g,double time){
        int s=shift(),cx=450+s;CelestialKit.Tone tone=switch(conversionKind){case SOLAR->CelestialKit.Tone.GOLD;case LUNAR->CelestialKit.Tone.VIOLET;case VERDANT->CelestialKit.Tone.MINT;default->CelestialKit.Tone.ICE;};
        CelestialKit.offer(g,95+s,ShopLayout37.OFFER_Y,710,412,CelestialKit.Tone.GOLD,false);
        CelestialKit.labelCentred(g,"Turn your journey into wishes",cx,140,1.35f,CelestialKit.TITLE);
        g.drawCenteredString(font,"Earn Wishstone through quests. Keep it safely in your bank.",cx,163,CelestialKit.MUTED);
        CelestialKit.orbit(g,274+s,268,104,CelestialKit.Tone.VIOLET);CelestialKit.orbit(g,626+s,268,104,tone);
        CurrencyTextures18.draw(g,0,242+s,236+Math.round(CelestialKit.bob(3)),64);
        var pose=g.pose();pose.pushPose();
        try{pose.translate(594+s,236+CelestialKit.bob(3),0);pose.scale(4,4,1);g.renderItem(new net.minecraft.world.item.ItemStack(WishTypes27.item(conversionKind)),0,0);g.flush();}
        finally{pose.popPose();}
        for(int i=0;i<5;i++){int a=NeonSkin.still()?150:80+(int)(120*(.5+.5*Math.sin(time*2-i*.65)));g.fill(cx-52+i*24,267,cx-44+i*24,270,a<<24|0x8ee9ff);}
        CelestialKit.labelCentred(g,"160 Wishstone",274+s,328,1,CelestialKit.Tone.VIOLET.color);
        CelestialKit.labelCentred(g,"1 "+conversionKind.label,626+s,328,1,tone.color);
        g.drawCenteredString(font,"Fixed rate, no fees",cx,329,CelestialKit.MUTED);
        long cost=(long)conversionAmount*160,limit=conversionLimit();
        CelestialKit.rule(g,130+s,350,640);
        CelestialKit.labelCentred(g,"Wishes to receive: "+number(conversionAmount),cx,363,1.25f,CelestialKit.BODY);
        CelestialKit.progress(g,256+s,390,388,9,limit<=0?0:conversionAmount/(double)limit,tone);
        g.drawCenteredString(font,"Spend "+number(cost)+" Wishstone",cx,451,CelestialKit.Tone.VIOLET.color);
        g.drawCenteredString(font,"Banked wishes: "+number(conversionBank())+"  >  "+number(conversionBank()+conversionAmount),cx,468,CelestialKit.Tone.MINT.color);
        g.drawCenteredString(font,state.wishstone>=cost?"Wishstone remaining: "+number(state.wishstone-cost):"Complete quests to earn more Wishstone.",cx,545,CelestialKit.MUTED);
    }
    private void panel(net.minecraft.client.gui.GuiGraphics g,int x,int y,int width,int height,int edge){if(celestial()){CelestialKit.offer(g,x,y,width,height,CelestialKit.Tone.VIOLET,false);return;}com.cobbleserverutils.client.EditorSkin43.panel(g,x,y,width,height,0,edge);}
    public boolean mouseClicked(double x,double y,int b){double lx=(x-ox)/scale,ly=(y-oy)/scale;if(autoManagement&&!wishManagement&&b==0&&lx>=150&&lx<=750&&ly>=370&&ly<=420){setSliderDay(lx);draggingDaySlider=true;return true;}if(b==0&&showingOffer()&&com.cobbleserverutils.client.RewardStatsPage.onOffer(lx,ly)){turning=true;return true;}return super.mouseClicked(lx,ly,b);}
    public boolean mouseReleased(double x,double y,int b){if(draggingDaySlider&&b==0){draggingDaySlider=false;return true;}if(turning&&b==0){turning=false;return true;}return super.mouseReleased((x-ox)/scale,(y-oy)/scale,b);}
    public boolean mouseDragged(double x,double y,int b,double dx,double dy){double lx=(x-ox)/scale,ly=(y-oy)/scale;if(autoManagement&&!wishManagement&&draggingDaySlider&&b==0){setSliderDay(lx);return true;}if(turning&&b==0){com.cobbleserverutils.client.RewardStatsPage.turnOffer(dx/scale,dy/scale);return true;}return super.mouseDragged(lx,ly,b,dx/scale,dy/scale);}
}


