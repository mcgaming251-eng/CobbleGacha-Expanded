package com.cobbleserverutils.client;

import java.util.*;

/** Pure GUI-coordinate layout, recomputed for every render and input event. */
public final class BannerToolbar26 {
    public record Rect(int x,int y,int w,int h) {
        public boolean contains(double x,double y){return x>=this.x&&x<this.x+w&&y>=this.y&&y<this.y+h;}
    }
    public record Layout(Map<String,Rect> buttons,int bodyBase) {
        public Rect get(String id){return buttons.get(id);}
    }
    private static final String[][] GROUPS={{"ALL","ACTIVE","SCHEDULED"},{"AUTO","PITY","DAILY"},{"SHOP","QUESTS","LOOT","PRISM","SYNC","CLOSE"}};
    private static final int[][] IDEAL={{72,84,104},{168,112,104},{88,64,88,88,96,60}};
    private static final int[][] MIN={{48,60,84},{108,84,88},{72,56,76,72,74,48}};
    private static int total(int[] w,int gap){return Arrays.stream(w).sum()+gap*(w.length-1);}
    private static void place(Map<String,Rect> out,int group,int[] widths,int x,int y,int gap){
        for(int i=0;i<widths.length;i++){out.put(GROUPS[group][i],new Rect(x,y,widths[i],20));x+=widths[i]+gap;}
    }
    public static Layout layout(int width){
        int left=16,right=width-16,available=right-left,gap=6,between=14;
        int[][] w=Arrays.stream(IDEAL).map(int[]::clone).toArray(int[][]::new);
        int sum=Arrays.stream(w).mapToInt(a->total(a,6)).sum()+between*2;
        if(sum>available){
            gap=4;between=10;
            int min=Arrays.stream(MIN).mapToInt(a->total(a,4)).sum()+20;
            double t=Math.max(0,Math.min(1,(available-min)/(double)(sum-min)));
            for(int g=0;g<3;g++)for(int i=0;i<w[g].length;i++)w[g][i]=MIN[g][i]+(int)Math.floor((IDEAL[g][i]-MIN[g][i])*t);
        }
        int a=total(w[0],gap),b=total(w[1],gap),c=total(w[2],gap);
        Map<String,Rect> out=new LinkedHashMap<>();int base=42;
        if(a+b+c+between*2<=available){
            place(out,0,w[0],left,42,gap);
            place(out,1,w[1],Math.max(left+a+between,Math.min((width-b)/2,right-c-between-b)),42,gap);
            place(out,2,w[2],right-c,42,gap);
        }else if(a+b+between<=available){
            place(out,0,w[0],left,42,gap);
            place(out,1,w[1],Math.max(left+a+between,Math.min((width-b)/2,right-b)),42,gap);
            place(out,2,w[2],right-c,66,gap);base=66;
        }else{
            // Defensive fallback for callers smaller than the editor's minimum viewport.
            place(out,0,w[0],left,42,gap);
            place(out,1,w[1],Math.max(left,(width-b)/2),66,gap);
            place(out,2,w[2],Math.max(left,right-c),90,gap);base=90;
        }
        return new Layout(Collections.unmodifiableMap(out),base);
    }
    public static int bodyBase(int width){return layout(width).bodyBase;}
    public static String id(String label){
        if(label.startsWith("ALL "))return "ALL";
        if(label.startsWith("ACTIVE "))return "ACTIVE";
        if(label.startsWith("SCHEDULED "))return "SCHEDULED";
        return switch(label){case "AUTO SCHEDULER SETTINGS"->"AUTO";case "PITY SETTINGS"->"PITY";case "DAILY REWARDS"->"DAILY";case "SHOP EDITOR"->"SHOP";case "CHEST LOOT"->"LOOT";case "SYNC STATUS"->"SYNC";case "ITEM EDITOR"->"PRISM";case "QUESTS","CLOSE"->label;default->null;};
    }
    /** Translate the five historic toolbar hitboxes and close into the shared layout. */
    public static Rect legacy(int x,int y,int w,int h,int width){
        if(x==width-88&&y==12&&w==72&&h==22)return layout(width).get("CLOSE");
        if(y==bodyBase(width)&&h==18){
            String id=switch(x){case 16->w==112?"ALL":null;case 134->w==112?"ACTIVE":null;case 252->w==190?"AUTO":null;case 448->w==132?"PITY":null;case 586->w==110?"DAILY":null;default->null;};
            if(id!=null)return layout(width).get(id);
        }
        return null;
    }
}
