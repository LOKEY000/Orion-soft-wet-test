package com.orion.emu.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf
import com.orion.emu.BuildConfig

enum class FeatureTarget {
    MLD3D,
    SOFT_AND_WET,
    BACKUP_ZIP,
    RECORDING,
}

data class WhatsNewFeature(
    val id: String,
    val title: String,
    val tagline: String,
    val howItWorks: String,
    val locationLabel: String,
    val target: FeatureTarget,
)

/** Pure state model for feature discovery tracking across builds so it stays unit-testable. */
data class FeatureGuideProgress(
    val releaseKey: String,
    val checkedIds: Set<String>,
    val dismissed: Boolean,
)

object FeatureGuideCatalog {
    const val PREFS_NAME = "orion_feature_guide"
    private const val KEY_DISMISSED_RELEASE = "dismissed_release"
    private const val KEY_CHECKED_RELEASE = "checked_release"
    private const val KEY_CHECKED_IDS = "checked_ids"

    /** Bump the suffix when adding new features inside the same BuildConfig.VERSION_CODE. */
    const val GUIDE_REVISION = 1

    fun releaseKey(versionCode: Int = BuildConfig.VERSION_CODE): String = "${versionCode}_$GUIDE_REVISION"

    val features: List<WhatsNewFeature> = listOf(
        WhatsNewFeature(
            id = "mld3d",
            title = "MLD3D Direct3D",
            tagline = "Mali-tuned VKD3D translator for DirectX 12 titles",
            howItWorks = "Select MLD3D as your VKD3D version inside a container or game's Direct3D tab. It uses MaliBridge's packaged MLD3D runtime cleanly alongside DXVK and WineD3D.",
            locationLabel = "Container → Direct3D → VKD3D",
            target = FeatureTarget.MLD3D,
        ),
        WhatsNewFeature(
            id = "soft_wet",
            title = "Soft & Wet Stand theme",
            tagline = "Obsidian & Coastal wallpapers, floating bubbles, and bubble controls",
            howItWorks = "Pick Soft & Wet under Theme to unlock Obsidian/Coastal Stand wallpapers, interactive floating soap bubbles with liquid cues, a bubble intensity slider, and matching optical controls.",
            locationLabel = "Orion settings → Look → Theme",
            target = FeatureTarget.SOFT_AND_WET,
        ),
        WhatsNewFeature(
            id = "backup_zip",
            title = "Portable .zip backups",
            tagline = "Name, pick, inspect, and restore Proton, logins, containers & saves",
            howItWorks = "Back up your whole Orion setup into portable .zip files with custom names and expandable category checkboxes. Restore individual items anytime or import on first launch.",
            locationLabel = "Settings → Backup and restore",
            target = FeatureTarget.BACKUP_ZIP,
        ),
        WhatsNewFeature(
            id = "recording",
            title = "Pro game recording",
            tagline = "120 FPS, Game Resolution, custom bitrates & DirectAudio capture",
            howItWorks = "Choose Game resolution, up to 120 FPS on supported displays, custom bitrates, H.265, and internal game sound. Start from the in-game menu and control pause/screenshot via the timer.",
            locationLabel = "Orion settings → Recording",
            target = FeatureTarget.RECORDING,
        ),
    )

    private val progressState = mutableStateOf<FeatureGuideProgress?>(null)

    fun readProgress(
        prefs: SharedPreferences,
        releaseKey: String = releaseKey(),
        catalogIds: Set<String> = features.mapTo(HashSet()) { it.id },
    ): FeatureGuideProgress {
        val dismissed = prefs.getString(KEY_DISMISSED_RELEASE, null) == releaseKey
        val checkedRelease = prefs.getString(KEY_CHECKED_RELEASE, null)
        val rawChecked = if (checkedRelease == releaseKey) {
            prefs.getStringSet(KEY_CHECKED_IDS, emptySet()).orEmpty().intersect(catalogIds)
        } else {
            emptySet()
        }
        return FeatureGuideProgress(
            releaseKey = releaseKey,
            checkedIds = rawChecked,
            dismissed = dismissed,
        )
    }

    fun markFeatureChecked(
        prefs: SharedPreferences,
        featureId: String,
        releaseKey: String = releaseKey(),
        catalogIds: Set<String> = features.mapTo(HashSet()) { it.id },
    ): FeatureGuideProgress {
        val current = readProgress(prefs, releaseKey, catalogIds)
        if (featureId !in catalogIds) return current
        val nextChecked = current.checkedIds + featureId
        prefs.edit()
            .putString(KEY_CHECKED_RELEASE, releaseKey)
            .putStringSet(KEY_CHECKED_IDS, nextChecked)
            .apply()
        return current.copy(checkedIds = nextChecked)
    }

    fun dismissGuide(
        prefs: SharedPreferences,
        releaseKey: String = releaseKey(),
        catalogIds: Set<String> = features.mapTo(HashSet()) { it.id },
    ): FeatureGuideProgress {
        prefs.edit()
            .putString(KEY_CHECKED_RELEASE, releaseKey)
            .putStringSet(KEY_CHECKED_IDS, catalogIds)
            .putString(KEY_DISMISSED_RELEASE, releaseKey)
            .apply()
        return FeatureGuideProgress(
            releaseKey = releaseKey,
            checkedIds = catalogIds,
            dismissed = true,
        )
    }

    fun autoDismissIfAllChecked(
        prefs: SharedPreferences,
        releaseKey: String = releaseKey(),
        catalogIds: Set<String> = features.mapTo(HashSet()) { it.id },
    ): FeatureGuideProgress {
        val current = readProgress(prefs, releaseKey, catalogIds)
        if (!current.dismissed && current.checkedIds.containsAll(catalogIds) && catalogIds.isNotEmpty()) {
            return dismissGuide(prefs, releaseKey, catalogIds)
        }
        return current
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun current(context: Context): FeatureGuideProgress {
        val cached = progressState.value
        val key = releaseKey()
        if (cached != null && cached.releaseKey == key) return cached
        return readProgress(prefs(context), key).also { progressState.value = it }
    }

    fun refresh(context: Context) {
        progressState.value = readProgress(prefs(context), releaseKey())
    }

    fun checkFeature(context: Context, featureId: String) {
        progressState.value = markFeatureChecked(prefs(context), featureId)
    }

    fun closeAndMaybeFinish(context: Context) {
        progressState.value = autoDismissIfAllChecked(prefs(context))
    }

    fun dismiss(context: Context) {
        progressState.value = dismissGuide(prefs(context))
    }
}
