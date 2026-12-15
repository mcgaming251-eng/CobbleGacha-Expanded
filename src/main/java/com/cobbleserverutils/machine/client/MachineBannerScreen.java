package com.cobbleserverutils.machine.client;
import com.cobbleserverutils.machine.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Optional banner balance settings, with separate rarity and shop-price workflows. */
public final class MachineBannerScreen extends AdminScreenBase {
    private MachineWire.View view;private BannerTuning.Settings draft;private int listOffset;private boolean prices;
    private final List<EditBox> fields=new ArrayList<>();private EditBox species,price;private String selected="",selectedPrice="";
    public MachineBannerScreen(MachineWire.View view,Screen parent){super("BANNER BALANCE",parent);update(view);}
    public static void openSelected(){
        try{
            Class<?> type=Class.forName("com.cobbleserverutils.banner.BannerEditorHooks");var create=type.getDeclaredField("builderCreate");create.setAccessible(true);if((boolean)create.get(null))throw new IllegalStateException("Save the new banner before editing rates and prices.");
            var cat=type.getDeclaredField("catalog");cat.setAccessible(true);var sel=type.getDeclaredField("selectedIndex");sel.setAccessible(true);int index=(int)sel.get(null);Object chosen=null;
            for(Object entry:((Map<?,?>)cat.get(null)).values()){var f=entry.getClass().getDeclaredField("index");f.setAccessible(true);if((int)f.get(entry)==index){chosen=entry;break;}}
            if(chosen==null)throw new IllegalStateException("Select a saved banner first.");var id=chosen.getClass().getDeclaredField("id");id.setAccessible(true);var r=new MachineWire.Request();r.action="BANNER_OPEN";r.id=(String)id.get(chosen);MachineScreen.sender.accept(r);
        }catch(Exception e){var p=Minecraft.getInstance().player;if(p!=null)p.displayClientMessage(Component.literal(e.getMessage()==null?"Select a saved banner first.":e.getMessage()),false);}
    }
    public void update(MachineWire.View v){view=v;if(!view.pokemonAvailable)prices=false;waiting=false;message=v.message;if(v.tuning!=null)draft=MachineWire.JSON.fromJson(MachineWire.JSON.toJson(v.tuning),BannerTuning.Settings.class);if(minecraft!=null)init();}
    private boolean capture(){if(draft==null)return false;try{for(int i=0;i<fields.size();i++)if(prices)draft.tierPrices[i]=Integer.parseInt(fields.get(i).getValue().trim());else draft.weights[i]=Double.parseDouble(fields.get(i).getValue().trim());if(price!=null)selectedPrice=price.getValue().trim();BannerTuning.validate(draft);return true;}catch(Exception e){message=e.getMessage()==null?"Enter valid numeric values.":e.getMessage();return false;}}
    private String pokemonName(String id){String value=id.substring(id.indexOf(':')+1).replace('_',' ');return value.isEmpty()?id:Character.toUpperCase(value.charAt(0))+value.substring(1);}
    private void send(boolean save){if(waiting||draft==null||save&&!capture())return;var r=new MachineWire.Request();r.action=save?"BANNER_SAVE":"BANNER_OPEN";r.id=draft.banner;r.tuning=save?draft:null;waiting=true;sent=System.currentTimeMillis();MachineScreen.sender.accept(r);}
    protected void layout(){
        fields.clear();species=price=null;button(812,20,120,"Back",this::onClose);if(draft==null)return;
        button(26,81,440,prices?"Rarity chances":"> Rarity chances","Choose which rarities this banner can award and optionally replace its normal rarity weights.",()->{if(capture()){prices=false;init();}});
        if(view.pokemonAvailable)button(480,81,452,prices?"> Featured Pokemon prices":"Featured Pokemon prices","Set Wishprism shop prices for this banner's rate-up Pokemon. Uses the normal Auto Shop prices unless you change them.",()->{if(capture()){prices=true;init();}});
        if(!prices){
            button(26,123,280,draft.custom?"Rarity weights: Custom":"Rarity weights: Server default","Server default uses the normal rarity weights. Custom lets you enter relative weights for this banner. The percentages below show the resulting odds.",()->{if(capture()){draft.custom=!draft.custom;init();}});
            for(int i=0;i<5;i++){final int tier=i;int bx=26+i*183;
                fields.add(field(bx+12,222,150,number(draft.weights[i]),22,BannerTuning.TIERS[i]+" weight","Relative weight for this rarity. For example, weights 90 and 10 give 90% and 10% across two enabled tiers. A weight of zero can still receive a pity award; disable the tier to remove it entirely."));fields.get(i).active=draft.enabled[i]&&draft.custom;
                toggle(bx+10,306,154,tier,"Available tiers need at least one valid prize. Disabled tiers cannot be rolled and their pity progress is paused, not erased.",()->{if(!capture())return;draft.enabled[tier]=!draft.enabled[tier];try{BannerTuning.validate(draft);BannerTuning.effectiveWeights(draft);}catch(Exception e){draft.enabled[tier]=!draft.enabled[tier];message=e.getMessage();}init();});
            }
        }else{
            for(int i=0;i<5;i++){int bx=26+i*183;fields.add(field(bx+12,170,148,""+draft.tierPrices[i],8,BannerTuning.TIERS[i]+" default price","Wishprism price for featured Pokemon of this rarity on this banner. Enter 0 to use the normal Auto Shop price. An individual Pokemon price takes priority."));}
            var list=new ArrayList<>(BannerBalance.shopPokemon(draft.pokemon));listOffset=Math.clamp(listOffset,0,Math.max(0,list.size()-5));
            for(int i=listOffset;i<Math.min(list.size(),listOffset+5);i++){String id=list.get(i);String value=draft.prices.containsKey(id)?" - "+draft.prices.get(id)+" Wishprism":" - Default price";button(40,266+(i-listOffset)*30,490,(id.equals(selected)?"> ":"")+pokemonName(id)+value,"Select this featured Pokemon to set its own Wishprism price. Only rate-up Pokemon are listed, because those are offered by Auto Shop. ID: "+id,()->{if(capture()){selected=id;selectedPrice=draft.prices.containsKey(id)?""+draft.prices.get(id):"";init();}});}
            button(40,424,239,"Previous",()->{if(capture()){listOffset=Math.max(0,listOffset-5);init();}});button(291,424,239,"Next",()->{if(capture()){listOffset+=5;init();}});
            price=field(574,291,330,selectedPrice,8,"Individual Wishprism price","Price for the selected featured Pokemon only. Enter a whole number from 1 to 1,000,000, then click Use this price and Save changes. Use default removes the individual override.");
            button(574,330,330,"Use this price","Stage this Pokemon's custom price. It takes priority over the rarity price and Auto Shop default. Click Save changes to publish it.",()->{if(!capture())return;try{String id=BannerBalance.shopSpecies(selected);if(!draft.pokemon.contains(id))throw new IllegalArgumentException();int value=Integer.parseInt(selectedPrice);if(value<1||value>1000000)throw new IllegalArgumentException();draft.prices.put(id,value);BannerTuning.validate(draft);message="Price changed locally. Click Save changes to apply it to the shop.";init();}catch(Exception e){message="Select a featured Pokemon, then enter a price from 1 to 1,000,000.";}});
            button(574,365,330,"Use default price","Remove this Pokemon's individual price. Its rarity price is used if set; otherwise Auto Shop uses its normal default. Save changes to apply.",()->{if(capture()){draft.prices.remove(BannerBalance.shopSpecies(selected));selectedPrice="";message="Default price selected. Click Save changes to apply.";init();}});
        }
        button(26,498,180,"Reload saved settings","Discard local edits in both tabs and reload the server's saved values.",()->send(false));button(712,498,220,"Save changes",view.pokemonAvailable?"Apply rarity settings and featured Pokémon prices to this banner.":"Apply rarity settings to this banner.",()->send(true));
    }
    private static final int[] COLORS={0xff9fb3bf,0xff5fd0e6,0xffc38bff,0xffeccb6a,0xffff8f7a};
    private static final String[] EMBLEMS={"common","rare","epic","ultra","legendary"};
    /** Weights with at most four decimals and no trailing zeros. */
    private static String number(double value){var text=new java.math.BigDecimal(value).setScale(4,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();return text.equals("-0")?"0":text;}
    private static String percent(double value){return value>0&&value<.01?"<0.01%":String.format(Locale.ROOT,"%.2f%%",value);}
    /** A rarity card: GPT's frame in the rarity colour, its emblem and name. */
    private void tierCard(GuiGraphics g,int x,int y,int w,int h,int tier,boolean on){
        int c=COLORS[tier];
        g.fill(x+2,y+2,x+w-2,y+h-2,on?0xf0142739:0xf00c1824);
        com.cobbleserverutils.client.WishFrames.frame(g,com.cobbleserverutils.client.WishFrames.Family.COMPACT,x,y,w,h,on?c:0xff5c7080,on?.75f:.3f);
        g.flush();com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/celestial31/icon52_"+EMBLEMS[tier]+".png"),x+10,y+9,22,22,0f,0f,128,128,128,128);g.flush();
        g.drawString(font,BannerTuning.TIERS[tier].toUpperCase(Locale.ROOT),x+38,y+16,on?c:0xff6f8a9a,true);
    }
    /** Available / Disabled row with GPT's Quick Switch; clicking anywhere on the row flips it. */
    private void toggle(int x,int y,int w,int tier,String hint,Runnable task){
        boolean on=draft.enabled[tier];
        var row=addRenderableWidget(new net.minecraft.client.gui.components.Button(x,y,w,24,Component.literal(on?"Available":"Disabled"),b->{if(!waiting)task.run();},n->n.get()){
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                boolean hover=isHoveredOrFocused();
                g.fill(getX(),getY(),getX()+getWidth(),getY()+getHeight(),hover?0xff1a3142:0xff0f2130);
                g.fill(getX(),getY()+getHeight()-1,getX()+getWidth(),getY()+getHeight(),on?0xff3d6b74:0xff4a3a48);
                g.drawString(font,on?"Available":"Disabled",getX()+8,getY()+8,on?0xffe4ebec:0xffb8a0a8,false);
                g.flush();com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils",on?"textures/gui/switch/quick_switch_on.png":"textures/gui/switch/quick_switch_off.png"),getX()+getWidth()-36,getY()+3,30,18,1f,7f,30,18,32,32);g.flush();
            }});
        help.add(row,on?"Available":"Disabled",hint);
    }
    protected void draw(GuiGraphics g){
        if(draft==null){text(g,"Loading banner settings...",26,130,0xffa4c1d1,900);return;}
        if(!prices){
            double[] values=new double[5];try{var preview=new BannerTuning.Settings();preview.custom=draft.custom;preview.enabled=draft.enabled;preview.defaultWeights=draft.defaultWeights;for(int i=0;i<5;i++)preview.weights[i]=Double.parseDouble(fields.get(i).getValue());values=BannerTuning.effectiveWeights(preview);}catch(Exception ignored){}
            for(int i=0;i<5;i++){int bx=26+i*183;boolean on=draft.enabled[i];
                tierCard(g,bx,164,174,180,i,on);
                text(g,"Relative weight",bx+12,209,0xff8faebd,148);
                text(g,"Chance",bx+12,252,0xff8faebd,148);
                String chance=on?percent(values[i]):"Disabled";
                g.pose().pushPose();g.pose().translate(bx+12,264,0);g.pose().scale(1.5f,1.5f,1);g.drawString(font,chance,0,0,on?COLORS[i]:0xff6f8a9a,true);g.pose().popPose();
                com.cobbleserverutils.client.LiquidBar.draw(g,bx+8,282,158,14,on?(float)Math.sqrt(Math.max(0,values[i])/100d):0f,com.cobbleserverutils.client.LiquidBar.of(COLORS[i]));}
            text(g,"Only enable rarities that have prizes. Disabled rarities cannot award empty rewards.",26,364,0xffeddaa3,906);text(g,"Pity pauses for disabled rarities. A zero weight still allows pity awards. Bars use a square-root scale.",26,382,0xffa4c1d1,906);text(g,"Banner: "+draft.banner,26,430,0xff8faebd,906);
        }else{
            for(int i=0;i<5;i++){int bx=26+i*183;tierCard(g,bx,124,174,82,i,true);}
            text(g,"Rarity prices: 0 uses the normal Auto Shop price.",26,217,0xffa4c1d1,906);
            card(g,26,239,518,215,"FEATURED POKEMON");card(g,560,239,372,215,"INDIVIDUAL PRICE");
            text(g,selected.isBlank()?"Choose a Pokemon on the left.":pokemonName(selected),574,267,0xffa4c1d1,330);text(g,"Wishprism",574,280,0xff8faebd,330);
            if(draft.pokemon.isEmpty())text(g,"Mark Pokemon as rate-up in the banner editor first.",40,280,0xffa4c1d1,490);
            text(g,"Individual price > rarity price > Auto Shop default",574,411,0xff8faebd,330);
        }
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(!prices||x/scale>550)return false;if(capture()){listOffset=Math.clamp(listOffset-(int)Math.signum(dy),0,Math.max(0,draft.pokemon.size()-5));init();}return true;}
}
