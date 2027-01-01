package com.example.blocking

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telecom.TelecomManager

/**
 * Packages that must NEVER be blocked — even in Strict Mode.
 * Covers phone calls, emergency dialers, contacts, telecom, and system safety UI.
 */
object EmergencyPackages {
    private val staticSafePackages = setOf(
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.server.telecom",
        "com.android.phone",
        "com.android.incallui",
        "com.google.android.apps.safetyhub",
        "com.android.emergency",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.samsung.android.dialer",
        "com.samsung.android.incallui",
        "com.samsung.android.app.contacts",
        "com.samsung.android.forest",
        "com.miui.securitycenter",
        "com.android.settings",
        "com.android.systemui",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "android"
    )

    fun isNeverBlockable(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return true
        if (packageName == context.packageName) return true
        if (packageName in staticSafePackages) return true

        val lower = packageName.lowercase()
        if (lower.contains("dialer") ||
            lower.contains("telecom") ||
            lower.contains("emergency") ||
            lower.contains("incallui") ||
            lower.contains("safetyhub") ||
            lower.contains(".phone") ||
            lower.contains("contacts")
        ) {
            return true
        }

        // Dynamic check against system default dialer
        val defaultDialer = runCatching {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            tm?.defaultDialerPackage
        }.getOrNull()
        if (packageName == defaultDialer) return true

        // Dynamic check for any package handling emergency/dial intents
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911"))
        val resolved = runCatching {
            context.packageManager.queryIntentActivities(dialIntent, 0)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        }.getOrDefault(emptySet())
        if (packageName in resolved) return true

        return false
    }

    fun getHomeLauncherPackages(context: Context): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        return runCatching {
            context.packageManager.queryIntentActivities(homeIntent, 0)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        }.getOrDefault(emptySet())
    }
}
