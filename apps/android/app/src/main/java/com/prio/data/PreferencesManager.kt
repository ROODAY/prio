package com.prio.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages app preferences using SharedPreferences
 */
class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    
    companion object {
        private const val PREFS_NAME = "prio_preferences"
        private const val KEY_LAST_SELECTED_VIEW_ID = "last_selected_view_id"
    }
    
    /**
     * Save the last selected view ID
     */
    fun saveLastSelectedViewId(viewId: String?) {
        prefs.edit().apply {
            if (viewId != null) {
                putString(KEY_LAST_SELECTED_VIEW_ID, viewId)
            } else {
                remove(KEY_LAST_SELECTED_VIEW_ID)
            }
            apply()
        }
    }
    
    /**
     * Get the last selected view ID
     */
    fun getLastSelectedViewId(): String? {
        return prefs.getString(KEY_LAST_SELECTED_VIEW_ID, null)
    }
}
