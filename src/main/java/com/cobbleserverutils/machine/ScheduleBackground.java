package com.cobbleserverutils.machine;

import com.cobbleserverutils.banner.Backgrounds39;

/** Banner texture fields can contain framed background settings, not just resource paths. */
public final class ScheduleBackground {
    private ScheduleBackground() {}
    public static String thumbnail(String texture){
        if(texture==null||texture.isBlank())return "";
        try{
            Backgrounds39.View view;
            if(texture.startsWith(Backgrounds39.TOKEN))view=Backgrounds39.fromToken(texture);
            else{view=new Backgrounds39.View();view.asset=texture;Backgrounds39.validate(view);}
            if(view==null)return "";
            view.effects=false;
            return Backgrounds39.token(view);
        }catch(RuntimeException invalid){return "";}
    }
}
