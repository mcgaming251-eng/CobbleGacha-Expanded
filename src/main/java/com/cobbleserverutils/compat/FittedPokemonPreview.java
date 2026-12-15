package com.cobbleserverutils.compat;

import java.lang.reflect.*;
import java.lang.ref.WeakReference;
import java.util.*;

/** Fits actual posed vertices into a quiet, bordered card viewport. No GPU readback. */
public final class FittedPokemonPreview {
    private static final ThreadLocal<Window> WINDOW=new ThreadLocal<>();
    private static final ThreadLocal<Request> ACTIVE=new ThreadLocal<>();
    /** Framed cards tilt and turn the model and platforms do not, so each kind is measured separately: a shared one left models hovering. */
    private static final Map<Object,Bounds> FRAMED=new WeakHashMap<>(),GROUNDED=new WeakHashMap<>();
    private static Map<Object,Bounds> bounds(Request req){return req.ground?GROUNDED:FRAMED;}
    private static double footX,footZ;
    /** Where the feet of the last grounded Pokemon meet the floor, from the spot it was drawn at: across, and toward the viewer. */
    public static double footX(){return footX;}
    public static double footZ(){return footZ;}
    private static boolean logged;
    /** How large a species really is, 0 to 1 from 1.5 to 4 metres, and whether it hovers or swims rather than stands. */
    private record Build(double bulk,boolean floats){static final Build PLAIN=new Build(0,false);}
    private static final Map<Object,Build> BUILDS=new WeakHashMap<>();
    /**
     * Species that fly without walking, then open water swimmers. Cobblemon does not send movement behaviour to players
     * on a server, so it is listed here; addon species stand unless their behaviour is known.
     */
    private static final Set<String> FLOATING=Set.of(("beedrill butterfree gastly haunter koffing magnemite magneton mew porygon venomoth weezing zubat celebi forretress "
        +"misdreavus porygon2 unown yanma beautifly beldum castform chimecho claydol duskull dustox glalie jirachi lunatone "
        +"masquerain metang ninjask rayquaza shedinja shuppet solrock azelf bronzong bronzor carnivine combee cresselia darkrai "
        +"drifblim drifloon dusknoir froslass magnezone mesprit mismagius mothim porygonz probopass rotom uxie vespiquen yanmega "
        +"beheeyem chandelure cottonee cryogonal duosion elgyem escavalier klang klink klinklang lampent landorus munna musharna "
        +"reuniclus sigilyph solosis thundurus tornadus vanillish vanillite vanilluxe woobat yamask aegislash carbink diancie "
        +"doublade flabebe floette honedge hoopa inkay klefki phantump pumpkaboo swirlix vivillon celesteela comfey cosmoem cosmog "
        +"cutiefly dhelmise kartana lunala minior naganadel necrozma nihilego poipole ribombee tapubulu tapufini tapukoko tapulele "
        +"drakloak dreepy eternatus flapple frosmoth milcery orbeetle polteageist runerigus sinistea enamorus chiyu flittle "
        +"fluttermane glimmet glimmora ironjugulis ironmoth pecharunt poltchageist rabsca sinistcha tadbulb latias latios goldeen "
        +"gyarados horsea lapras magikarp seadra seaking tentacool tentacruel chinchou kingdra lanturn mantine qwilfish remoraid "
        +"barboach carvanha feebas gorebyss huntail kyogre luvdisc milotic relicanth sharpedo wailmer wailord whiscash finneon "
        +"lumineon manaphy mantyke phione alomomola basculin frillish jellicent dragalge skrelp bruxish wishiwashi arrokuda "
        +"barraskewda basculegion overqwil dondozo finizen palafin veluza").split(" "));
    /** Called by the shared bridge with the Pokemon about to be drawn. */
    static void subject(Object renderable){
        Request req=ACTIVE.get();if(req==null||!req.ground)return;
        try{Object form=call(renderable,"getForm");Build known=BUILDS.get(form);if(known==null)BUILDS.put(form,known=build(renderable,form));req.build=known;}
        catch(Throwable e){req.build=Build.PLAIN;}
    }
    private static Build build(Object renderable,Object form){
        double bulk=0;boolean floats=false;
        try{bulk=Math.max(0,Math.min(1,(((Number)call(form,"getHeight")).doubleValue()-15)/25));}catch(Exception unknown){/* Keeps the usual size. */}
        try{
            Object moving=call(call(form,"getBehaviour"),"getMoving"),walk=call(moving,"getWalk");
            boolean walks=Boolean.TRUE.equals(call(walk,"getCanWalk")),flies=Boolean.TRUE.equals(call(call(moving,"getFly"),"getCanFly"));
            floats=!walks&&flies;
        }catch(Exception unknown){/* Stands on the ground. */}
        try{floats|=FLOATING.contains(String.valueOf(call(call(renderable,"getSpecies"),"getName")).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]",""));}catch(Exception unknown){/* Not one of them. */}
        return new Build(bulk,floats);
    }
    /**
     * The bridge's z scale for the model being drawn. Cobblemon scales each species by its profile scale p across and up
     * but by 1/p in depth, which stretches or squashes it once a camera turns, so every model takes p squared to undo it.
     * Flattened models also lose their shading and let hidden parts show through once they are tipped.
     */
    static float depth(){Request request=ACTIVE.get();return request==null?1:(float)request.depth;}
    private static double depth(Request req,Object model){
        double p=1;
        try{if(model!=null)p=((Number)call(model,"getProfileScale")).doubleValue();}catch(Exception older){p=1;}
        return 1.6*(p>.01&&p<100?p*p:1);
    }
    private record Window(int x,int y,int r,int b,int top,int bottom,int border) {}
    /** How Cobblemon shows a Pokemon on a card that nobody has turned. */
    private static final float REST_YAW=35,REST_PITCH=13;
    private static final class Request { final Window window;final float yaw;Object inverse;boolean sample,ground;float pitch=13;double depth=1,grow,lift;Build build=Build.PLAIN;Request(Window w,float yaw){window=w;this.yaw=yaw;} }
    private static final class Bounds {
        double minX=Double.POSITIVE_INFINITY,minY=Double.POSITIVE_INFINITY,maxX=Double.NEGATIVE_INFINITY,maxY=Double.NEGATIVE_INFINITY;
        /** Depth as Cobblemon draws it, before the bridge's own z scale. */
        double minZ=Double.POSITIVE_INFINITY,maxZ=Double.NEGATIVE_INFINITY;
        /** The part of the model within a twelfth of its height from the floor. */
        double footLeft=Double.POSITIVE_INFINITY,footRight=Double.NEGATIVE_INFINITY,footBack=Double.POSITIVE_INFINITY,footFront=Double.NEGATIVE_INFINITY;
        void feet(List<double[]> points){double floor=maxY-(maxY-minY)/12;for(double[] p:points)if(p[1]>=floor){footLeft=Math.min(footLeft,p[0]);footRight=Math.max(footRight,p[0]);footBack=Math.min(footBack,p[2]);footFront=Math.max(footFront,p[2]);}}
        WeakReference<Object> model;String pose;int samples,vertices;long next;
        /** The model's outline before it is turned, and how that lands on the card: lets a framed model be fitted from any angle. */
        ModelHull hull;double atX,atY,wide,tall;
        double[] view(double yaw,double pitch){double[] v=hull.view(yaw,pitch);return new double[]{atX+v[0]*wide,atY+v[1]*tall,atX+v[2]*wide,atY+v[3]*tall};}
        /** Cobblemon turns the model last, so its place and size on the card are what is left once that turn is taken out. */
        boolean landed(org.joml.Matrix4f m,double yaw,double pitch){
            double cy=Math.cos(Math.toRadians(yaw)),sy=Math.sin(Math.toRadians(yaw)),cp=Math.cos(Math.toRadians(pitch)),sp=Math.sin(Math.toRadians(pitch));
            wide=m.m00()*cy+m.m20()*sy;tall=m.m01()*sp*sy+m.m11()*cp-m.m21()*sp*cy;atX=m.m30();atY=m.m31();
            double off=Math.abs(m.m00()-wide*cy)+Math.abs(m.m10())+Math.abs(m.m20()-wide*sy)+Math.abs(m.m01()-tall*sp*sy)+Math.abs(m.m11()-tall*cp)+Math.abs(m.m21()+tall*sp*cy);
            return wide>0&&tall>0&&off<.05*(wide+tall);
        }
        void point(double x,double y){if(Double.isFinite(x)&&Double.isFinite(y)){minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x);maxY=Math.max(maxY,y);vertices++;}}
        void depth(double z){if(Double.isFinite(z)){minZ=Math.min(minZ,z);maxZ=Math.max(maxZ,z);}}
        boolean valid(){return vertices>0&&maxX-minX>.01&&maxY-minY>.01;}
    }
    public static void windowBackground(Object gui,int x,int y,int r,int b,int top,int bottom,Object parsed){
        try{
            if(!Boolean.TRUE.equals(call(parsed,"pokemon"))){WINDOW.remove();call(gui,new String[]{"fillGradient","method_25296"},x,y,r,b,top,bottom);return;}
            int alpha=(top>>>24);Window w=new Window(x,y,r,b,((int)(alpha*.88)<<24)|0x0a1121,((int)(alpha*.96)<<24)|0x080e1b,(alpha<<24)|0x71869a);WINDOW.set(w);paintWindow(gui,w);
        }catch(Throwable e){warn(e);}
    }
    public static void windowBorder(Object gui,int x,int y,int r,int b,int width,int color,Object parsed){
        try{Window w=WINDOW.get();if(w!=null&&Boolean.TRUE.equals(call(parsed,"pokemon"))){border(gui,w.x,w.y,w.r,w.b,1,w.border);return;}border(gui,x,y,r,b,width,color);}catch(Throwable e){warn(e);}
    }
    private static void paintWindow(Object gui,Window w)throws Exception{
        call(gui,new String[]{"fillGradient","method_25296"},w.x,w.y,w.r,w.b,w.top,w.bottom);
        border(gui,w.x,w.y,w.r,w.b,1,w.border);
    }
    public static boolean draw(Object gui,Object parsed,int cx,int cy,int size,long time,int index){
        return draw(gui,parsed,cx,cy,size,time,index,0);
    }
    public static boolean draw(Object gui,Object parsed,int cx,int cy,int size,long time,int index,float yaw){
        return draw(gui,parsed,cx,cy,size,time,index,yaw,0);
    }
    /** yaw turns the model toward the right and pitch tips its front downward, both in degrees and without limit. */
    public static boolean draw(Object gui,Object parsed,int cx,int cy,int size,long time,int index,float yaw,float pitch){
        Window w=WINDOW.get();if(w==null)w=new Window(cx-size/2,cy-size/2,cx+size/2,cy+size/2,0xee0a1121,0xf4080e1b,0xff71869a);
        Object pose=null;boolean pushed=false,clipped=false;
        try{
            Object stack=call(parsed,"stack");if(stack==null)return false;
            paintWindow(gui,w);call(gui,new String[]{"flush","draw","method_51452"});
            pose=call(gui,new String[]{"pose","getMatrices","method_51448"});
            // 1.21.1 scissor coordinates are GUI coordinates, independent of the
            // current pose matrix. Convert the scaled card rectangle explicitly.
            Object entry=call(pose,new String[]{"last","peek","method_23760"});Object matrix=call(entry,new String[]{"pose","getPositionMatrix","method_23761"});
            Class<?> v=Class.forName("org.joml.Vector3f");Object p1=v.getConstructor().newInstance(),p2=v.getConstructor().newInstance();Method project=matrix.getClass().getMethod("transformPosition",float.class,float.class,float.class,v);
            project.invoke(matrix,(float)(w.x+2),(float)(w.y+2),0f,p1);project.invoke(matrix,(float)(w.r-2),(float)(w.b-2),0f,p2);
            int sx=(int)Math.floor(v.getField("x").getFloat(p1)),sy=(int)Math.floor(v.getField("y").getFloat(p1)),sr=(int)Math.ceil(v.getField("x").getFloat(p2)),sb=(int)Math.ceil(v.getField("y").getFloat(p2));
            call(gui,new String[]{"enableScissor","method_44379"},sx,sy,sr,sb);clipped=true;
            call(pose,new String[]{"pushPose","push","method_22903"});pushed=true;
            translate(pose,(w.x+w.r)/2.0,(w.y+w.b)/2.0,0);
            freshDepth();
            // Cobblemon draws with its depth axis reversed, so turning the front to the right is a negative turn.
            Request request=new Request(w,-yaw);request.pitch=REST_PITCH+pitch;ACTIVE.set(request);return PokemonPreviewCompat.draw(gui,stack,-8,-8);
        }catch(Throwable e){warn(e);return false;}
        finally{
            ACTIVE.remove();WINDOW.remove();
            try{if(pushed)call(pose,new String[]{"popPose","pop","method_22909"});}catch(Throwable e){warn(e);}
            if(clipped){
                try{call(gui,new String[]{"flush","draw","method_51452"});freshDepth();}catch(Throwable e){warn(e);}
                try{call(gui,new String[]{"disableScissor","method_44380"});}catch(Throwable e){warn(e);}
            }
        }
    }
    /** A turned model reaches in front of and behind the menu's own depth, so inside its window it starts and leaves with none. */
    private static void freshDepth(){
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,net.minecraft.client.Minecraft.ON_OSX);
    }
    static float yaw(){Request request=ACTIVE.get();return request==null?0:request.yaw;}
    static float pitch(){Request request=ACTIVE.get();return request==null?13:request.pitch;}
    /**
     * Draws a Pokemon standing at the current pose origin: centred across, feet on y = 0, fitted inside width x height
     * above it, without a window or clipping (the caller clips). Used by the Astral Loom deck and the crater.
     * grow, 0 to 1, is how far large species may spread past that box; lift is how far floating species hover.
     */
    public static boolean drawGrounded(Object gui,Object parsed,int width,int height,int index,float yaw,float pitch,double grow,double lift){
        Window w=new Window(-width/2,-height,width/2,0,0,0,0);Object pose=null;boolean pushed=false;
        try{
            Object stack=call(parsed,"stack");if(stack==null)return false;
            call(gui,new String[]{"flush","draw","method_51452"});
            pose=call(gui,new String[]{"pose","getMatrices","method_51448"});
            call(pose,new String[]{"pushPose","push","method_22903"});pushed=true;
            translate(pose,0,-height/2.0,0);
            Request request=new Request(w,yaw);request.ground=true;request.pitch=pitch;request.grow=grow;request.lift=lift;
            ACTIVE.set(request);return PokemonPreviewCompat.draw(gui,stack,-8,-8);
        }catch(Throwable e){warn(e);return false;}
        finally{
            ACTIVE.remove();
            try{if(pushed)call(pose,new String[]{"popPose","pop","method_22909"});}catch(Throwable e){warn(e);}
            try{call(gui,new String[]{"flush","draw","method_51452"});}catch(Throwable e){warn(e);}
        }
    }
    /** Called by the shared bridge only when a card explicitly requests fitting. */
    public static void before(Object state,Object pose){
        Request req=ACTIVE.get();if(req==null)return;
        try{
            if(req.ground)footX=footZ=0;
            Bounds b=bounds(req).get(state);Object model=call(state,"getCurrentModel");String current=String.valueOf(call(state,"getCurrentPose"));
            req.depth=depth(req,model);
            if(b!=null&&(b.model.get()!=model||!Objects.equals(b.pose,current))){bounds(req).remove(state);b=null;}
            double width=req.window.r-req.window.x-8,height=req.window.b-req.window.y-8;
            if(b!=null&&b.valid()){
                if(req.ground){double bulk=req.build.bulk*req.grow;width*=1+.6*bulk;height*=1+.3*bulk;}
                double s=fit(width,height,b.maxX-b.minX,b.maxY-b.minY);
                if(req.ground&&b.maxZ>=b.minZ){
                    // Cobblemon pushes its model toward the viewer, which throws it off its spot once the stage turns or
                    // tilts, so centre the true depth too, and keep very long models within the platform.
                    double depth=(b.maxZ-b.minZ)*req.depth;
                    if(depth>.01)s=Math.min(s,width*1.15/depth);
                    translate(pose,0,0,-(b.minZ+b.maxZ)*.5*req.depth*s);
                }
                if(req.ground&&!req.build.floats&&b.footRight>=b.footLeft){footX=((b.footLeft+b.footRight)-(b.minX+b.maxX))*.5*s;footZ=((b.footBack+b.footFront)-(b.minZ+b.maxZ))*.5*req.depth*s;}
                double middleX=(b.minX+b.maxX)*.5,middleY=(b.minY+b.maxY)*.5;
                if(!req.ground&&b.hull!=null){
                    // Never larger than at rest, and smaller only as far as the side being shown needs.
                    double[] rest=b.view(REST_YAW,REST_PITCH),now=b.view(REST_YAW+req.yaw,req.pitch);
                    s=Math.min(fit(width,height,rest[2]-rest[0],rest[3]-rest[1]),fit(width,height,now[2]-now[0],now[3]-now[1]));
                    middleX=(now[0]+now[2])*.5;middleY=(now[1]+now[3])*.5;
                }
                if(req.ground)translate(pose,-(b.minX+b.maxX)*.5*s,(req.window.b-req.window.y)*.5-b.maxY*s-(req.build.floats?req.lift:0),0);
                else translate(pose,-middleX*s,-middleY*s,0);
                scale(pose,s,s,s);
            }else{double s=height/24.0;scale(pose,s,s,s);}
            req.sample=b==null||(b.samples<4&&System.nanoTime()>=b.next);
            if(req.sample){Object entry=call(pose,new String[]{"last","peek","method_23760"});Object matrix=call(entry,new String[]{"pose","getPositionMatrix","method_23761"});Class<?> matrixClass=Class.forName("org.joml.Matrix4f");req.inverse=matrixClass.getConstructor(Class.forName("org.joml.Matrix4fc")).newInstance(matrix);call(req.inverse,"invert");}
        }catch(Throwable e){req.sample=false;warn(e);}
    }
    static double fit(double width,double height,double modelWidth,double modelHeight){return Math.max(.02,Math.min(40,.84*Math.min(width/modelWidth,height/modelHeight)));}
    /** Uses a no-op vertex consumer to measure the same posed model and transforms. */
    public static void after(Object state,Object pose){
        Request req=ACTIVE.get();if(req==null||!req.sample||req.inverse==null)return;Object model=null;
        try{
            model=call(state,"getCurrentModel");if(model==null)return;
            Bounds sample=new Bounds();List<double[]> points=new ArrayList<>();sample.model=new WeakReference<>(model);sample.pose=String.valueOf(call(state,"getCurrentPose"));
            ClassLoader loader=model.getClass().getClassLoader();Class<?> vertex=type(loader,"com.mojang.blaze3d.vertex.VertexConsumer","net.minecraft.class_4588","net.minecraft.client.render.VertexConsumer");
            Class<?> vector=Class.forName("org.joml.Vector3f");Object point=vector.getConstructor().newInstance();Method transform=req.inverse.getClass().getMethod("transformPosition",float.class,float.class,float.class,vector);Field px=vector.getField("x"),py=vector.getField("y"),pz=vector.getField("z");double flat=req.depth;
            org.joml.Matrix4f placed=(org.joml.Matrix4f)call(call(pose,new String[]{"last","peek","method_23760"}),new String[]{"pose","getPositionMatrix","method_23761"}),unturned=new org.joml.Matrix4f(placed).invert();
            org.joml.Vector3f raw=new org.joml.Vector3f();
            if(!req.ground&&sample.landed(new org.joml.Matrix4f((org.joml.Matrix4f)req.inverse).mul(placed),REST_YAW+req.yaw,req.pitch))sample.hull=new ModelHull();
            Object consumer=Proxy.newProxyInstance(loader,new Class<?>[]{vertex},(proxy,m,args)->{
                if(m.getDeclaringClass()==Object.class)return switch(m.getName()){case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->"CobbleGacha bounds consumer";};
                if(m.isDefault())return InvocationHandler.invokeDefault(proxy,m,args);
                // Connector can map two aliases to the same name. A set factory
                // rejects duplicates, so use duplicate-tolerant name matching.
                if(Arrays.asList("addVertex","vertex","method_22912").contains(m.getName())&&args!=null&&args.length>=3&&args[0] instanceof Number){transform.invoke(req.inverse,((Number)args[0]).floatValue(),((Number)args[1]).floatValue(),((Number)args[2]).floatValue(),point);sample.point(px.getFloat(point),py.getFloat(point));if(sample.hull!=null){unturned.transformPosition(((Number)args[0]).floatValue(),((Number)args[1]).floatValue(),((Number)args[2]).floatValue(),raw);sample.hull.add(raw.x,raw.y,raw.z);}sample.depth(pz.getFloat(point)/flat);if(req.ground)points.add(new double[]{px.getFloat(point),py.getFloat(point),pz.getFloat(point)/flat});}
                return m.getReturnType()==void.class?null:proxy;
            });
            call(model,"applyAnimations",null,state,0f,0f,0f,0f,0f);
            // A model can throw between its own push/pop calls. Measure on a
            // separate stack so any failure cannot move or hide later cards.
            Object measurementPose=pose.getClass().getConstructor().newInstance();
            Object sourceEntry=call(pose,new String[]{"last","peek","method_23760"}),targetEntry=call(measurementPose,new String[]{"last","peek","method_23760"});
            Object sourceMatrix=call(sourceEntry,new String[]{"pose","getPositionMatrix","method_23761"}),targetMatrix=call(targetEntry,new String[]{"pose","getPositionMatrix","method_23761"});
            call(targetMatrix,"set",sourceMatrix);
            Object root=call(model,"getRootPart");call(root,"render",call(model,"getContext"),measurementPose,consumer,0xf000f0,0,0xffffffff);
            if(sample.valid()){
                sample.feet(points);
                Bounds old=bounds(req).get(state);if(old!=null&&old.model.get()==model&&Objects.equals(old.pose,sample.pose)){if(sample.hull!=null&&old.hull!=null)sample.hull.add(old.hull);sample.minX=Math.min(sample.minX,old.minX);sample.minY=Math.min(sample.minY,old.minY);sample.maxX=Math.max(sample.maxX,old.maxX);sample.maxY=Math.max(sample.maxY,old.maxY);sample.minZ=Math.min(sample.minZ,old.minZ);sample.maxZ=Math.max(sample.maxZ,old.maxZ);sample.footLeft=Math.min(sample.footLeft,old.footLeft);sample.footRight=Math.max(sample.footRight,old.footRight);sample.footBack=Math.min(sample.footBack,old.footBack);sample.footFront=Math.max(sample.footFront,old.footFront);sample.samples=old.samples;}
                sample.samples++;sample.next=System.nanoTime()+600_000_000L;bounds(req).put(state,sample);
            }
        }catch(Throwable e){warn(e);}finally{if(model!=null)try{call(model,"setDefault");}catch(Throwable e){warn(e);}}
    }
    private static void translate(Object p,double x,double y,double z)throws Exception{numeric3(p,new String[]{"translate","method_22904"},x,y,z);}
    private static void scale(Object p,double x,double y,double z)throws Exception{numeric3(p,new String[]{"scale","method_22905"},x,y,z);}
    private static void numeric3(Object p,String[] names,double x,double y,double z)throws Exception{for(String n:names)for(Method m:p.getClass().getMethods())if(m.getName().equals(n)&&m.getParameterCount()==3){Class<?> t=m.getParameterTypes()[0];if(t==float.class)m.invoke(p,(float)x,(float)y,(float)z);else if(t==double.class)m.invoke(p,x,y,z);else continue;return;}throw new NoSuchMethodException(Arrays.toString(names));}
    private static void fill(Object g,int x,int y,int r,int b,int c)throws Exception{call(g,new String[]{"fill","method_25294"},x,y,r,b,c);}
    private static void border(Object g,int x,int y,int r,int b,int w,int c)throws Exception{fill(g,x,y,r,y+w,c);fill(g,x,b-w,r,b,c);fill(g,x,y,x+w,b,c);fill(g,r-w,y,r,b,c);}
    private static Class<?> type(ClassLoader l,String... names)throws Exception{for(String n:names)try{return Class.forName(n,false,l);}catch(ClassNotFoundException ignored){}throw new ClassNotFoundException(Arrays.toString(names));}
    private static Object call(Object o,String name,Object... args)throws Exception{return call(o,new String[]{name},args);}
    private static Object call(Object o,String[] names,Object... args)throws Exception{for(Method m:o.getClass().getMethods())if(Arrays.asList(names).contains(m.getName())&&m.getParameterCount()==args.length){Class<?>[] p=m.getParameterTypes();boolean okay=true;for(int i=0;i<p.length;i++){if(args[i]==null){if(p[i].isPrimitive())okay=false;}else if(!p[i].isInstance(args[i])&&!(p[i].isPrimitive()&&args[i] instanceof Number))okay=false;}if(okay)return m.invoke(o,args);}throw new NoSuchMethodException(o.getClass()+Arrays.toString(names));}
    private static void warn(Throwable t){if(!logged){logged=true;System.err.println("[CobbleGacha] Card fitting failed: "+t);t.printStackTrace();}}
}
