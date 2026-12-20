package az.elmnas.mykids

import az.elmnas.mykids.data.Panels
import az.elmnas.mykids.data.TopButtons
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelsTest {
    @Test
    fun settingsIsAlwaysLastIcon() {
        // Старая настройка 1.0.3–1.0.6: «Настройки» выключены и стоят в середине
        val l = TopButtons.layout("visits,-settings,illnesses,pdf,backup")
        assertEquals(listOf(TopButtons.VISITS, TopButtons.ILLNESSES, TopButtons.SETTINGS), l.icons)
        assertEquals(listOf(TopButtons.PDF, TopButtons.BACKUP), l.menu)
        assertEquals(TopButtons.SETTINGS to true, TopButtons.parse("-settings,visits").last())
    }

    @Test
    fun defaultTopBarLooksAsBefore() {
        assertEquals(listOf(TopButtons.VISITS, TopButtons.ILLNESSES, TopButtons.SETTINGS), TopButtons.layout(TopButtons.DEFAULT).icons)
    }

    @Test
    fun homeTabFirstAndAtLeastTwo() {
        assertEquals(listOf(Panels.HOME, Panels.VACCINES), Panels.visibleTabs("-growth,vaccines,-home,-moments"))
        assertEquals(listOf(Panels.HOME, Panels.GROWTH), Panels.visibleTabs("-growth,-vaccines,-moments"))
    }
}
