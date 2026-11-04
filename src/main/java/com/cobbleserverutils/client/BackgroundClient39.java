package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.*;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import com.cobbleserverutils.platform.client.event.lifecycle.v1.ClientTickEvents;
import com.cobbleserverutils.platform.client.networking.v1.*;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import net.minecraft.*;

/** Client previews and hash-verified textures; image processing runs off the render thread. */
public final class BackgroundClient39 {
    static Backgrounds39.Settings draft=new Backgrounds39.Settings();
    static String status="",localId="",localName="";
    static byte[] localPng;
    static boolean uploading,loadingFile;
    static final Map<String,Backgrounds39.Image> library=new LinkedHashMap<>();
    private static final Map<String,Backgrounds39.Image> catalogDraft=new LinkedHashMap<>();
    private static final Map<String,net.minecraft.resources.ResourceLocation> textures=new LinkedHashMap<>(16,.75f,true);
    private static final Map<String,int[]> dimensions=new HashMap<>();
    private static final Set<String> requested=new HashSet<>();
    private static final Deque<String> downloads=new ArrayDeque<>();
    private static final Deque<BackgroundTransfer39.Message> upload=new ArrayDeque<>();
    private static BackgroundTransfer39.Incoming incoming;
    private static String downloading="";
    private static long downloadAt;
    private static int generation;
    private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{Thread thread=new Thread(r,"CobbleGacha-background-preview");thread.setDaemon(true);return thread;});
    private BackgroundClient39() {}
    private static Path cache(String id){return PlatformLoader.getInstance().getConfigDir().resolve("cobblegacha/background-cache").resolve(id+".png");}
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(BackgroundReply39.TYPE,(packet,context)->context.client().execute(()->receive(packet.json())));
        ClientPlayConnectionEvents.JOIN.register((handler,sender,client)->{reset();requestLibrary();});
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->reset());
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.player==null)return;
            for(int i=0;i<4&&!upload.isEmpty();i++)send(upload.removeFirst());
            if(!downloading.isEmpty()&&System.currentTimeMillis()-downloadAt>15000){requested.remove(downloading);downloading="";incoming=null;}
            if(downloading.isEmpty()&&!downloads.isEmpty()){
                downloading=downloads.removeFirst();downloadAt=System.currentTimeMillis();var message=new BackgroundTransfer39.Message();message.op="GET";message.id=downloading;send(message);
            }
        });
    }
    private static void reset(){
        generation++;for(var texture:textures.values())net.minecraft.client.Minecraft.getInstance().getTextureManager().release(texture);
        textures.clear();dimensions.clear();requested.clear();downloads.clear();upload.clear();library.clear();catalogDraft.clear();incoming=null;downloading="";
        localId="";localPng=null;uploading=false;loadingFile=false;status="";draft=new Backgrounds39.Settings();
    }
    static void requestLibrary(){var message=new BackgroundTransfer39.Message();message.op="LIST";send(message);}
    private static void send(BackgroundTransfer39.Message message){
        if(ClientPlayNetworking.canSend(BackgroundRequest39.TYPE))ClientPlayNetworking.send(new BackgroundRequest39(Backgrounds39.JSON.toJson(message)));
        else {status="This server does not support custom backgrounds.";upload.clear();uploading=false;}
    }
    private static void receive(String json){
        try {
            var message=Backgrounds39.JSON.fromJson(json,BackgroundTransfer39.Message.class);
            switch(message.op){
                case "CATALOG_BEGIN" -> catalogDraft.clear();
                case "CATALOG" -> {
                    if(message.catalog!=null)for(var image:message.catalog)if(catalogDraft.size()<128&&BackgroundStore39.validId(image.id())&&image.width()>0&&image.height()>0&&image.width()<=2048&&image.height()<=2048&&image.bytes()>0&&image.bytes()<=Backgrounds39.MAX_BYTES)catalogDraft.put(image.id(),image);
                }
                case "CATALOG_END" -> {library.clear();library.putAll(catalogDraft);catalogDraft.clear();}
                case "UPLOADED" -> {uploading=false;status="Added to server library: "+message.name;}
                case "ERROR" -> {
                    status=message.error;upload.clear();uploading=false;
                    if(message.id.equals(downloading)){requested.remove(downloading);downloading="";incoming=null;}
                }
                case "IMAGE" -> {
                    if(!message.id.equals(downloading))return;
                    if(message.offset==0)incoming=new BackgroundTransfer39.Incoming(message);
                    if(incoming==null)throw new IOException("Unexpected image chunk.");incoming.append(message);
                    if(incoming.complete()){
                        byte[] bytes=incoming.finish();String id=incoming.id;incoming=null;downloading="";
                        int session=generation;
                        IO.execute(()->{
                            try{var checked=BackgroundStore39.normalize(bytes);if(!BackgroundStore39.digest(checked.png()).equals(id))throw new IOException("Image content changed during validation.");
                                BackgroundStore39.atomic(cache(id),bytes);net.minecraft.client.Minecraft.getInstance().execute(()->{if(session==generation)install(id,bytes,checked.width(),checked.height());});
                            }catch(IOException e){net.minecraft.client.Minecraft.getInstance().execute(()->{if(session==generation){requested.remove(id);status="Background download failed: "+e.getMessage();}});}
                        });
                    }
                }
            }
        }catch(Exception e){status="Background reply failed: "+e.getMessage();incoming=null;downloading="";}
    }
    private static void install(String id,byte[] bytes,int width,int height){
        com.mojang.blaze3d.platform.NativeImage image=null;net.minecraft.client.renderer.texture.DynamicTexture texture=null;boolean registered=false;
        try {
            image=BackgroundImage40.read(bytes);texture=new net.minecraft.client.renderer.texture.DynamicTexture(image);
            var identifier=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/uploaded39/"+id+".png");
            net.minecraft.client.Minecraft.getInstance().getTextureManager().register(identifier,texture);registered=true;texture.setFilter(true,false);
            textures.put(id,identifier);dimensions.put("upload:"+id,new int[]{width,height});
            trimTextures();
        }catch(IOException|RuntimeException|OutOfMemoryError e){status="Could not load background texture: "+e.getMessage();requested.remove(id);}
        finally{if(!registered){if(texture!=null)texture.close();else if(image!=null)image.close();}}
    }
    private static void trimTextures(){
        while(textures.size()>16||textures.keySet().stream().mapToLong(id->{int[] size=dimensions.get("upload:"+id);return size==null?0:(long)size[0]*size[1];}).sum()>32L*1024*1024){
            String oldest=textures.keySet().iterator().next();var identifier=textures.remove(oldest);
            net.minecraft.client.Minecraft.getInstance().getTextureManager().release(identifier);dimensions.remove("upload:"+oldest);requested.remove(oldest);
        }
    }
    private static void ensure(String id){
        if(textures.containsKey(id)||!requested.add(id))return;
        int session=generation;
        IO.execute(()->{
            try {
                Path file=cache(id);
                if(Files.isRegularFile(file)&&Files.size(file)<=Backgrounds39.MAX_BYTES){
                    byte[] bytes=Files.readAllBytes(file);
                    if(BackgroundStore39.digest(bytes).equals(id)){
                        var checked=BackgroundStore39.normalize(bytes);
                        net.minecraft.client.Minecraft.getInstance().execute(()->{if(session==generation)install(id,bytes,checked.width(),checked.height());});return;
                    }
                }
            }catch(IOException ignored){}
            net.minecraft.client.Minecraft.getInstance().execute(()->{if(session==generation)downloads.addLast(id);});
        });
    }
    static void chooseFile(){
        if(loadingFile)return;loadingFile=true;status="Choose a PNG or JPEG image...";int session=generation;
        Thread picker=new Thread(()->{
            try{
                String[] selected=new String[1];
                SwingUtilities.invokeAndWait(()->{
                    JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Choose CobbleGacha background");chooser.setFileFilter(new FileNameExtensionFilter("PNG and JPEG images","png","jpg","jpeg"));
                    if(chooser.showOpenDialog(null)==JFileChooser.APPROVE_OPTION)selected[0]=chooser.getSelectedFile().getAbsolutePath();
                });String path=selected[0];
                net.minecraft.client.Minecraft.getInstance().execute(()->{if(session!=generation)return;loadingFile=false;if(path!=null)importPath(path);else status="Image selection cancelled.";});
            }catch(Exception e){net.minecraft.client.Minecraft.getInstance().execute(()->{if(session==generation){loadingFile=false;status="Paste an image path below to import it.";}});}
        },"CobbleGacha-background-file-picker");picker.setDaemon(true);picker.start();
    }
    static void importPath(String path){
        if(loadingFile||uploading)return;loadingFile=true;status="Preparing image preview...";int session=generation;
        IO.execute(()->{
            try {
                String raw=path.trim();if(raw.startsWith("\"")&&raw.endsWith("\""))raw=raw.substring(1,raw.length()-1);
                Path file=Path.of(raw);if(!Files.isRegularFile(file)||Files.size(file)>Backgrounds39.MAX_BYTES)throw new IOException("Choose an image file smaller than 2 MiB.");
                var normalized=BackgroundStore39.normalize(Files.readAllBytes(file));String id=BackgroundStore39.digest(normalized.png()),name=file.getFileName().toString();
                net.minecraft.client.Minecraft.getInstance().execute(()->{
                    if(session!=generation)return;loadingFile=false;localId=id;localName=name;localPng=normalized.png();install(id,localPng,normalized.width(),normalized.height());status="Local preview ready. Upload it to share with players.";
                });
            }catch(Exception e){net.minecraft.client.Minecraft.getInstance().execute(()->{if(session==generation){loadingFile=false;status="Import failed: "+e.getMessage();}});}
        });
    }
    static void uploadLocal(){
        if(localPng==null||uploading)return;
        if(!WishClient27.state.admin){status="Only server operators can upload backgrounds.";return;}
        uploading=true;status="Uploading background to the server...";
        upload.addAll(BackgroundTransfer39.chunks("UPLOAD",localId,localName,localPng));
    }
    public static void newDraft(){draft=new Backgrounds39.Settings();readLegacyDraft();}
    public static void detail(String raw){
        String id=new String(Base64.getUrlDecoder().decode(raw.split("\\|",-1)[0]),StandardCharsets.UTF_8);
        var saved=WishClient27.state.backgrounds==null?null:WishClient27.state.backgrounds.get(id);
        draft=saved==null?new Backgrounds39.Settings():saved.copy();if(saved==null)readLegacyDraft();
    }
    private static void readLegacyDraft(){
        String texture=String.valueOf(WishHud30.get(BannerEditorHooks.class,"draftTexture"));
        try{draft.legacy=texture.startsWith(Backgrounds39.TOKEN)?Backgrounds39.fromToken(texture):draft.legacy;draft.legacy.asset=texture.startsWith(Backgrounds39.TOKEN)?draft.legacy.asset:texture;}catch(Exception ignored){}
    }
    public static String action(String raw){
        return raw.startsWith("CREATEFULL|")||raw.startsWith("SAVEFULL|")?raw+"|BACKGROUND39="+Backgrounds39.encode(draft):raw;
    }
    public static void builder(Object gui,int width,int height){
        if(!"BUILDER".equals(WishHud30.get(BannerEditorHooks.class,"mode")))return;
        int[] box=(int[])WishHud30.invoke(BannerEditorHooks.class,"builderBox",width,height);
        BannerBuilderSkin41.button(gui,box[0]+134,box[1]+84,160,24,"BACKGROUNDS / PREVIEW",0xff2e4763,0xffe4d8ad);
    }
    public static boolean builderClick(double x,double y,int width,int height){
        if(!"BUILDER".equals(WishHud30.get(BannerEditorHooks.class,"mode")))return false;
        if(WishHud30.get(PokemonEntrySettingsHooks.class,"openSpecies")!=null)return false;
        int[] box=(int[])WishHud30.invoke(BannerEditorHooks.class,"builderBox",width,height);
        if(x<box[0]+134||x>=box[0]+294||y<box[1]+84||y>=box[1]+108)return false;
        openPicker();return true;
    }
    static void openPicker(){WishHud30.set(BannerEditorHooks.class,"inputTarget","");var client=net.minecraft.client.Minecraft.getInstance();client.setScreen(new BackgroundScreen39(client.screen,draft.copy()));requestLibrary();}
    static void apply(Backgrounds39.Settings settings){
        for(var view:List.of(settings.modern,settings.legacy))if(view.asset.startsWith("upload:")&&!library.containsKey(view.asset.substring(7)))throw new IllegalArgumentException("Upload this image to the server before applying.");
        draft=settings.copy();WishHud30.set(BannerEditorHooks.class,"draftTexture",Backgrounds39.token(draft.legacy));
    }
    public static void drawModern(net.minecraft.client.gui.GuiGraphics graphics,int selected){
        var settings=WishClient27.state.backgroundIndices==null?null:WishClient27.state.backgroundIndices.get(selected);
        draw(graphics,settings==null?new Backgrounds39.View():settings.modern,0,0,960,540,true);
    }
    public static boolean effects(int selected){
        var settings=WishClient27.state.backgroundIndices==null?null:WishClient27.state.backgroundIndices.get(selected);return settings==null||settings.modern.effects;
    }
    public static int glow(int selected){
        var settings=WishClient27.state.backgroundIndices==null?null:WishClient27.state.backgroundIndices.get(selected);
        var preset=settings==null?Backgrounds39.PRESETS.get(0):Backgrounds39.preset(settings.modern.asset);return preset==null?0x9adfee:preset.glow();
    }
    public static void card(net.minecraft.client.gui.GuiGraphics graphics,int selected,int x,int y,int width,int height){
        var settings=WishClient27.state.backgroundIndices==null?null:WishClient27.state.backgroundIndices.get(selected);
        draw(graphics,settings==null?new Backgrounds39.View():settings.modern,x,y,width,height,false);
        graphics.fillGradient(x,y,x+width,y+height,0x45102131,0xd5091520);
    }
    public static boolean legacy(net.minecraft.client.gui.GuiGraphics graphics,String texture,int x,int y,int width,int height){
        if(texture==null||!texture.startsWith(Backgrounds39.TOKEN))return false;
        try{draw(graphics,Backgrounds39.fromToken(texture),x,y,width,height,true);}catch(Exception e){graphics.fill(x,y,x+width,y+height,0xff101d2b);}
        return true;
    }
    static void draw(net.minecraft.client.gui.GuiGraphics graphics,Backgrounds39.View view,int x,int y,int width,int height,boolean effects){
        if(width<1||height<1)return;
        var preset=Backgrounds39.preset(view.asset);net.minecraft.resources.ResourceLocation identifier;int sourceWidth,sourceHeight;
        if(preset!=null){identifier=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/celestial31/observatory.png");sourceWidth=1672;sourceHeight=941;}
        else if(view.asset.startsWith("upload:")){
            String id=view.asset.substring(7);ensure(id);identifier=textures.get(id);int[] size=dimensions.get(view.asset);
            if(identifier==null||size==null){graphics.fill(x,y,x+width,y+height,0xff10212c);return;}sourceWidth=size[0];sourceHeight=size[1];
        }else{
            identifier=net.minecraft.resources.ResourceLocation.parse(view.asset);int[] size=resourceSize(identifier);sourceWidth=size[0];sourceHeight=size[1];
        }
        int tint=preset==null?0xffffff:preset.tint();var placement=BackgroundPlacement43.place(view,sourceWidth,sourceHeight,x,y,width,height);
        graphics.fill(x,y,x+width,y+height,0xff091521);BackgroundClip43.begin(graphics,x,y,width,height);
        graphics.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShaderColor(((tint>>16)&255)/255f,((tint>>8)&255)/255f,(tint&255)/255f,1);
        try{graphics.blit(identifier,placement.x(),placement.y(),placement.width(),placement.height(),0,0,sourceWidth,sourceHeight,sourceWidth,sourceHeight);graphics.flush();}
        finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();graphics.disableScissor();}
        if(effects&&view.effects){
            int glow=preset==null?0x9adfee:preset.glow();double time=CelestialSkin31.clock();
            for(int i=0;i<12;i++){
                double phase=(time*.025+i*.618)%1;int sx=x+8+(i*83)%Math.max(1,width-24),sy=y+8+(int)(phase*Math.max(1,height-24));
                int alpha=(int)(48*Math.sin(phase*Math.PI));graphics.fill(sx,sy,sx+1,sy+1,(alpha<<24)|glow);
            }
        }
    }
    private static int[] resourceSize(net.minecraft.resources.ResourceLocation id){
        return dimensions.computeIfAbsent(id.toString(),key->{
            try(var stream=net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(id).orElseThrow().open();var input=ImageIO.createImageInputStream(stream)){
                var readers=ImageIO.getImageReaders(input);if(readers.hasNext()){var reader=readers.next();try{reader.setInput(input,true,true);return new int[]{reader.getWidth(0),reader.getHeight(0)};}finally{reader.dispose();}}
            }catch(Exception ignored){}return new int[]{1672,941};
        });
    }
    static int[] sourceSize(Backgrounds39.View view){
        if(Backgrounds39.preset(view.asset)!=null)return new int[]{1672,941};
        if(view.asset.startsWith("upload:")){
            int[] size=dimensions.get(view.asset);if(size!=null)return size;
            var image=library.get(view.asset.substring(7));if(image!=null)return new int[]{image.width(),image.height()};
            return new int[]{1920,1080};
        }
        return resourceSize(net.minecraft.resources.ResourceLocation.parse(view.asset));
    }
}
