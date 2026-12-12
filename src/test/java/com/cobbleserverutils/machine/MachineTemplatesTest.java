package com.cobbleserverutils.machine;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class MachineTemplatesTest {
    @TempDir Path config;
    @Test void privateTemplatesCannotBeReadByAnotherPlayerAndSharedWritesRequireOp() throws Exception {
        var store=new MachineTemplates(config);var owner=UUID.randomUUID();var other=UUID.randomUUID();
        var machine=new MachineLedger();machine.configure(owner,false,MachineLedger.Mode.USER,"4832");
        var reward=new MachineLedger.Reward();reward.payload="item";reward.stock.add("real-stock");machine.rewards.add(reward);
        store.save(owner,false,"4832",machine,"my_machine",false);
        assertEquals(List.of("my_machine"),store.list(owner,false));assertTrue(store.list(other,false).isEmpty());
        assertThrows(java.io.IOException.class,()->store.load(other,false,"my_machine",false));
        assertTrue(store.load(owner,false,"my_machine",false).rewards.getFirst().stock.isEmpty());
        assertThrows(SecurityException.class,()->store.save(owner,false,"4832",machine,"shared",true));
        store.save(owner,true,"",machine,"shared",true);
        assertEquals(1,store.load(other,false,"shared",true).rewards.size());
        assertThrows(SecurityException.class,()->store.delete(other,false,"shared",true));
        assertThrows(IllegalArgumentException.class,()->store.save(owner,false,"4832",machine,"../escape",false));
    }
}
