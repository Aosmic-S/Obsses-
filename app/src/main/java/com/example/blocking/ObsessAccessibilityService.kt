package com.example.blocking

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.ObsessApp
import com.example.data.model.ChannelMode
import com.example.data.model.DateKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class ObsessAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastBlockTriggerMillis: Long = 0L

    private val browserUrlBarIds = listOf(
        "com.android.chrome:id/url_bar",
        "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
        "com.microsoft.emmx:id/url_bar",
        "com.brave.browser:id/url_bar",
        "com.sec.android.app.sbrowser:id/location_bar_edit_text",
        "com.opera.browser:id/url_field"
    )

    private val browserPackages = setOf(
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.sec.android.app.sbrowser",
        "com.opera.browser"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val root = rootInActiveWindow
        val pkg = root?.packageName?.toString()?.takeIf { it.isNotBlank() }
            ?: event.packageName?.toString()
            ?: return

        // CRITICAL SAFETY: Calls, emergency dialers, contacts, system UI & Obsess itself are NEVER blocked
        if (EmergencyPackages.isNeverBlockable(this, pkg)) return
        if (BlockOverlayActivity.isVisible) return

        val isHomeLauncher = pkg in EmergencyPackages.getHomeLauncherPackages(this)
        val snapshotTime = System.currentTimeMillis()
        if (snapshotTime - lastBlockTriggerMillis < 800L) return

        // Extract lightweight cues synchronously before switching coroutine
        val urlText = if (!isHomeLauncher && pkg in browserPackages && root != null) extractBrowserUrl(root) else null
        val isYouTube = !isHomeLauncher && pkg == "com.google.android.youtube"
        val isInstagram = !isHomeLauncher && pkg == "com.instagram.android"
        val ytSignals = if (isYouTube && root != null) inspectYouTubeSignals(root) else null
        val igReelsActive = isInstagram && root != null && inspectInstagramReels(root)

        scope.launch {
            val app = applicationContext as? ObsessApp ?: return@launch
            val repo = app.container.repository
            val prefs = repo.preferencesStore.current()
            val rules = repo.appRuleDao.getAllRules().associateBy { it.packageName }
            val rule = rules[pkg]

            val now = System.currentTimeMillis()
            val timerFocusActive = prefs.activeFocusEndMillis > now
            val stopwatchFocusActive = prefs.stopwatchRunning
            val activeSchedule = repo.scheduleDao.getEnabledSchedules().firstOrNull { isScheduleActiveNow(it) }
            val blockSessionActive = timerFocusActive || stopwatchFocusActive || activeSchedule != null || prefs.alwaysBlockSelectedApps
            val isStrictNow = (timerFocusActive && prefs.activeFocusStrict) || activeSchedule?.strictMode == true

            val sessionReason = when {
                timerFocusActive -> {
                    val minsLeft = ((prefs.activeFocusEndMillis - now) / 60_000L).toInt().coerceAtLeast(1)
                    "Focus Lock active • ${minsLeft}m remaining"
                }
                stopwatchFocusActive -> {
                    val segSecs = if (prefs.stopwatchSegmentStartMillis > 0L) {
                        (now - prefs.stopwatchSegmentStartMillis) / 1000L
                    } else 0L
                    val elapsedMins = ((prefs.stopwatchAccumulatedSeconds + segSecs) / 60L).toInt()
                    "Stopwatch Focus active • ${elapsedMins}m elapsed"
                }
                activeSchedule != null -> "${activeSchedule.name} is active"
                else -> "Always-Block is enabled for selected apps"
            }

            // 0. Home Screen Lock (blocks launcher when enabled during active session / schedule / always-block)
            if (isHomeLauncher) {
                if (prefs.blockHomeScreen && blockSessionActive) {
                    triggerBlock(
                        appName = BlockOverlayActivity.HOME_SCREEN_LABEL,
                        reason = sessionReason,
                        isStrict = isStrictNow,
                        goBack = false
                    )
                }
                return@launch
            }

            // 1. Selected Apps Block (Focus Lock Timer, Stopwatch, Study/Sleep Schedule, or Always-Block 24/7)
            if (blockSessionActive && rule?.isBlockedDuringFocus == true) {
                triggerBlock(
                    appName = rule.appLabel,
                    reason = sessionReason,
                    isStrict = isStrictNow,
                    goBack = false
                )
                return@launch
            }

            // 2. Daily app limit check
            if (rule != null && rule.dailyLimitMinutes > 0 && PermissionHelper.hasUsageAccess(this@ObsessAccessibilityService)) {
                val usedMillis = app.container.screenTimeProvider.queryUsageTodayMillisByPackage()[pkg] ?: 0L
                val usedMins = (usedMillis / 60_000L).toInt()
                if (usedMins >= rule.dailyLimitMinutes) {
                    triggerBlock(
                        appName = rule.appLabel,
                        reason = "Daily limit reached ($usedMins / ${rule.dailyLimitMinutes} min)",
                        isStrict = true,
                        goBack = false
                    )
                    return@launch
                }
            }

            // 3. Website domain blocking
            if (!urlText.isNullOrBlank()) {
                val lowerUrl = urlText.lowercase(Locale.US)
                val domains = repo.blockedDomainDao.getEnabledDomains()
                val hit = domains.firstOrNull { lowerUrl.contains(it.domain.lowercase(Locale.US)) }
                if (hit != null) {
                    triggerBlock(
                        appName = hit.domain,
                        reason = "Distracting website blocked by Obsess",
                        isStrict = prefs.activeFocusStrict,
                        goBack = false
                    )
                    return@launch
                }
            }

            // 4. YouTube Shorts & Channel rules (blocklist or allow-only)
            if (isYouTube && ytSignals != null) {
                if (prefs.blockShorts && ytSignals.isShortsVisible) {
                    triggerBlock(
                        appName = "YouTube Shorts",
                        reason = "Shorts blocker is enabled",
                        isStrict = false,
                        goBack = true
                    )
                    return@launch
                }

                val enabledChannels = repo.blockedChannelDao.getEnabledChannels()
                    .map { it.channelName.trim().lowercase(Locale.US) }
                    .filter { it.isNotBlank() }

                if (ytSignals.detectedChannelName != null && enabledChannels.isNotEmpty()) {
                    val detected = ytSignals.detectedChannelName.lowercase(Locale.US)
                    val matched = enabledChannels.any { detected.contains(it) || it.contains(detected) }
                    when (prefs.channelMode) {
                        ChannelMode.BLOCK_LIST -> if (matched) {
                            triggerBlock(
                                appName = ytSignals.detectedChannelName,
                                reason = "Blocked YouTube channel",
                                isStrict = false,
                                goBack = true
                            )
                            return@launch
                        }
                        ChannelMode.ALLOW_ONLY -> if (!matched && ytSignals.isWatchScreen) {
                            triggerBlock(
                                appName = ytSignals.detectedChannelName,
                                reason = "Not in your allowed YouTube channels list",
                                isStrict = false,
                                goBack = true
                            )
                            return@launch
                        }
                    }
                }
            }

            // 5. Instagram Reels
            if (prefs.blockReels && igReelsActive) {
                triggerBlock(
                    appName = "Instagram Reels",
                    reason = "Reels blocker is enabled",
                    isStrict = false,
                    goBack = true
                )
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    private fun triggerBlock(appName: String, reason: String, isStrict: Boolean, goBack: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastBlockTriggerMillis < 800L) return
        lastBlockTriggerMillis = now

        if (goBack) {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
        val intent = Intent(this, BlockOverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(BlockOverlayActivity.EXTRA_BLOCKED_NAME, appName)
            putExtra(BlockOverlayActivity.EXTRA_REASON, reason)
            putExtra(BlockOverlayActivity.EXTRA_STRICT, isStrict)
        }
        runCatching { startActivity(intent) }
    }

    private fun extractBrowserUrl(root: AccessibilityNodeInfo): String? {
        for (id in browserUrlBarIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            val text = nodes?.firstOrNull()?.text?.toString()
            if (!text.isNullOrBlank()) return text
        }
        return null
    }

    private data class YouTubeSignals(
        val isShortsVisible: Boolean,
        val isWatchScreen: Boolean,
        val detectedChannelName: String?
    )

    private fun inspectYouTubeSignals(root: AccessibilityNodeInfo): YouTubeSignals {
        val shortIds = listOf(
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_progress_bar"
        )
        val hasShortViewId = shortIds.any { id ->
            !runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull().isNullOrEmpty()
        }

        val watchIds = listOf(
            "com.google.android.youtube:id/player_view",
            "com.google.android.youtube:id/watch_player"
        )
        val isWatchScreen = watchIds.any { id ->
            !runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull().isNullOrEmpty()
        }

        val channelNode = runCatching {
            root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/channel_name")
                ?.firstOrNull()
                ?: root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/owner_text")
                    ?.firstOrNull()
        }.getOrNull()

        var shortTextHit = false
        var detectedChannel = channelNode?.text?.toString()?.trim()?.takeIf { it.isNotBlank() }

        if (!hasShortViewId || (isWatchScreen && detectedChannel == null)) {
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(root)
            var visited = 0
            while (queue.isNotEmpty() && visited < 40) {
                val node = queue.removeFirst()
                visited++
                val desc = node.contentDescription?.toString().orEmpty()
                val text = node.text?.toString().orEmpty()
                if (desc.contains("Like this short", ignoreCase = true) ||
                    desc.contains("Remix this video", ignoreCase = true) ||
                    (desc.equals("Shorts", ignoreCase = true) && node.isSelected)
                ) {
                    shortTextHit = true
                }
                if (detectedChannel == null && desc.startsWith("Go to channel ", ignoreCase = true)) {
                    detectedChannel = desc.removePrefix("Go to channel ").trim().takeIf { it.isNotBlank() }
                }
                if (detectedChannel == null && text.startsWith("@") && text.length in 2..40) {
                    detectedChannel = text.trim()
                }
                for (i in 0 until node.childCount) {
                    node.getChild(i)?.let { queue.add(it) }
                }
            }
        }

        return YouTubeSignals(
            isShortsVisible = hasShortViewId || shortTextHit,
            isWatchScreen = isWatchScreen,
            detectedChannelName = detectedChannel
        )
    }

    private fun inspectInstagramReels(root: AccessibilityNodeInfo): Boolean {
        val reelIds = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container"
        )
        if (reelIds.any { !runCatching { root.findAccessibilityNodeInfosByViewId(it) }.getOrNull().isNullOrEmpty() }) {
            return true
        }
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 30) {
            val node = queue.removeFirst()
            visited++
            val desc = node.contentDescription?.toString().orEmpty()
            if (desc.equals("Reels", ignoreCase = true) && node.isSelected) return true
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return false
    }

    private fun isScheduleActiveNow(schedule: com.example.data.model.ScheduleEntity): Boolean {
        val cal = Calendar.getInstance()
        val bit = DateKeys.dayBitMondayZero(cal)
        if ((schedule.daysMask and (1 shl bit)) == 0) return false
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (schedule.startMinutes <= schedule.endMinutes) {
            nowMins in schedule.startMinutes until schedule.endMinutes
        } else {
            // Overnight schedule (e.g., Sleep 10:30 PM -> 6:30 AM)
            nowMins >= schedule.startMinutes || nowMins < schedule.endMinutes
        }
    }
}
