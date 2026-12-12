package com.cobbleserverutils.machine;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class MachineGroupingTest {
    private MachineWire.Row row(String id,String group,int hp,int attack,int count,double chance) {
        var r=new MachineWire.Row();r.id=id;r.group=group;r.label="Pikachu";r.pokemon=true;r.stats.put("HP",hp);r.stats.put("ATK IV",attack);r.count=count;r.chance=chance;return r;
    }
    @Test void groupedOddsAndRangesCoverAllStockWithoutChangingIndividualStats() {
        var first=row("a","pikachu-standard",10,29,1,.1);
        var second=row("b","pikachu-standard",16,31,1,.2);
        var third=row("c","pikachu-standard",13,30,1,.3);
        var empty=row("d","pikachu-standard",100,0,0,0);
        var independent=row("e","",50,10,1,.4);
        var group=MachineGrouping.rows(List.of(first,second,third,empty,independent));
        assertEquals(2,group.size());assertEquals("10-16",group.getFirst().ranges.get("HP"));assertEquals("29-31",group.getFirst().ranges.get("ATK IV"));
        assertEquals(.6,group.getFirst().chance,1e-9);assertEquals(3,group.getFirst().count);
        assertEquals(10,first.stats.get("HP"));assertEquals(50,group.get(1).stats.get("HP"));
    }
}
