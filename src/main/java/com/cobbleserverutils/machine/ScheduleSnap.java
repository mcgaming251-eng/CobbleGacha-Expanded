package com.cobbleserverutils.machine;

import java.util.List;

/** Time-based snapping is independent of rendering scale and keeps exact neighbouring boundaries. */
public final class ScheduleSnap {
    public static int track(double y,int top,int height,int visible,int offset){
        int rowHeight=height/visible;
        return offset+Math.clamp((int)Math.floor((y-top)/rowHeight),0,visible-1);
    }
    public record Result(long start,long guide,boolean aligned) {}
    public record Length(long duration,long guide,boolean aligned) {}
    public static Length resize(long start,long duration,long delta,long grid,long tolerance,String moving,List<SchedulePlan.Entry> neighbours,boolean fine){
        long originalEnd=start+duration;
        var end=resolve(originalEnd+delta,0,originalEnd,grid,tolerance,start+60_000,moving,neighbours,fine);
        long clipped=Math.min(start+720*SchedulePlan.HOUR,end.start());
        return new Length(clipped-start,end.guide(),end.aligned()&&clipped==end.start());
    }
    public static Result resolve(long raw,long duration,long origin,long grid,long tolerance,long earliest,String moving,List<SchedulePlan.Entry> neighbours,boolean fine){
        long rounded=origin+Math.round((raw-origin)/(double)grid)*grid;
        long start=Math.max(earliest,rounded),guide=0,distance=Long.MAX_VALUE;
        if(!fine)for(var e:neighbours){
            if(e.banner.equals(moving))continue;
            for(long edge:new long[]{e.start,e.end()})for(long offset:new long[]{0,duration}){
                long candidate=edge-offset,delta=Math.abs(candidate-raw);
                if(candidate>=earliest&&delta<=tolerance&&delta<distance){start=candidate;guide=edge;distance=delta;}
            }
        }
        return new Result(start,guide,distance!=Long.MAX_VALUE);
    }
}
