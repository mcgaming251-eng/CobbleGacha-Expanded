package com.cobbleserverutils.machine;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class MachineLedgerTest {
    private static MachineLedger stocked() {
        var m=new MachineLedger();m.configure(UUID.randomUUID(),false,MachineLedger.Mode.USER,"4831");m.payment="token";
        var r=new MachineLedger.Reward();r.label="Exact custom item";r.payload="components";r.stock.add("exact-stack-a");r.stock.add("exact-stack-b");m.rewards.add(r);return m;
    }
    @Test void setupAndPinRequireOwnerOrOperator() {
        var m=new MachineLedger();var owner=UUID.randomUUID();
        assertThrows(SecurityException.class,()->m.configure(owner,false,MachineLedger.Mode.ADMIN,""));
        assertThrows(SecurityException.class,()->m.configure(owner,false,MachineLedger.Mode.GACHA_UI,""));
        assertThrows(IllegalArgumentException.class,()->m.configure(owner,false,MachineLedger.Mode.USER,"12"));
        m.configure(owner,false,MachineLedger.Mode.USER,"4921");
        assertFalse(m.mayEdit(owner,false,"1111"));assertFalse(m.mayEdit(UUID.randomUUID(),false,"4921"));
        assertTrue(m.mayEdit(owner,false,"4921"));assertTrue(m.mayEdit(UUID.randomUUID(),true,""));
        m.changePin(owner,false,"4921","5846");assertFalse(m.mayEdit(owner,false,"4921"));assertTrue(m.mayEdit(owner,false,"5846"));
        assertThrows(IllegalStateException.class,()->m.configure(owner,true,MachineLedger.Mode.ADMIN,""));
    }
    @Test void reservationsSurviveRestartAndCannotBeStolenOrRepeated() {
        var m=stocked();var player=UUID.randomUUID();var p=m.reserve(player,100,.5);
        assertEquals(1,m.rewards.getFirst().stock.size());
        var original=m;assertThrows(IllegalStateException.class,()->original.reserve(player,100,.5));
        var json=new Gson();m=json.fromJson(json.toJson(m),MachineLedger.class);
        assertEquals(MachineLedger.Phase.ANIMATING,m.phase(219));assertEquals(MachineLedger.Phase.AWAITING_COLLECTION,m.phase(220));
        var restored=m;assertThrows(SecurityException.class,()->restored.collectible(UUID.randomUUID(),false,220));
        var prize=m.collectible(player,false,220);assertEquals(p.payload,prize.payload);m.collected(prize);
        assertEquals(MachineLedger.Phase.IDLE,m.phase(221));assertThrows(IllegalStateException.class,()->restored.collected(prize));
    }
    @Test void failedPaymentReturnsExactReservedStock() {
        var m=stocked();var before=new ArrayList<>(m.rewards.getFirst().stock);var p=m.reserve(UUID.randomUUID(),0,0);
        m.cancel(p);assertEquals(before,m.rewards.getFirst().stock);assertNull(m.pending);
    }
    @Test void probabilitiesExcludeEmptyStockAndRespectWeights() {
        var m=stocked();var r=new MachineLedger.Reward();r.weight=3;r.stock.add("b");m.rewards.add(r);
        var empty=new MachineLedger.Reward();empty.weight=100;m.rewards.add(empty);
        assertEquals(.25,m.preview().get(0).probability());assertEquals(.75,m.preview().get(1).probability());assertEquals(0,m.preview().get(2).probability());
        assertEquals(r.id,m.reserve(UUID.randomUUID(),0,.9).rewardId);
    }
    @Test void templatesNeverCloneStockSecretsOrPendingRewards() {
        var m=stocked();m.reserve(UUID.randomUUID(),0,0);var template=m.template();var json=new Gson().toJson(template);
        assertNull(template.owner);assertNull(template.pending);assertTrue(template.rewards.getFirst().stock.isEmpty());
        assertEquals(MachineLedger.Mode.UNCONFIGURED,template.mode);assertFalse(json.contains("exact-stack"));
        assertTrue(json.contains("\"pinHash\":\"\""));
        var target=stocked();assertThrows(IllegalStateException.class,()->target.applyTemplate(template,target.owner,true,""));
        target.rewards.getFirst().stock.clear();target.applyTemplate(template,target.owner,true,"");assertTrue(target.rewards.getFirst().stock.isEmpty());
    }
    @Test void adminRewardsHaveUnlimitedStockAndGroupedStatsKeepRanges() {
        var m=new MachineLedger();m.configure(UUID.randomUUID(),true,MachineLedger.Mode.ADMIN,"");m.payment="token";
        var a=new MachineLedger.Reward();a.kind=MachineLedger.Kind.POKEMON;a.payload="exact-pokemon";a.stats.put("HP",10);m.rewards.add(a);
        var b=a.copy();b.stats.put("HP",16);
        assertEquals(new MachineLedger.StatRange(10,16),MachineLedger.ranges(List.of(a,b)).get("HP"));
        assertEquals(-1,m.preview().getFirst().remaining());
        for(int i=0;i<5;i++){var p=m.reserve(UUID.randomUUID(),0,.5);assertEquals("exact-pokemon",p.payload);m.collected(p);}
    }
}
