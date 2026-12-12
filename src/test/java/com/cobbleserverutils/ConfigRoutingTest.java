package com.cobbleserverutils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class ConfigRoutingTest {
    @TempDir Path temp;
    @Test void consolidatedSettingsSurviveMigrationSaveAndRestart() throws Exception {
        Path root=Files.createDirectory(temp.resolve("config")),folder=Files.createDirectory(root.resolve("cobblegacha"));
        for(String name:List.of("cobblegacha-auto-shop.json","cobblegacha-shop.json","cobblegacha-potential-prism.json")){
            Files.writeString(folder.resolve(name),"saved-config");Files.writeString(root.resolve(name),"legacy-config");
        }
        ConfigFiles56.prepare(root);
        for(String name:List.of("cobblegacha-auto-shop.json","cobblegacha-shop.json","cobblegacha-potential-prism.json")){
            Path route=ConfigFiles56.relocate(root.resolve(name));assertEquals(folder.resolve(name),route);
            assertEquals("saved-config",Files.readString(route));Files.writeString(route,"750-limit-10");assertFalse(Files.exists(root.resolve(name)));
        }
        var prepared=ConfigFiles56.class.getDeclaredField("prepared");prepared.setAccessible(true);((Set<?>)prepared.get(null)).clear();
        ConfigFiles56.prepare(root);
        assertEquals("750-limit-10",Files.readString(ConfigFiles56.relocate(root.resolve("cobblegacha-auto-shop.json"))));
        try(var files=Files.list(folder.resolve("legacy-conflicts"))){assertEquals(3,files.count());}
    }
}
