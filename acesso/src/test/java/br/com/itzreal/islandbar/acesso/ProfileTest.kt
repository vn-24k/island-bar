package br.com.itzreal.islandbar.acesso
import org.junit.Assert.*
import org.junit.Test

class ProfileTest {
    @Test fun ignorePersonalAndOtherUsers() {
        val data = "UserInfo{0:Owner:c13} running\nUserInfo{10:Office:1030} running\nUserInfo{14:Space:1000}\nUserInfo{16:Perfil:10a0}"
        assertEquals(listOf(WorkUser(10,false), WorkUser(16,true)),managedUsers(data))
    }
    @Test fun insideWorkProfileKeepsLocalApps() {
        val work = listOf(Entry(12, BAR, "IslandBar", "bar"))
        assertEquals(work, catalog(12,work,"",true))
        assertTrue(catalog(12,work,"").isEmpty())
    }
    @Test fun ignoreDetailsAndInvalidEntries() {
        val raw = "ab.cd/.Main\nab.cd/.Second\nxy.test/android.app.AppDetailsActivity\nother/.Main;echo\nbad"
        assertEquals(listOf("ab.cd/.Main"), launchers(raw))
    }
}
