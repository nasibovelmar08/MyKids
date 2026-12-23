package az.elmnas.mykids

import az.elmnas.mykids.data.GrowthLog
import az.elmnas.mykids.data.Measurement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GrowthLogTest {

    private val list = listOf(
        Measurement(id = 1, childId = 1, day = 100, heightCm = 100.0, weightKg = 16.0, shoeSize = "26", clothesSize = "104"),
        Measurement(id = 2, childId = 1, day = 200, heightCm = 103.5, shoeSize = "27"),
        Measurement(id = 3, childId = 1, day = 300, weightKg = 17.2),
    )

    @Test
    fun summaryTakesLatestValues() {
        val s = GrowthLog.summary(list)
        assertEquals(103.5, s.height!!.value, 0.001)
        assertEquals(200L, s.height!!.day)
        assertEquals(3.5, s.heightDelta!!, 0.001)
        assertEquals(17.2, s.weight!!.value, 0.001)
        assertEquals(1.2, s.weightDelta!!, 0.001)
        assertEquals("27", s.shoe!!.value)
        assertEquals("104", s.clothes!!.value)
        assertEquals(100L, s.clothes!!.day)
    }

    @Test
    fun emptyListHasNothing() {
        val s = GrowthLog.summary(emptyList())
        assertNull(s.height)
        assertNull(s.heightDelta)
        assertNull(s.shoe)
    }

    @Test
    fun previousForNewAndEditedRecord() {
        assertEquals(3L, GrowthLog.previous(list, day = 400, id = 0)!!.id)
        assertEquals(1L, GrowthLog.previous(list, day = 200, id = 2)!!.id)
        assertNull(GrowthLog.previous(list, day = 100, id = 1))
    }

    @Test
    fun changeComparesWithSameKindOfValue() {
        val c = GrowthLog.change(list, day = 400, id = 0, heightCm = 106.0, weightKg = 18.0)
        assertEquals(2.5, c.heightCm!!, 0.001)
        assertEquals(0.8, c.weightKg!!, 0.001)
        assertNull(GrowthLog.change(list, day = 50, id = 0, heightCm = 99.0, weightKg = null).heightCm)
    }
}
