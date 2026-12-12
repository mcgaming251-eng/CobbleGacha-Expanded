package com.cobbleserverutils.machine;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BannerTuningTest {
    @Test void shopListUsesOnlyRateUpsAndDeduplicatesDefaultNamespace(){
        assertEquals(java.util.List.of("cobblemon:blaziken","cobblemon:groudon","custom:kyogre"),BannerBalance.shopPokemon(java.util.List.of("blaziken","cobblemon:blaziken"," Groudon ","custom:kyogre","","invalid id")));
        var prices=new java.util.LinkedHashMap<String,Integer>();prices.put("blaziken",100);prices.put("cobblemon:blaziken",250);prices.put("groudon",400);
        assertEquals(java.util.Map.of("cobblemon:blaziken",250,"cobblemon:groudon",400),BannerBalance.normalizedPrices(prices));
    }
    @Test void weightsNormalizeWithoutLosingSmallDecimalRates(){
        var s=new BannerTuning.Settings();s.weights=new double[]{80,15,4,.999,.001};BannerBalance.validate(s);
        assertArrayEquals(s.weights,BannerBalance.percentages(s.weights),.00000001);
        assertEquals(100,java.util.Arrays.stream(BannerBalance.percentages(new double[]{1,2,3,4,5})).sum(),.0000001);
        assertThrows(IllegalArgumentException.class,()->{s.weights[0]=Double.NaN;BannerBalance.validate(s);});
    }
    @Test void rejectZeroTotalsNegativeWeightsAndInvalidPrices(){
        var s=new BannerTuning.Settings();s.custom=true;s.weights=new double[5];assertThrows(IllegalArgumentException.class,()->BannerBalance.validate(s));
        s.weights=new double[]{1,-1,1,1,1};assertThrows(IllegalArgumentException.class,()->BannerBalance.validate(s));
        s.weights=new double[]{1,0,0,0,0};s.tierPrices[3]=1000001;assertThrows(IllegalArgumentException.class,()->BannerBalance.validate(s));
        s.tierPrices[3]=0;s.prices.put("cobblemon:lapras",600);assertDoesNotThrow(()->BannerBalance.validate(s));
        s.prices.put("cobblemon:lapras",0);assertThrows(IllegalArgumentException.class,()->BannerBalance.validate(s));
    }
}
