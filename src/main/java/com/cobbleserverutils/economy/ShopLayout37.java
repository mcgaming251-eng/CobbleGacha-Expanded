package com.cobbleserverutils.economy;

/** Main exchange geometry in 600 logical pixels of height. */
public final class ShopLayout37 {
 private ShopLayout37(){}
 public static int canvasWidth(int scaledWidth,int scaledHeight){return Math.max(720,(int)Math.round(scaledWidth*600d/Math.max(1,scaledHeight)));}
 public static int offerWidth(int width){return Math.max(200,(width-80)/3);}
 public static int offerX(int width,int index){return 24+(index%3)*(offerWidth(width)+16);}
 public static int tabWidth(int width){return (width-68)/3;}
}
