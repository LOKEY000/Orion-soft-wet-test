package com.orion.emu.ui

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureGuideTest {
    private class MemoryPrefs : SharedPreferences {
        private val data = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = key != null && data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val updates = linkedMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) updates[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                if (key != null) updates[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) updates[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) updates[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) updates[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) updates[key] = value }
            override fun remove(key: String?) = apply { if (key != null) updates[key] = null }
            override fun clear() = apply { clearAll = true }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) data.clear()
                for ((k, v) in updates) {
                    if (v == null) data.remove(k) else data[k] = v
                }
            }
        }
    }

    @Test
    fun catalogEntriesAreValidAndDistinct() {
        val features = FeatureGuideCatalog.features
        assertTrue(features.isNotEmpty())
        assertEquals(features.size, features.map { it.id }.toSet().size)
        for (f in features) {
            assertTrue(f.title.isNotBlank())
            assertTrue(f.tagline.isNotBlank())
            assertTrue(f.howItWorks.isNotBlank())
            assertTrue(f.locationLabel.isNotBlank())
        }
    }

    @Test
    fun checkingAllFeaturesAutoDismissesAndVersionBumpReopensOnce() {
        val prefs = MemoryPrefs()
        val ids = FeatureGuideCatalog.features.mapTo(LinkedHashSet()) { it.id }
        val r1 = FeatureGuideCatalog.releaseKey(36)

        val initial = FeatureGuideCatalog.readProgress(prefs, r1, ids)
        assertFalse(initial.dismissed)
        assertTrue(initial.checkedIds.isEmpty())

        // Unknown feature IDs are ignored
        val ignored = FeatureGuideCatalog.markFeatureChecked(prefs, "non_existent", r1, ids)
        assertTrue(ignored.checkedIds.isEmpty())

        // Checking partial features keeps guide available
        for (id in ids.take(ids.size - 1)) {
            FeatureGuideCatalog.markFeatureChecked(prefs, id, r1, ids)
        }
        val partial = FeatureGuideCatalog.autoDismissIfAllChecked(prefs, r1, ids)
        assertFalse(partial.dismissed)
        assertEquals(ids.size - 1, partial.checkedIds.size)

        // Checking final feature auto-dismisses so icon disappears cleanly
        FeatureGuideCatalog.markFeatureChecked(prefs, ids.last(), r1, ids)
        val completed = FeatureGuideCatalog.autoDismissIfAllChecked(prefs, r1, ids)
        assertTrue(completed.dismissed)
        assertEquals(ids, completed.checkedIds)

        // Stays hidden across subsequent reads on the same build
        assertTrue(FeatureGuideCatalog.readProgress(prefs, r1, ids).dismissed)

        // A future version code cleanly resurfaces unseen guide for that new build
        val r2 = FeatureGuideCatalog.releaseKey(37)
        val nextRelease = FeatureGuideCatalog.readProgress(prefs, r2, ids)
        assertFalse(nextRelease.dismissed)
        assertTrue(nextRelease.checkedIds.isEmpty())
    }

    @Test
    fun explicitDismissHidesGuideEvenWhenOnlyPartiallyChecked() {
        val prefs = MemoryPrefs()
        val ids = FeatureGuideCatalog.features.mapTo(LinkedHashSet()) { it.id }
        val r1 = FeatureGuideCatalog.releaseKey(36)

        FeatureGuideCatalog.markFeatureChecked(prefs, ids.first(), r1, ids)
        val dismissed = FeatureGuideCatalog.dismissGuide(prefs, r1, ids)
        assertTrue(dismissed.dismissed)
        assertEquals(ids, dismissed.checkedIds)
        assertTrue(FeatureGuideCatalog.readProgress(prefs, r1, ids).dismissed)
    }
}
