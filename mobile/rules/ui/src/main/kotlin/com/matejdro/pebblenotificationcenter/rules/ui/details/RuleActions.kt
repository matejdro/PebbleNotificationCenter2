package com.matejdro.pebblenotificationcenter.rules.ui.details

import androidx.compose.runtime.Stable
import com.matejdro.pebblenotificationcenter.rules.keys.PreferenceKeyWithDefault

@Stable
interface RuleActions {
   fun delete()
   fun rename()
   fun copy()
   fun changeTargetApp()
   fun <T> setPreference(key: PreferenceKeyWithDefault<T>, value: T)
   fun changeRegex(index: Int, whitelist: Boolean)
   fun addRegex(whitelist: Boolean)
}
