package com.cobbleserverutils.banner;

/** Library thumbnails have neutral framing; only the selected view is editable. */
public final class BackgroundFraming41 {
    private BackgroundFraming41() {}
    public static Backgrounds39.View thumbnail(String asset) {
        var view=new Backgrounds39.View();view.asset=asset;view.effects=false;return view;
    }
    public static void move(Backgrounds39.View view,int dx,int dy,int sw,int sh,int dw,int dh) {
        if(!"COVER".equals(view.fit))return;
        // Zoom changes only through the explicit +/- and reset controls.
        view.focusX=Math.max(0,Math.min(100,view.focusX+dx));
        view.focusY=Math.max(0,Math.min(100,view.focusY+dy));
    }
}
