package mg.tahiry

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelTest {
    @Test fun levels() {
        assertEquals("Mpianatra", levelName(0))
        assertEquals("Mpikaroka", levelName(500))
        assertEquals("Raiamandreny", levelName(99999))
    }
}
