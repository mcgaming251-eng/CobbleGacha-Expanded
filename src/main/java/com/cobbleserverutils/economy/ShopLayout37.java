package com.cobbleserverutils.economy;

/** Main exchange geometry in 600 logical pixels of height. */
public final class ShopLayout37 {
 /** Space between the canvas edge and the window's content, between cards, and the rows of the page. */
 public static final int MARGIN=44,GAP=14,TAB_Y=84,OFFER_Y=121,OFFER_H=198,OFFER_STEP=207;
 private ShopLayout37(){}
 public static int canvasWidth(int scaledWidth,int scaledHeight){return Math.max(720,(int)Math.round(scaledWidth*600d/Math.max(1,scaledHeight)));}
 public static int offerWidth(int width){return (width-MARGIN*2-GAP*2)/3;}
 public static int offerX(int width,int index){return MARGIN+(index%3)*(offerWidth(width)+GAP);}
 public static int offerY(int index){return OFFER_Y+(index/3)*OFFER_STEP;}
 public static int tabWidth(int width){return offerWidth(width);}
}
