package com.cobbleserverutils.machine;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class MachineModeTest {
    @Test void onlyOperatorsCanSwitchUiCabinetsAndUserModeRequiresPin() {
        var m=new MachineLedger();var op=UUID.randomUUID();m.configure(op,true,MachineLedger.Mode.GACHA_UI,"");
        assertThrows(SecurityException.class,()->m.changeMode(op,false,MachineLedger.Mode.ADMIN,""));
        assertThrows(IllegalArgumentException.class,()->m.changeMode(op,true,MachineLedger.Mode.USER,"bad"));
        assertEquals(MachineLedger.Mode.GACHA_UI,m.mode);
        m.changeMode(op,true,MachineLedger.Mode.USER,"7891");assertTrue(m.ownerPin(op,"7891"));
    }
    @Test void switchingDoesNotDestroyAnyEscrow() {
        var m=new MachineLedger();var op=UUID.randomUUID();m.configure(op,true,MachineLedger.Mode.GACHA_UI,"");
        m.proceeds=1;assertThrows(IllegalStateException.class,()->m.changeMode(op,true,MachineLedger.Mode.ADMIN,""));
        assertEquals(1,m.proceeds);m.proceeds=0;
        var reward=new MachineLedger.Reward();reward.stock.add("valuable");m.rewards.add(reward);
        assertThrows(IllegalStateException.class,()->m.changeMode(op,true,MachineLedger.Mode.ADMIN,""));
        assertEquals("valuable",reward.stock.getFirst());reward.stock.clear();
        m.changeMode(op,true,MachineLedger.Mode.ADMIN,"");assertEquals(MachineLedger.Mode.ADMIN,m.mode);
    }
}
