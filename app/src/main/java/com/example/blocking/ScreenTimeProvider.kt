package com.example.blocking

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import com.example.data.model.AppCategory
import com.example.data.model.AppRuleEntity
import com.example.data.model.AppUsageStat
import com.example.data.model.InstalledAppInfo
import com.example.data.model.ScreenTimeSummary
import java.util.Calendar

class ScreenTimeProvider(private val context: Context) {

    fun defaultCategoryFor(packageName: String): AppCategory {
        val lower = packageName.lowercase()
        return when {
            lower.contains("docs") ||
                lower.contains("notion") ||
                lower.contains("obsidian") ||
                lower.contains("anki") ||
                lower.contains("duolingo") ||
                lower.contains("kindle") ||
                lower.contains("slack") ||
                lower.contains("calendar") ||
                lower.contains("keep") ||
                lower.contains("office") ||
                lower.contains("adobe") ||
                lower.contains("github") ||
                lower.contains("coursera") ||
                lower.contains("khan") ||
                lower.contains("wikipedia") ||
                lower.contains("todoist") ||
                lower.contains("focus") -> AppCategory.FOCUSED

            lower.contains("instagram") ||
                lower.contains("tiktok") ||
                lower.contains("musically") ||
                lower.contains("youtube") ||
                lower.contains("facebook") ||
                lower.contains("twitter") ||
                lower.contains("reddit") ||
                lower.contains("snapchat") ||
                lower.contains("netflix") ||
                lower.contains("twitch") ||
                lower.contains("discord") ||
                lower.contains("pinterest") ||
                lower.contains("threads") ||
                lower.contains("game") -> AppCategory.DISTRACTED

            else -> AppCategory.NEUTRAL
        }
    }

    fun queryInstalledLauncherApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isEmergencyExcluded = EmergencyPackages.isNeverBlockable(context, pkg)
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(compareBy<InstalledAppInfo> { it.isEmergencyExcluded }.thenBy { it.label.lowercase() })
    }

    fun queryUsageTodayMillisByPackage(): Map<String, Long> {
        if (!PermissionHelper.hasUsageAccess(context)) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
        }.getOrDefault(emptyList())

        val totals = mutableMapOf<String, Long>()
        for (item in stats) {
            if (item.totalTimeInForeground <= 0L) continue
            totals[item.packageName] = (totals[item.packageName] ?: 0L) + item.totalTimeInForeground
        }
        return totals
    }

    fun loadScreenTimeSummary(existingRules: Map<String, AppRuleEntity>): ScreenTimeSummary {
        val hasPerm = PermissionHelper.hasUsageAccess(context)
        if (!hasPerm) return ScreenTimeSummary(hasUsagePermission = false)

        val pm = context.packageManager
        val homePkgs = EmergencyPackages.getHomeLauncherPackages(context)
        val usageMap = queryUsageTodayMillisByPackage()

        val items = usageMap.entries
            .filter { (pkg, millis) ->
                millis >= 60_000L &&
                    pkg != context.packageName &&
                    pkg !in homePkgs &&
                    !EmergencyPackages.isNeverBlockable(context, pkg)
            }
            .map { (pkg, millis) ->
                val rule = existingRules[pkg]
                val label = rule?.appLabel ?: runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(pkg.substringAfterLast("."))
                val category = rule?.let { AppCategory.safeValueOf(it.category) } ?: defaultCategoryFor(pkg)
                AppUsageStat(
                    packageName = pkg,
                    appLabel = label,
                    minutesToday = (millis / 60_000L).toInt(),
                    category = category,
                    dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0,
                    isBlockedDuringFocus = rule?.isBlockedDuringFocus ?: false
                )
            }
            .sortedByDescending { it.minutesToday }

        return ScreenTimeSummary(
            apps = items,
            focusedMinutes = items.filter { it.category == AppCategory.FOCUSED }.sumOf { it.minutesToday },
            distractedMinutes = items.filter { it.category == AppCategory.DISTRACTED }.sumOf { it.minutesToday },
            neutralMinutes = items.filter { it.category == AppCategory.NEUTRAL }.sumOf { it.minutesToday },
            hasUsagePermission = true
        )
    }
}
