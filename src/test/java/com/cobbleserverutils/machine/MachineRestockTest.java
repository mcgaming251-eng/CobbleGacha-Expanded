package com.cobbleserverutils.machine;

import org.junit.jupiter.api.Test;
import com.google.gson.Gson;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class MachineRestockTest {
    private static long time(String value){return Instant.parse(value).toEpochMilli();}
    private static MachineLedger admin(){var l=new MachineLedger();l.configure(UUID.randomUUID(),true,MachineLedger.Mode.ADMIN,"");l.payment="token";var r=new MachineLedger.Reward();r.payload="reward";l.rewards.add(r);return l;}
    @Test void limitedStockIsReservedOnceRefundedOnFailureAndExhausts() {
        var l=admin();var r=l.rewards.getFirst();l.setSupply(r,2,"NONE",0);
        var first=l.reserve(UUID.randomUUID(),0,0);assertEquals(1,r.remaining);l.cancel(first);assertEquals(2,r.remaining);
        for(int i=0;i<2;i++){var prize=l.reserve(UUID.randomUUID(),0,0);l.collected(prize);}
        assertEquals(0,l.preview().getFirst().remaining());assertEquals(0,l.preview().getFirst().probability());
        assertThrows(IllegalStateException.class,()->l.reserve(UUID.randomUUID(),0,0));
        l.restock(r,100);assertEquals(2,r.remaining);
        l.setSupply(r,-1,"DAILY",0);assertEquals(-1,l.preview().getFirst().remaining());assertEquals("NONE",r.restock);
    }
    @Test void calendarSchedulesAndOfflineCatchupResetRatherThanAccumulate() {
        var now=time("2028-02-29T13:25:00Z");
        assertEquals(time("2028-03-01T00:00:00Z"),MachineLedger.nextReset(now,"DAILY"));
        assertEquals(time("2028-03-01T00:00:00Z"),MachineLedger.nextReset(now,"MONTHLY"));
        assertEquals(time("2028-03-06T00:00:00Z"),MachineLedger.nextReset(now,"WEEKLY"));
        var l=admin();var r=l.rewards.getFirst();l.setSupply(r,8,"MONTHLY",now);r.remaining=0;
        assertFalse(l.refreshStock(time("2028-02-29T23:59:59Z")));
        assertTrue(l.refreshStock(time("2028-06-15T00:00:00Z")));assertEquals(8,r.remaining);assertEquals(time("2028-07-01T00:00:00Z"),r.nextRestock);
        var gson=new Gson();var loaded=gson.fromJson(gson.toJson(l),MachineLedger.class);assertEquals(r.nextRestock,loaded.rewards.getFirst().nextRestock);
    }
    @Test void userStockCannotBeGeneratedAndTemplatesResetCountersOnly() {
        var user=new MachineLedger();user.configure(UUID.randomUUID(),false,MachineLedger.Mode.USER,"1234");var reward=new MachineLedger.Reward();user.rewards.add(reward);
        assertThrows(SecurityException.class,()->user.setSupply(reward,20,"DAILY",0));assertThrows(SecurityException.class,()->user.restock(reward,0));
        var l=admin();var r=l.rewards.getFirst();l.setSupply(r,10,"WEEKLY",time("2026-11-15T00:00:00Z"));r.remaining=2;
        var t=l.template();assertEquals(10,t.rewards.getFirst().remaining);assertEquals("WEEKLY",t.rewards.getFirst().restock);assertEquals(0,t.rewards.getFirst().nextRestock);assertEquals(2,r.remaining);
        var old=new Gson().fromJson("{\"payload\":\"old-reward\"}",MachineLedger.Reward.class);assertEquals(-1,old.limit);assertEquals(-1,old.remaining);assertEquals("NONE",old.restock);
    }
}
