package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import java.util.*;
import net.minecraft.*;

/** Separate, reversible drafts for each aspect ratio, with the real render path in previews. */
public final class BackgroundScreen39 extends net.minecraft.client.gui.screens.Screen implements NeonEditor {
    private final net.minecraft.client.gui.screens.Screen previous;
    private final Backgrounds39.Settings settings;
    private boolean modern=true;
    private String category="PRESETS",error="";
    private int page;
    private double scale,ox,oy;
    private net.minecraft.client.gui.components.EditBox path;
    private final List<Hit> hits=new ArrayList<>();
    private record Hit(int x,int y,int width,int height,Runnable action){boolean contains(double mx,double my){return mx>=x&&mx<x+width&&my>=y&&my<y+height;}}
    private record Choice(String asset,String label){}
    BackgroundScreen39(net.minecraft.client.gui.screens.Screen previous,Backgrounds39.Settings settings){super(net.minecraft.network.chat.Component.literal("Banner Backgrounds"));this.previous=previous;this.settings=settings;}
    private Backgrounds39.View view(){return modern?settings.modern:settings.legacy;}
    protected void init(){
        String text=path==null?"":path.getValue();clearWidgets();
        scale=Math.min(width/960d,height/540d);ox=(width-960*scale)/2;oy=(height-540*scale)/2;
        path=NeonSkin.field(font,25,441,310,22,net.minecraft.network.chat.Component.literal("Image file path"));path.setMaxLength(1024);path.setValue(text);addRenderableWidget(path);
    }
    private void button(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,boolean enabled,int mx,int my,Runnable action){
        NeonSkin.button(graphics,x,y,width,height,label.startsWith("FIT: ")?"Fit: "+view().fit.charAt(0)+view().fit.substring(1).toLowerCase(Locale.ROOT):label,enabled,mx>=x&&mx<x+width&&my>=y&&my<y+height);
        if(enabled)hits.add(new Hit(x,y,width,height,action));
    }
    private void text(net.minecraft.client.gui.GuiGraphics graphics,String text,int x,int y,int color){if(color==0xffead9aa)NeonSkin.heading(graphics,ScheduleSkin.display(text),x,y-1);else NeonSkin.text(graphics,text,x,y,color);}
    private List<Choice> choices(){
        List<Choice> choices=new ArrayList<>();
        if(category.equals("PRESETS"))for(var preset:Backgrounds39.PRESETS)choices.add(new Choice("preset:"+preset.id(),preset.name()));
        else if(category.equals("BANNER ART")){
            try {
                var art=(List<?>)WishHud30.invoke(BannerEditorHooks.class,"imageChoices");
                Set<String> seen=new HashSet<>();
                for(var entry:art){String asset=String.valueOf(WishHud30.get(entry,"texture"));if(!asset.startsWith(Backgrounds39.TOKEN)&&seen.add(asset))choices.add(new Choice(asset,String.valueOf(WishHud30.get(entry,"name"))));}
            }catch(Exception ignored){}
            if(choices.isEmpty())choices.add(new Choice("cobbleserverutils:textures/gui/banner_standard.png","Standard banner art"));
        }else{
            for(var image:BackgroundClient39.library.values())choices.add(new Choice("upload:"+image.id(),image.name()));
            if(!BackgroundClient39.localId.isEmpty()&&!BackgroundClient39.library.containsKey(BackgroundClient39.localId))choices.add(new Choice("upload:"+BackgroundClient39.localId,"LOCAL PREVIEW / "+BackgroundClient39.localName));
        }
        return choices;
    }
    public void render(net.minecraft.client.gui.GuiGraphics graphics,int mouseX,int mouseY,float delta){
        int mx=(int)((mouseX-ox)/scale),my=(int)((mouseY-oy)/scale);hits.clear();NeonSkin.beginSliders();NeonSkin.backdrop(graphics,width,height);
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(ox,oy,0);graphics.pose().scale((float)scale,(float)scale,1);
            NeonSkin.panel(graphics,10,10,940,522);
            NeonSkin.title(graphics,"Banner backgrounds",25,22,1.4f);text(graphics,"Choose artwork and framing for each UI separately.",25,46,0xff92aabd);
            button(graphics,634,23,145,27,modern?"> NEW UI":"NEW UI",true,mx,my,()->{modern=true;error="";});
            button(graphics,789,23,145,27,modern?"LEGACY UI":"> LEGACY UI",true,mx,my,()->{modern=false;error="";});
            text(graphics,"BACKGROUND LIBRARY",25,73,0xffead9aa);
            String[] categories={"PRESETS","BANNER ART","CUSTOM"};
            for(int i=0;i<3;i++){String chosen=categories[i];button(graphics,25+i*140,92,132,24,(category.equals(chosen)?"> ":"")+chosen,true,mx,my,()->{category=chosen;page=0;});}
            List<Choice> choices=choices();int pages=Math.max(1,(choices.size()+5)/6);page=Math.min(page,pages-1);
            for(int i=0;i<6;i++){
                int at=page*6+i;if(at>=choices.size())break;Choice choice=choices.get(at);int x=25+(i%3)*140,y=128+(i/3)*110;
                var thumbnail=BackgroundFraming41.thumbnail(choice.asset());BackgroundClient39.draw(graphics,thumbnail,x,y,132,78,false);
                boolean selected=view().asset.equals(choice.asset());NeonSkin.banner(graphics,x-1,y-1,134,80);
                NeonSkin.row(graphics,x,y+79,132,22,selected?NeonSkin.Tone.MINT:NeonSkin.Tone.ICE,selected||mx>=x&&mx<x+132&&my>=y&&my<y+101);
                text(graphics,font.plainSubstrByWidth(choice.label(),116),x+9,y+86,selected?0xffc6f6e9:0xffc0d0dc);
                hits.add(new Hit(x,y,132,101,()->{view().asset=choice.asset();error="";}));
            }
            if(choices.isEmpty()){text(graphics,"No custom backgrounds uploaded yet.",31,159,0xff9ab0c2);text(graphics,"Use Add Image below to preview and upload one.",31,177,0xff9ab0c2);}
            button(graphics,25,351,45,23,"<",page>0,mx,my,()->page--);text(graphics,(page+1)+" / "+pages,203,359,0xff9ab0c2);button(graphics,398,351,45,23,">",page+1<pages,mx,my,()->page++);
            text(graphics,"ADD YOUR OWN IMAGE",25,393,0xffead9aa);
            button(graphics,25,408,154,24,BackgroundClient39.loadingFile?"PREPARING...":"ADD IMAGE...",!BackgroundClient39.loadingFile&&!BackgroundClient39.uploading,mx,my,BackgroundClient39::chooseFile);
            button(graphics,189,408,254,24,BackgroundClient39.uploading?"UPLOADING...":"UPLOAD PREVIEW TO SERVER",BackgroundClient39.localPng!=null&&!BackgroundClient39.uploading&&WishClient27.state.admin,mx,my,BackgroundClient39::uploadLocal);
            button(graphics,345,441,98,22,"LOAD PATH",!BackgroundClient39.loadingFile&&!BackgroundClient39.uploading,mx,my,()->BackgroundClient39.importPath(path.getValue()));
            text(graphics,"PNG / JPEG. Up to 2 MiB and 2048 x 2048.",25,472,0xff879faf);
            preview(graphics);
            button(graphics,486,353,213,26,"FIT: "+view().fit,true,mx,my,()->{view().fit=switch(view().fit){case "COVER"->"CONTAIN";case "CONTAIN"->"STRETCH";default->"COVER";};});
            button(graphics,711,353,223,26,"EFFECTS: "+(view().effects?"ON":"OFF"),true,mx,my,()->view().effects=!view().effects);
            text(graphics,"IMAGE POSITION",486,394,0xff9ab0c2);text(graphics,"ZOOM",719,394,0xff9ab0c2);
            button(graphics,486,410,32,24,"<",view().fit.equals("COVER"),mx,my,()->move(-10,0));
            button(graphics,524,410,32,24,">",view().fit.equals("COVER"),mx,my,()->move(10,0));
            button(graphics,562,410,32,24,"UP",view().fit.equals("COVER"),mx,my,()->move(0,-10));
            button(graphics,600,410,42,24,"DOWN",view().fit.equals("COVER"),mx,my,()->move(0,10));
            button(graphics,648,410,65,24,"RESET",true,mx,my,()->{view().focusX=50;view().focusY=50;view().zoom=100;});
            button(graphics,719,410,26,24,"-",view().fit.equals("COVER")&&view().zoom>100,mx,my,()->view().zoom=Math.max(100,view().zoom-10));
            NeonSkin.slider(graphics,"background zoom",750,422,90,(view().zoom-100)/100.0,NeonSkin.Tone.ICE,view().fit.equals("COVER"),mx,my,value->view().zoom=100+10*(int)Math.round(value*10));
            button(graphics,845,410,26,24,"+",view().fit.equals("COVER")&&view().zoom<200,mx,my,()->view().zoom=Math.min(200,view().zoom+10));
            text(graphics,view().zoom+"%",878,418,0xff8feaff);text(graphics,"X "+view().focusX+" / Y "+view().focusY,648,394,0xffc0d0dc);
            text(graphics,"Arrows move the image. Zoom stays as you set it.",486,451,0xff9ab0c2);
            text(graphics,"New UI and Legacy UI choices are saved independently.",486,467,0xff9ab0c2);
            String status=error.isEmpty()?BackgroundClient39.status:error;
            text(graphics,font.plainSubstrByWidth(status,900),25,489,error.isEmpty()?0xffb3d4c5:0xffff9999);
            button(graphics,25,501,130,23,"CANCEL",true,mx,my,this::onClose);
            button(graphics,708,501,226,23,"APPLY TO BANNER DRAFT",!BackgroundClient39.uploading,mx,my,()->{
                try{BackgroundClient39.apply(settings);onClose();}catch(IllegalArgumentException exception){error=exception.getMessage();}
            });
            super.render(graphics,mx,my,delta);graphics.flush();
        }finally{graphics.pose().popPose();}
    }
    private void preview(net.minecraft.client.gui.GuiGraphics graphics){
        text(graphics,"LIVE PREVIEW / "+(modern?"NEW UI 16:9":"LEGACY BANNER STRIP"),486,73,0xffead9aa);
        graphics.fill(486,91,934,338,0xff08131d);
        int x=modern?494:486,y=modern?93:166,width=modern?432:448,height=modern?243:94;
        BackgroundClient39.draw(graphics,view(),x,y,width,height,true);NeonSkin.banner(graphics,x-1,y-1,width+2,height+2);
        String name=String.valueOf(WishHud30.get(BannerEditorHooks.class,"draftName"));if(name.isBlank())name="YOUR BANNER";
        if(modern){
            graphics.fill(x,y,x+43,y+height,0xcd091522);graphics.fillGradient(x+43,y,x+228,y+height,0x99102131,0x33102131);
            text(graphics,"FEATURED BANNER",x+57,y+28,0xff9cdae0);text(graphics,font.plainSubstrByWidth(name,177),x+57,y+48,0xfff0e9d7);
            text(graphics,"Background / framing preview",x+57,y+68,0xffc2d0db);
            CelestialSkin31.button(graphics,x+232,y+211,90,23,"WISH x1",0xffd7c38a,true,false);CelestialSkin31.button(graphics,x+330,y+211,94,23,"WISH x10",0xff85d6dd,true,false);
            previewPokemon(graphics,x+245,y+49,188,158);
        }else{
            graphics.fillGradient(x,y,x+width,y+height,0x35071620,0x9a071620);
            text(graphics,font.plainSubstrByWidth(name,340),x+14,y+height-24,0xfff1e4c4);
            text(graphics,"Wide artwork / old UI",486,278,0xff94aabc);
        }
        text(graphics,"Preview uses the same crop, colours and effects as the game.",486,341,0xff839bac);
    }
    private void previewPokemon(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height){
        try{
            List<?> pokemon=(List<?>)WishHud30.get(BannerEditorHooks.class,"draftPokemon");if(pokemon.isEmpty())return;
            Object entry=pokemon.get(0);Object stack=WishHud30.invoke(BannerDirectHooks.class,"createPokemonStackFromId",String.valueOf(WishHud30.get(entry,"id")));
            if(stack==null)return;var preview=new WishHud30.Preview(true,stack);FittedPokemonPreview.windowBackground(graphics,x,y,x+width,y+height,0,0,preview);FittedPokemonPreview.draw(graphics,preview,x+width/2,y+height/2,Math.min(width,height),net.minecraft.Util.getMillis(),3901);
        }catch(Exception ignored){}
    }
    private void move(int dx,int dy){int[] size=BackgroundClient39.sourceSize(view());BackgroundFraming41.move(view(),dx,dy,size[0],size[1],modern?432:448,modern?243:94);}
    public boolean mouseClicked(double mouseX,double mouseY,int button){
        double mx=(mouseX-ox)/scale,my=(mouseY-oy)/scale;
        if(button==0)NeonSkin.press(mx,my);
        if(button==0)for(Hit hit:List.copyOf(hits))if(hit.contains(mx,my)){hit.action().run();GachaOptions.click();return true;}
        return super.mouseClicked(mx,my,button);
    }
    public boolean mouseReleased(double x,double y,int button){return super.mouseReleased((x-ox)/scale,(y-oy)/scale,button);}
    public boolean mouseDragged(double x,double y,int button,double dx,double dy){return super.mouseDragged((x-ox)/scale,(y-oy)/scale,button,dx/scale,dy/scale);}
    public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics,int mx,int my,float delta){}
    public boolean isPauseScreen(){return false;}
    public void onClose(){net.minecraft.client.Minecraft.getInstance().setScreen(previous);}
}
