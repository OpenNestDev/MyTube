package io.github.aedev.flow.notification

import android.content.Context
import androidx.work.WorkManager
import io.github.aedev.flow.data.local.PlayerPreferences
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Keeps the periodic background checks in step with the notification and automatic download
 * switches, wherever they are changed (settings, onboarding, a restored backup). A check nothing
 * wants is cancelled, so Flow is never woken for a result it would throw away.
 */
private const val LEGACY_UPDATE_CHECK_WORK = "update_check_work"

internal object BackgroundCheckScheduler {
    fun alertsWanted(
        notificationsEnabled: Boolean,
        newVideosEnabled: Boolean,
    ): Boolean = notificationsEnabled && newVideosEnabled

    fun autoDownloadWanted(
        enabled: Boolean,
        channels: Set<String>,
    ): Boolean = enabled && channels.isNotEmpty()

    /** The subscription check runs for new video alerts, for automatic channel downloads, or both. */
    fun subscriptionCheckWanted(
        alertsWanted: Boolean,
        autoDownloadWanted: Boolean,
    ): Boolean = alertsWanted || autoDownloadWanted

    /**
     * Runs for the life of the process. The first value only confirms the schedule a previous
     * process left (KEEP, so its timer is not reset); later changes replace it.
     */
    suspend fun follow(
        context: Context,
        preferences: PlayerPreferences,
    ) = coroutineScope {
        launch {
            combine(
                preferences.notificationsEnabled,
                preferences.notifNewVideosEnabled,
                preferences.subscriptionCheckIntervalMinutes,
                preferences.channelAutoDownloadEnabled,
                preferences.autoDownloadChannels,
            ) { enabled, newVideos, minutes, autoEnabled, autoChannels ->
                val wanted = subscriptionCheckWanted(alertsWanted(enabled, newVideos), autoDownloadWanted(autoEnabled, autoChannels))
                if (wanted) minutes else null
            }.distinctUntilChanged()
                .collectIndexed { index, minutes ->
                    if (minutes == null) {
                        SubscriptionCheckWorker.cancelScheduledChecks(context)
                    } else {
                        SubscriptionCheckWorker.schedulePeriodicCheck(context, minutes.toLong(), reschedule = index > 0)
                    }
                }
        }
        // The app no longer checks for updates; this drops the check an older install left scheduled.
        WorkManager.getInstance(context).cancelUniqueWork(LEGACY_UPDATE_CHECK_WORK)
    }
}
