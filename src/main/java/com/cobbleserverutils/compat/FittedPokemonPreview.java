package com.cobbleserverutils.compat;

import java.lang.reflect.*;
import java.lang.ref.WeakReference;
import java.util.*;

/** Fits actual posed vertices into a quiet, bordered card viewport. No GPU readback. */
public final class FittedPokemonPreview {
    private static final ThreadLocal<Window> WINDOW=new ThreadLocal<>();
    private static final ThreadLocal<Request> ACTIVE=new ThreadLocal<>();
    private static final Map<Object,Bounds> BOUNDS=new WeakHashMap<>();
    private static boolean logged;
    /**
     * The bridge's z scale for the model being drawn. Cobblemon scales each species by its profile scale p across and up
     * but by 1/p in depth, which stretches or squashes it once a camera turns, so models standing on a platform take p squared to undo it.
     * Framed cards face straight on and keep their flat depth.
     */
    static float depth(){Request request=ACTIVE.get();return request==null?1:(float)request.depth;}
    private static double depth(Request req,Object model){
        if(!req.ground)return 1;
        double p=1;
        try{if(model!=null)p=((Number)call(model,"getProfileScale")).doubleValue();}catch(Exception older){p=1;}
        return 1.6*(p>.01&&p<100?p*p:1);
    }
    private record Window(int x,int y,int r,int b,int top,int bottom,int border) {}
    private static final class Request { final Window window;final float yaw;Object inverse;boolean sample,ground;float pitch=13;double depth=1;Request(Window w,float yaw){window=w;this.yaw=yaw;} }
    private static final class Bounds {
        double minX=Double.POSITIVE_INFINITY,minY=Double.POSITIVE_INFINITY,maxX=Double.NEGATIVE_INFINITY,maxY=Double.NEGATIVE_INFINITY;
        /** Depth as Cobblemon draws it, before the bridge's own z scale. */
        double minZ=Double.POSITIVE_INFINITY,maxZ=Double.NEGATIVE_INFINITY;
        WeakReference<Object> model;String pose;int samples,vertices;long next;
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
            ACTIVE.set(new Request(w,yaw));return PokemonPreviewCompat.draw(gui,stack,-8,-8);
        }catch(Throwable e){warn(e);return false;}
        finally{
            ACTIVE.remove();WINDOW.remove();
            try{if(pushed)call(pose,new String[]{"popPose","pop","method_22909"});}catch(Throwable e){warn(e);}
            if(clipped){
                try{call(gui,new String[]{"flush","draw","method_51452"});}catch(Throwable e){warn(e);}
                try{call(gui,new String[]{"disableScissor","method_44380"});}catch(Throwable e){warn(e);}
            }
        }
    }
    static float yaw(){Request request=ACTIVE.get();return request==null?0:request.yaw;}
    static float pitch(){Request request=ACTIVE.get();return request==null?13:request.pitch;}
    /**
     * Draws a Pokemon standing at the current pose origin: centred across, feet on y = 0, fitted inside width x height
     * above it, without a window or clipping (the caller clips). Used by the Astral Loom deck.
     */
    public static boolean drawGrounded(Object gui,Object parsed,int width,int height,int index,float yaw,float pitch){
        Window w=new Window(-width/2,-height,width/2,0,0,0,0);Object pose=null;boolean pushed=false;
        try{
            Object stack=call(parsed,"stack");if(stack==null)return false;
            call(gui,new String[]{"flush","draw","method_51452"});
            pose=call(gui,new String[]{"pose","getMatrices","method_51448"});
            call(pose,new String[]{"pushPose","push","method_22903"});pushed=true;
            translate(pose,0,-height/2.0,0);
            Request request=new Request(w,yaw);request.ground=true;request.pitch=pitch;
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
            Bounds b=BOUNDS.get(state);Object model=call(state,"getCurrentModel");String current=String.valueOf(call(state,"getCurrentPose"));
            req.depth=depth(req,model);
            if(b!=null&&(b.model.get()!=model||!Objects.equals(b.pose,current))){BOUNDS.remove(state);b=null;}
            double width=req.window.r-req.window.x-8,height=req.window.b-req.window.y-8;
            if(b!=null&&b.valid()){
                double s=fit(width,height,b.maxX-b.minX,b.maxY-b.minY);
                if(req.ground&&b.maxZ>=b.minZ){
                    // Cobblemon pushes its model toward the viewer, which throws it off its spot once the stage turns or
                    // tilts, so centre the true depth too, and keep very long models within the platform.
                    double depth=(b.maxZ-b.minZ)*req.depth;
                    if(depth>.01)s=Math.min(s,width*1.15/depth);
                    translate(pose,0,0,-(b.minZ+b.maxZ)*.5*req.depth*s);
                }
                if(req.ground)translate(pose,-(b.minX+b.maxX)*.5*s,(req.window.b-req.window.y)*.5-b.maxY*s,0);
                else translate(pose,-(b.minX+b.maxX)*.5*s,-(b.minY+b.maxY)*.5*s,0);
                scale(pose,s,s,req.ground?s:1);
            }else{double s=height/24.0;scale(pose,s,s,req.ground?s:1);}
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
            Bounds sample=new Bounds();sample.model=new WeakReference<>(model);sample.pose=String.valueOf(call(state,"getCurrentPose"));
            ClassLoader loader=model.getClass().getClassLoader();Class<?> vertex=type(loader,"com.mojang.blaze3d.vertex.VertexConsumer","net.minecraft.class_4588","net.minecraft.client.render.VertexConsumer");
            Class<?> vector=Class.forName("org.joml.Vector3f");Object point=vector.getConstructor().newInstance();Method transform=req.inverse.getClass().getMethod("transformPosition",float.class,float.class,float.class,vector);Field px=vector.getField("x"),py=vector.getField("y"),pz=vector.getField("z");double flat=req.depth;
            Object consumer=Proxy.newProxyInstance(loader,new Class<?>[]{vertex},(proxy,m,args)->{
                if(m.getDeclaringClass()==Object.class)return switch(m.getName()){case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->"CobbleGacha bounds consumer";};
                if(m.isDefault())return InvocationHandler.invokeDefault(proxy,m,args);
                // Connector can map two aliases to the same name. A set factory
                // rejects duplicates, so use duplicate-tolerant name matching.
                if(Arrays.asList("addVertex","vertex","method_22912").contains(m.getName())&&args!=null&&args.length>=3&&args[0] instanceof Number){transform.invoke(req.inverse,((Number)args[0]).floatValue(),((Number)args[1]).floatValue(),((Number)args[2]).floatValue(),point);sample.point(px.getFloat(point),py.getFloat(point));sample.depth(pz.getFloat(point)/flat);}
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
                Bounds old=BOUNDS.get(state);if(old!=null&&old.model.get()==model&&Objects.equals(old.pose,sample.pose)){sample.minX=Math.min(sample.minX,old.minX);sample.minY=Math.min(sample.minY,old.minY);sample.maxX=Math.max(sample.maxX,old.maxX);sample.maxY=Math.max(sample.maxY,old.maxY);sample.minZ=Math.min(sample.minZ,old.minZ);sample.maxZ=Math.max(sample.maxZ,old.maxZ);sample.samples=old.samples;}
                sample.samples++;sample.next=System.nanoTime()+600_000_000L;BOUNDS.put(state,sample);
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
