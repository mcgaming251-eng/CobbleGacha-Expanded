package com.cobbleserverutils.economy;

import java.nio.file.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class AdminAccountsTest {
    @TempDir Path directory;
    private static final String PASSWORD="Test-only account passphrase 123!";
    private static AdminAccounts.View view(AdminAccounts accounts)throws Exception{return accounts.run(new AdminAccounts.Request("LIST",null,null,null,null,null),"recovery-token");}
    private static void save(AdminAccounts accounts,String name,String password,boolean enabled)throws Exception{
        accounts.run(new AdminAccounts.Request("SAVE",name,password,enabled,view(accounts).revision(),"Account test"),"recovery-token");
    }
    @Test void hashesPersistAndPublicViewsNeverExposeSecrets() throws Exception {
        var accounts=new AdminAccounts(directory);save(accounts,"Admin",PASSWORD,true);
        String saved=Files.readString(directory.resolve("web-admin-users.json"));
        assertFalse(saved.contains(PASSWORD));assertTrue(saved.contains("600000"));assertFalse(view(accounts).toString().contains("hash"));
        var audit=Files.readString(directory.resolve("web-admin-security.jsonl"));assertFalse(audit.contains(PASSWORD));assertTrue(audit.contains("Account test"));
        var reopened=new AdminAccounts(directory);assertTrue(reopened.hasEnabled());
        var login=reopened.login(new AdminAccounts.Login("ADMIN",PASSWORD),"unit-test");
        assertEquals("admin",reopened.identity("Bearer "+login.get("token")));
        assertThrows(AdminAccounts.Denied.class,()->reopened.login(new AdminAccounts.Login("admin","wrong"),"unit-test"));
    }
    @Test void passwordChangesRevokeSessionsAndLastAdminCannotBeRemoved() throws Exception {
        var accounts=new AdminAccounts(directory);save(accounts,"admin",PASSWORD,true);
        var login=accounts.login(new AdminAccounts.Login("admin",PASSWORD),"unit-test");String bearer="Bearer "+login.get("token");
        save(accounts,"admin",PASSWORD+"new",true);assertNull(accounts.identity(bearer));
        assertThrows(IllegalArgumentException.class,()->save(accounts,"admin","",false));
        assertThrows(IllegalArgumentException.class,()->accounts.run(new AdminAccounts.Request("DELETE","admin",null,null,view(accounts).revision(),"Test"),"recovery-token"));
        var current=accounts.login(new AdminAccounts.Login("admin",PASSWORD+"new"),"unit-test");accounts.logout("Bearer "+current.get("token"));assertNull(accounts.identity("Bearer "+current.get("token")));
    }
    @Test void staleEditsAndShortPasswordsFailWithoutChangingAccounts() throws Exception {
        var accounts=new AdminAccounts(directory);String before=view(accounts).revision();
        assertThrows(IllegalArgumentException.class,()->save(accounts,"admin","short",true));assertEquals(before,view(accounts).revision());
        save(accounts,"admin",PASSWORD,true);
        assertThrows(IllegalArgumentException.class,()->accounts.run(new AdminAccounts.Request("SAVE","other",PASSWORD,true,before,"Test"),"recovery-token"));
        assertEquals(1,view(accounts).users().size());
    }
    @Test void repeatedFailuresThrottleAndSessionsExpire() throws Exception {
        class TestClock extends Clock {long now=1_000;public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return this;}public Instant instant(){return Instant.ofEpochMilli(now);}}
        var clock=new TestClock();var accounts=new AdminAccounts(directory,clock);save(accounts,"admin",PASSWORD,true);
        for(int i=0;i<5;i++)assertThrows(AdminAccounts.Denied.class,()->accounts.login(new AdminAccounts.Login("admin","wrong"),"unit-test"));
        assertThrows(AdminAccounts.Limited.class,()->accounts.login(new AdminAccounts.Login("admin",PASSWORD),"unit-test"));
        clock.now+=60_001;var login=accounts.login(new AdminAccounts.Login("admin",PASSWORD),"unit-test");String bearer="Bearer "+login.get("token");assertEquals("admin",accounts.identity(bearer));
        clock.now+=8*60*60*1000L;assertNull(accounts.identity(bearer));
    }
}
