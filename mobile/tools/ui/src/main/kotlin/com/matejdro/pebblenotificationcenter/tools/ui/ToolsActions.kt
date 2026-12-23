package com.matejdro.pebblenotificationcenter.tools.ui

import androidx.compose.runtime.Stable
import com.matejdro.pebblenotificationcenter.rules.keys.PreferenceKeyWithDefault

@Stable
interface ToolsActions {
   fun openPermissions()
   fun startLogSaving()
   fun notifyLogIntentSent()
   fun startSettingsExport()
   fun notifySettingsExportIntentSent()
   fun startImportFilePicker()
   fun openActionOrderDialog()
   fun updatePreference(preference: PreferenceKeyWithDefault<*>, value: Any)
}
