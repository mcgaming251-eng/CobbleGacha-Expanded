package com.cobbleserverutils.banner;

/** Image positioning is independent of scale, including at matching aspect ratios. */
public final class BackgroundPlacement43 {
    public record Rect(int x,int y,int width,int height) {}
    private BackgroundPlacement43() {}
    public static Rect place(Backgrounds39.View view,int sw,int sh,int x,int y,int width,int height){
        if(view.fit.equals("STRETCH"))return new Rect(x,y,width,height);
        double scale=view.fit.equals("CONTAIN")?Math.min(width/(double)sw,height/(double)sh):Math.max(width/(double)sw,height/(double)sh)*view.zoom/100d;
        int drawW=Math.max(1,(int)Math.round(sw*scale)),drawH=Math.max(1,(int)Math.round(sh*scale));
        int panX=view.fit.equals("COVER")?(int)Math.round((view.focusX-50)*width/100d):0;
        int panY=view.fit.equals("COVER")?(int)Math.round((view.focusY-50)*height/100d):0;
        return new Rect(x+(width-drawW)/2+panX,y+(height-drawH)/2+panY,drawW,drawH);
    }
}
