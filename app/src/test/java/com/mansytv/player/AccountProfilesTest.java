package com.mansytv.player;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
public class AccountProfilesTest {
 @Test public void roundTripAndReplace(){AccountProfiles.Profile p=new AccountProfiles.Profile("https://example.com","u","p");List<AccountProfiles.Profile> list=AccountProfiles.save(Collections.emptyList(),p);list=AccountProfiles.save(list,new AccountProfiles.Profile(p.server,p.user,"new"));assertEquals(1,list.size());assertEquals("new",AccountProfiles.parse(AccountProfiles.encode(list)).get(0).password);}
 @Test public void rejectsBroken(){assertTrue(AccountProfiles.parse("invalid").isEmpty());assertTrue(AccountProfiles.parse("[{\"server\":\"file:///x\",\"user\":\"a\",\"password\":\"p\"}]").isEmpty());}
}
