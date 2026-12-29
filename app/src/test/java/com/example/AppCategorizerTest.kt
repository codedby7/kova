package com.example

import com.example.data.AppCategorizer
import com.example.data.AppCategory
import com.example.data.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Corpus for [AppCategorizer.classify]. Regression cases for the reported
 * bugs: payment apps and call/dialer apps landing in Productivity, and
 * substring false positives ("phone" inside "PhonePe", "pay" in "payday").
 *
 * Note: plain JVM tests have Build.VERSION.SDK_INT == 0, so the OS-category
 * branch is inactive here; the strong-signal tiers run before it anyway.
 */
class AppCategorizerTest {

    private fun classify(label: String, pkg: String): AppCategory =
        AppCategorizer.classify(
            InstalledApp(
                label = label,
                packageName = pkg,
                activityName = "MainActivity",
                osCategory = -1,
                category = AppCategory.MORE,
            )
        )

    @Test
    fun paymentAppsAreFinance() {
        assertEquals(AppCategory.FINANCE, classify("PhonePe", "com.phonepe.app"))
        assertEquals(AppCategory.FINANCE, classify("Google Pay", "com.google.android.apps.nbu.files"))
        assertEquals(AppCategory.FINANCE, classify("Paytm", "net.one97.paytm"))
        assertEquals(AppCategory.FINANCE, classify("Axis Bank", "com.axis.bank.mobile"))
        assertEquals(AppCategory.FINANCE, classify("Google Wallet", "com.google.android.apps.walletnfcrel"))
        assertEquals(AppCategory.FINANCE, classify("BHIM UPI", "in.marvolo.bhimupi"))
    }

    @Test
    fun callingAppsAreCommunication() {
        assertEquals(AppCategory.COMMUNICATION, classify("Truecaller", "com.truecaller"))
        assertEquals(AppCategory.COMMUNICATION, classify("Phone", "com.samsung.android.dialer"))
        assertEquals(AppCategory.COMMUNICATION, classify("Meet", "com.google.android.apps.meetings"))
        assertEquals(AppCategory.COMMUNICATION, classify("WhatsApp", "com.whatsapp"))
        assertEquals(AppCategory.COMMUNICATION, classify("Telegram", "org.telegram.messenger"))
    }

    @Test
    fun gamesBeatGenericWords() {
        assertEquals(AppCategory.GAMES, classify("PUBG Mobile", "com.tencent.ig"))
        assertEquals(AppCategory.GAMES, classify("Call of Duty", "com.activision.callofduty.shooter"))
        assertEquals(AppCategory.GAMES, classify("Chess", "com.chess"))
    }

    @Test
    fun substringTrapsDoNotMisfire() {
        // "pay" must not fire inside "payday"; "phone" must not fire inside "phonepe".
        assertEquals(AppCategory.MORE, classify("Payday Hero", "com.example.paydayhero"))
        assertEquals(AppCategory.FINANCE, classify("PhonePe", "com.phonepe.app"))
    }

    @Test
    fun otherCategoriesStillWork() {
        assertEquals(AppCategory.PRODUCTIVITY, classify("Gmail", "com.google.android.gm"))
        assertEquals(AppCategory.PRODUCTIVITY, classify("Calculator", "com.android.calculator2"))
        assertEquals(AppCategory.PRODUCTIVITY, classify("Keep Notes", "com.google.android.keep"))
        assertEquals(AppCategory.MEDIA, classify("Spotify", "com.spotify.music"))
        assertEquals(AppCategory.MEDIA, classify("YouTube", "com.google.android.youtube"))
        assertEquals(AppCategory.UTILITIES, classify("Chrome", "com.android.chrome"))
        assertEquals(AppCategory.UTILITIES, classify("Maps", "com.google.android.apps.maps"))
        assertEquals(AppCategory.MORE, classify("Zyxwq Travel Planner", "com.example.zzz"))
    }
}
