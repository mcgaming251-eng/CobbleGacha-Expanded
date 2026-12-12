package com.cobbleserverutils.machine;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class PullSimulationTest {
    PullSimulation.Model model(){var m=new PullSimulation.Model();for(int t=0;t<5;t++){var c=new PullSimulation.Choice();c.id="reward"+t;c.label=c.id;m.pools.get(t).add(c);}return m;}
    @Test void sameSeedSameResultsAndModelNotMutated(){var m=model();m.counters=new int[]{2,3,4};var a=PullSimulation.run(m,10_000,10,123);var b=PullSimulation.run(m,10_000,10,123);assertArrayEquals(a.tiers,b.tiers);assertArrayEquals(new int[]{2,3,4},m.counters);assertEquals(10_000,Arrays.stream(a.tiers).sum());assertEquals(10_000,a.completed);}
    @Test void ultraOnlyPausesOtherPity(){var m=model();m.enabled=new boolean[]{false,false,false,true,false};m.counters=new int[]{49,179,349};var r=PullSimulation.run(m,1000,10,1);assertEquals(1000,r.tiers[3]);assertEquals(49,r.endingPity[0]);assertEquals(349,r.endingPity[2]);}
    @Test void commonOnlyDoesNotForceRare(){var m=model();m.enabled=new boolean[]{true,false,false,false,false};var r=PullSimulation.run(m,1000,10,1);assertEquals(1000,r.tiers[0]);assertEquals(0,r.tiers[1]);}
    @Test void missingEnabledTierStopsSimulation(){var m=model();m.pools.get(4).clear();var r=PullSimulation.run(m,1000,1,1);assertFalse(r.valid);assertEquals(0,r.completed);m.enabled[4]=false;assertTrue(PullSimulation.run(m,1000,1,1).valid);}
    @Test void pityTriggersUseTheGameplayRules(){var m=model();m.weights=new double[]{100,0,0,0,0};m.limits=new int[]{3,5,8};var r=PullSimulation.run(m,8,1,1);assertEquals(1,r.pity[2]);assertTrue(r.pity[0]>0);assertTrue(r.pity[1]>0);}
    @Test void fiftyFiftyGuaranteesAndShinyFrequency(){var m=model();m.enabled=new boolean[]{false,false,false,false,true};m.fiftyTier=4;m.pools.get(4).clear();for(boolean featured:List.of(true,false)){var c=new PullSimulation.Choice();c.id="mon"+featured;c.label=c.id;c.pokemon=true;c.featured=featured;c.shiny=5;m.pools.get(4).add(c);}var r=PullSimulation.run(m,100_000,1,45);assertTrue(Math.abs(r.wins*1.0/(r.wins+r.losses)-.5)<.015);assertTrue(Math.abs(r.shiny/100_000.0-.05)<.005);assertTrue(r.guaranteedFeatured>=r.losses-1);assertTrue(r.featured>65_000&&r.featured<68_000);}
    @Test void quantitiesAreCountedWithoutGivingItems(){var m=model();m.enabled=new boolean[]{true,false,false,false,false};m.pools.get(0).getFirst().min=3;m.pools.get(0).getFirst().max=6;var r=PullSimulation.run(m,1000,1,3);assertTrue(r.rows.getFirst().quantity>=3000&&r.rows.getFirst().quantity<=6000);assertEquals(1000,r.items);}
    @Test void limitsRejectOversizedWork(){assertThrows(IllegalArgumentException.class,()->PullSimulation.run(model(),100_001,1,0));assertThrows(IllegalArgumentException.class,()->PullSimulation.run(model(),1000,7,0));}
}
