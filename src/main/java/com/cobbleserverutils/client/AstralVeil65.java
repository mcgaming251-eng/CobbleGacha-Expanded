package com.cobbleserverutils.client;
/** Transition overlay above GUI text and the item renderer's depth layers. */
public final class AstralVeil65 {
 public static void draw(Object gui,int width,int height,int color)throws Exception{
  if((color>>>24)==0)return;Object p=CardUnboxing63.call(gui,new String[]{"pose","getMatrices","pose"});
  CardUnboxing63.call(gui,new String[]{"flush","draw","flush"});CardUnboxing63.call(p,new String[]{"pushPose","push","pushPose"});
  try{java.lang.reflect.Method translate;try{translate=p.getClass().getMethod("translate",double.class,double.class,double.class);}catch(NoSuchMethodException e){translate=p.getClass().getMethod("translate",double.class,double.class,double.class);}translate.invoke(p,0d,0d,1000d);CardUnboxing63.call(gui,new String[]{"fill","fill"},0,0,width,height,color);CardUnboxing63.call(gui,new String[]{"flush","draw","flush"});}
  finally{CardUnboxing63.call(p,new String[]{"popPose","pop","popPose"});}
 }
}
