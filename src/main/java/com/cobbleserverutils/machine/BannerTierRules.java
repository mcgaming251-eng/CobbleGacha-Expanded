package com.cobbleserverutils.machine;
import com.cobbleserverutils.PityLogic73;
import java.util.*;
/** Disabled tiers have neither base odds nor pity activity; their saved counters stay intact. */
public final class BannerTierRules {
    public static final String[] TIERS={"common","rare","epic","ultra","legendary"};
    private BannerTierRules() {}
    public static boolean allEnabled(boolean[] enabled){for(boolean b:enabled)if(!b)return false;return true;}
    public static double[] percentages(double[] weights,boolean[] enabled){
        if(weights.length!=5||enabled.length!=5)throw new IllegalArgumentException("Five tiers required");
        double total=0;for(int i=0;i<5;i++)if(enabled[i])total+=weights[i];
        if(!Double.isFinite(total)||total<=0)throw new IllegalArgumentException("Enable at least one tier with a positive effective weight");
        double[] out=new double[5];for(int i=0;i<5;i++)if(enabled[i])out[i]=weights[i]*100/total;return out;
    }
    public static int[] rollCurrent(int[] counters,int[] limits,double random,double[] rates){return roll(counters,limits,random,rates,BannerTuning.currentEnabled());}
    public static int[] roll(int[] counters,int[] limits,double random,double[] rates,boolean[] enabled){
        if(allEnabled(enabled))return PityLogic73.roll(counters[0],counters[1],counters[2],limits[0],limits[1],limits[2],random,rates[4],rates[3],rates[2],rates[1]);
        var chances=percentages(rates,enabled);var next=counters.clone();
        for(int i=0;i<3;i++)if(enabled[i+2])next[i]=next[i]>=Integer.MAX_VALUE?Integer.MAX_VALUE:Math.max(0,next[i])+1;
        int tier=-1;for(int i=2;i>=0;i--)if(enabled[i+2]&&next[i]>=Math.max(1,limits[i])){tier=i+2;break;}
        if(tier<0){double edge=0;for(int i=4;i>=0;i--)if(enabled[i]){edge+=chances[i];if(random<edge){tier=i;break;}}}
        if(tier<0)for(int i=0;i<5;i++)if(enabled[i]&&chances[i]>0){tier=i;break;}
        if(tier>=2)next[tier-2]=0;
        return new int[]{tier,next[0],next[1],next[2]};
    }
    /** Do not reintroduce Rare through the legacy multi-pull guarantee when Rare is disabled. */
    @SuppressWarnings({"rawtypes","unchecked"})
    public static Object multiSet(List tiers,int index,Object rare){return BannerTuning.currentEnabled()[1]?tiers.set(index,rare):tiers.get(index);}
}
