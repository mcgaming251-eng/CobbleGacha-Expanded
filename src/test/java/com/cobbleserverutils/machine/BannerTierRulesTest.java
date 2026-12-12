package com.cobbleserverutils.machine;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BannerTierRulesTest {
    @Test void everyEnabledMaskExcludesDisabledTiersAndFreezesTheirPity(){
        for(int mask=1;mask<32;mask++){
            boolean[] enabled=new boolean[5];for(int i=0;i<5;i++)enabled[i]=(mask&(1<<i))!=0;
            for(int sample=0;sample<1000;sample++){
                int[] c={499,500,999};var out=BannerTierRules.roll(c,new int[]{50,180,350},sample/10.0,new double[]{72.3,20,5,1.8,.9},enabled);
                assertTrue(enabled[out[0]],"Disabled tier rolled with mask "+mask);
                for(int i=0;i<3;i++)if(!enabled[i+2])assertEquals(c[i],out[i+1]);
            }
        }
    }
    @Test void oneUltraTierAlwaysAwardsUltraWithoutChangingOtherCounters(){
        for(int i=0;i<1000;i++)assertArrayEquals(new int[]{3,49,0,349},BannerTierRules.roll(new int[]{49,178,349},new int[]{50,180,350},i/10.0,new double[]{72.3,20,5,1.8,.9},new boolean[]{false,false,false,true,false}));
    }
    @Test void mixedTiersNormalizeAndPausedPityResumesWhenEnabled(){
        boolean[] active={true,false,false,true,false};assertArrayEquals(new double[]{75,0,0,25,0},BannerTierRules.percentages(new double[]{3,900,40,1,70},active));
        assertArrayEquals(new int[]{0,49,179,349},BannerTierRules.roll(new int[]{49,178,349},new int[]{50,180,350},99,new double[]{75,0,0,25,0},active));
        assertEquals(4,BannerTierRules.roll(new int[]{49,178,349},new int[]{50,180,350},99,new double[]{72.3,20,5,1.8,.9},new boolean[]{true,true,true,true,true})[0]);
    }
    @Test void allOffAndAllZeroEnabledWeightsAreRejected(){
        var s=new BannerTuning.Settings();s.enabled=new boolean[5];assertThrows(IllegalArgumentException.class,()->BannerBalance.validate(s));
        s.enabled[3]=true;s.custom=true;s.weights[3]=0;assertThrows(IllegalArgumentException.class,()->BannerBalance.validate(s));
    }
    @Test void oldSettingsDefaultToAllEnabled(){
        var s=new com.google.gson.Gson().fromJson("{\"custom\":false}",BannerTuning.Settings.class);assertTrue(BannerTierRules.allEnabled(s.enabled));
    }
}
