package com.thumbmiles.app.tracking

import com.thumbmiles.app.data.Settings

/** Whether Blinky should switch itself off when this app opens, because it's a bank or ID app or the user chose it. */
fun Settings.pausesFor(packageName: String, label: String): Boolean = pauseForPrivateApps && when (packageName) {
    in pauseApps -> true
    in keepOnApps -> false
    else -> isBankOrId(packageName, label)
}

/** Remembers a choice only where it differs from what would happen anyway. */
fun Settings.withPause(packageName: String, label: String, isPaused: Boolean): Settings {
    val isUsual = isPaused == isBankOrId(packageName, label)
    return copy(
        pauseApps = if (isPaused && !isUsual) pauseApps + packageName else pauseApps - packageName,
        keepOnApps = if (!isPaused && !isUsual) keepOnApps + packageName else keepOnApps - packageName,
    )
}

/** Android has no category for banks, so this goes by names. Payment apps are left to the user, as most work anyway. */
fun isBankOrId(packageName: String, label: String): Boolean =
    packageName in knownBankAndIdApps ||
        packageName.startsWith("in.gov.uidai.") || // Aadhaar
        packageName.lowercase().split('.', '_').any { it.startsWith("bank") || it.endsWith("bank") || it.endsWith("banking") } ||
        label.trim().lowercase() in knownBankNames ||
        bankWord.containsMatchIn(label)

private val bankWord = Regex(
    """\b\w*bank(ing|ieren|a)?\b|\bbanco\b|\bbanque\b|\bbanca\b|\bcaixa\b|\bsparkasse\b|\bcredit union\b""",
    RegexOption.IGNORE_CASE,
)

/** Major banks whose app names don't say "bank". Whole names only, so "Chase" doesn't match "Chase the Cat". */
private val knownBankNames = setOf(
    // USA
    "chase", "chase mobile", "wells fargo", "wells fargo mobile", "citi mobile", "citi mobile®", "capital one",
    "capital one mobile", "schwab mobile", "schwab", "amex", "discover mobile", "pnc mobile", "truist mobile", "ally",
    "usaa mobile", "chime",
    // United Arab Emirates
    "enbd x", "emirates nbd", "adcb", "fab mobile", "mashreq uae", "liv", "liv.", "wio personal", "adib", "uae pass",
    // Australia
    "commbank", "anz", "anz plus", "nab", "westpac", "ing australia", "up", "macquarie", "mygov", "myid",
    // UK and the rest of Europe
    "hsbc uk mobile", "barclays", "monzo", "revolut", "n26", "nationwide", "bunq", "santander", "bbva", "bbva españa", "caixabanknow",
    "ing", "bnp paribas mes comptes", "mes comptes bnp paribas", "abn amro", "intesa sanpaolo mobile", "isybank", "bizum",
    "nordea mobile", "swedbank", "danske mobilbank", "bankid", "itsme", "digid",
    // India
    "yono sbi", "yono lite sbi", "imobile", "bob world", "digilocker", "maadhaar", "aadhaar", "umang", "mparivahan",
)

/** Bank and ID apps recognised by package, in case the phone's language changes the name. */
private val knownBankAndIdApps = setOf(
    "com.sbi.lotusintouch", // YONO SBI
    "com.sbi.SBIFreedomPlus", // YONO Lite SBI
    "com.snapwork.hdfc", // HDFC
    "com.axis.mobile",
    "com.digilocker.android",
    "in.gov.umang.negd.g2c", // UMANG
    "com.nic.mparivahan",
    "com.chase.sig.android",
    "com.infonow.bofa", // Bank of America
    "com.wf.wellsfargomobile",
    "com.citi.citimobile",
    "ae.uaepass.mainapp",
    "com.commbank.netbank",
    "com.anz.android.gomoney",
    "au.com.nab.mobile",
    "org.westpac.bank",
    "com.revolut.revolut",
    "de.number26.android", // N26
    "co.uk.getmondo", // Monzo
)
