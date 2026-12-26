package com.thumbmiles.app.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

class SwitchRulesTest {
    private val rules = SwitchRules()

    @Test
    fun `it is on only while a feed is open`() {
        assertEquals(SwitchTo.Nothing, rules.decide(isFeedOpen = false, 0, isOn = false, 1_000))
        assertEquals(SwitchTo.On, rules.decide(isFeedOpen = true, 1_400, isOn = false, 1_500))
        assertEquals(SwitchTo.Nothing, rules.decide(isFeedOpen = true, 1_400, isOn = true, 2_000))
        assertEquals(SwitchTo.Off, rules.decide(isFeedOpen = false, 2_400, isOn = true, 2_500))
        assertEquals(SwitchTo.Nothing, rules.decide(isFeedOpen = false, 2_400, isOn = false, 3_000))
        assertEquals(SwitchTo.On, rules.decide(isFeedOpen = true, 3_400, isOn = false, 3_500))
    }

    @Test
    fun `a late usage log doesn't switch it back on over the bank`() {
        rules.decide(isFeedOpen = true, 1_000, isOn = true, 5_000)
        rules.onLeftEarly(5_200)
        assertEquals(SwitchTo.Nothing, rules.decide(isFeedOpen = true, 1_000, isOn = false, 5_500))
        assertEquals(SwitchTo.Nothing, rules.decide(isFeedOpen = false, 5_150, isOn = false, 6_000))
        assertEquals(SwitchTo.On, rules.decide(isFeedOpen = true, 7_000, isOn = false, 7_100))
    }

    @Test
    fun `it recovers if something only passed over the feed`() {
        rules.onLeftEarly(5_200)
        assertEquals(SwitchTo.On, rules.decide(isFeedOpen = true, 1_000, isOn = false, 10_300))
    }

    @Test
    fun `the user switching it off is respected`() {
        rules.decide(isFeedOpen = true, 1_000, isOn = true, 2_000)
        assertEquals(SwitchTo.UserTurnedOff, rules.decide(isFeedOpen = true, 1_000, isOn = false, 2_500))
    }
}
