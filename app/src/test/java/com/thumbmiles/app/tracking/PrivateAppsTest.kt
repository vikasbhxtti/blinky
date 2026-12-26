package com.thumbmiles.app.tracking

import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.facts.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateAppsTest {
    private val settings = Settings(
        units = Units.Metric, includeSideways = false, hasSeenIntro = true, meterLimit = 0, reelLimit = 50,
        showCounter = true, showReminders = true, showCheckIns = true,
    )

    @Test
    fun `bank and ID apps are recognised by name or from the list`() {
        assertTrue(settings.pausesFor("com.csam.icici.bank.imobile", "iMobile"))
        assertTrue(settings.pausesFor("com.example.money", "HDFC Bank MobileBanking"))
        assertTrue(settings.pausesFor("com.example.money", "Kotak811 Mobile Banking"))
        assertTrue(settings.pausesFor("com.sbi.lotusintouch", "YONO SBI"))
        assertTrue(settings.pausesFor("in.gov.uidai.mAadhaarPlus", "mAadhaar"))
    }

    @Test
    fun `other apps don't pause anything`() {
        assertFalse(settings.pausesFor("com.instagram.android", "Instagram"))
        assertFalse(settings.pausesFor("com.whatsapp", "WhatsApp"))
        assertFalse(settings.pausesFor("com.phonepe.app", "PhonePe"))
        assertFalse(settings.pausesFor("com.example.games", "Bankrupt Tycoon"))
    }

    @Test
    fun `the user's choice wins, and undoing it leaves nothing behind`() {
        val withPhonePe = settings.withPause("com.phonepe.app", "PhonePe", isPaused = true)
        assertTrue(withPhonePe.pausesFor("com.phonepe.app", "PhonePe"))
        assertEquals(settings, withPhonePe.withPause("com.phonepe.app", "PhonePe", isPaused = false))

        val withoutBank = settings.withPause("com.sbi.lotusintouch", "YONO SBI", isPaused = false)
        assertFalse(withoutBank.pausesFor("com.sbi.lotusintouch", "YONO SBI"))
        assertEquals(settings, withoutBank.withPause("com.sbi.lotusintouch", "YONO SBI", isPaused = true))
    }

    @Test
    fun `nothing pauses when the setting is off`() {
        assertFalse(settings.copy(pauseForPrivateApps = false).pausesFor("com.sbi.lotusintouch", "YONO SBI"))
    }

    @Test
    fun `major banks around the world are recognised by name alone`() {
        val banks = listOf(
            "Chase Mobile", "Bank of America Mobile Banking", "Wells Fargo Mobile", "Citi Mobile®", "U.S. Bank Mobile Banking", "Capital One Mobile",
            "ENBD X", "ADCB", "FAB Mobile", "Mashreq UAE", "UAE PASS",
            "CommBank", "ANZ Plus", "Westpac Bank", "NAB Mobile Banking", "myGov",
            "Revolut", "N26", "Monzo", "Barclays", "Lloyds Bank", "Deutsche Bank Mobile", "Santander", "CaixaBankNow", "BBVA España", "Rabo Banking", "Sparkasse",
            "YONO SBI", "HDFC Bank", "iMobile", "Axis Mobile: UPI, Online Banking", "Kotak811 Mobile Banking", "bob World", "PNB ONE Bank", "DigiLocker",
        )
        assertEquals(emptyList<String>(), banks.filterNot { isBankOrId("com.example.x", it) })
        val others = listOf("Chase the Cat", "Up and Away", "Discover", "Instagram", "WhatsApp", "Embankment Maps", "Liverpool FC", "Gmail")
        assertEquals(emptyList<String>(), others.filter { isBankOrId("com.example.x", it) })
    }
}
