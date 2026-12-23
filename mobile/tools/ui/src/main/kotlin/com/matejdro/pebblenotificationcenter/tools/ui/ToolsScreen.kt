package com.matejdro.pebblenotificationcenter.tools.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.android.showkase.annotation.ShowkaseComposable
import com.matejdro.pebblenotificationcenter.navigation.keys.OnboardingKey
import com.matejdro.pebblenotificationcenter.navigation.keys.ToolsScreenKey
import com.matejdro.pebblenotificationcenter.rules.GlobalPreferenceKeys
import com.matejdro.pebblenotificationcenter.rules.keys.PreferenceKeyWithDefault
import com.matejdro.pebblenotificationcenter.rules.keys.get
import com.matejdro.pebblenotificationcenter.tools.ui.dialogs.ActionOrderListScreenKey
import com.matejdro.pebblenotificationcenter.tools.ui.errors.InvalidImportFileException
import com.matejdro.pebblenotificationcenter.ui.components.ErrorAlertDialog
import com.matejdro.pebblenotificationcenter.ui.components.ProgressErrorSuccessScaffold
import com.matejdro.pebblenotificationcenter.ui.debugging.FullScreenPreviews
import com.matejdro.pebblenotificationcenter.ui.debugging.PreviewTheme
import com.matejdro.pebblenotificationcenter.ui.errors.commonUserFriendlyMessage
import me.zhanghai.compose.preference.LocalPreferenceTheme
import me.zhanghai.compose.preference.Preference
import me.zhanghai.compose.preference.SwitchPreference
import me.zhanghai.compose.preference.TextFieldPreference
import me.zhanghai.compose.preference.preferenceTheme
import si.inova.kotlinova.compose.flow.collectAsStateWithLifecycleAndBlinkingPrevention
import si.inova.kotlinova.core.outcome.Outcome
import si.inova.kotlinova.navigation.di.ContributesScreenBinding
import si.inova.kotlinova.navigation.instructions.navigateTo
import si.inova.kotlinova.navigation.navigator.Navigator
import si.inova.kotlinova.navigation.screens.InjectNavigationScreen
import si.inova.kotlinova.navigation.screens.Screen
import com.matejdro.pebblenotificationcenter.sharedresources.R as sharedR

@InjectNavigationScreen
@ContributesScreenBinding
class ToolsScreen(
   private val navigator: Navigator,
   private val viewModel: ToolsViewModel,
) : Screen<ToolsScreenKey>() {
   @Composable
   override fun Content(key: ToolsScreenKey) {
      val stateOutcome = viewModel.appVersion.collectAsStateWithLifecycle()
      val logSaveStatus = viewModel.logSave.collectAsStateWithLifecycleAndBlinkingPrevention().value
      val settingsExportStatus = viewModel.settingsExport.collectAsStateWithLifecycleAndBlinkingPrevention().value
      val settingsImportStatus = viewModel.settingsImport.collectAsStateWithLifecycleAndBlinkingPrevention().value

      val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
         uri?.let(viewModel::importSettings)
      }

      val actions = object : ToolsActions {
         override fun openPermissions() = navigator.navigateTo(OnboardingKey)
         override fun startLogSaving() = viewModel.getLogs()
         override fun notifyLogIntentSent() = viewModel.resetLog()
         override fun startSettingsExport() = viewModel.exportSettings()
         override fun notifySettingsExportIntentSent() = viewModel.resetSettingsExport()
         override fun startImportFilePicker() = importLauncher.launch(arrayOf("application/zip"))
         override fun openActionOrderDialog() = navigator.navigateTo(ActionOrderListScreenKey)
         override fun updatePreference(preference: PreferenceKeyWithDefault<*>, value: Any) {
            @Suppress("UNCHECKED_CAST")
            viewModel.updatePreference(preference as PreferenceKeyWithDefault<Any?>, value)
         }
      }

      ProgressErrorSuccessScaffold(
         stateOutcome::value,
         Modifier
            .fillMaxSize()
            .safeDrawingPadding()
      ) { state ->
         ToolsScreenContent(
            state = state,
            loggingTransmissionState = logSaveStatus,
            settingsExportState = settingsExportStatus,
            settingsImportState = settingsImportStatus,
            actions = actions,
         )
      }
   }
}

@Composable
private fun ToolsScreenContent(
   state: ToolsState,
   loggingTransmissionState: Outcome<Uri?>?,
   settingsExportState: Outcome<Uri?>?,
   settingsImportState: Outcome<Unit>?,
   actions: ToolsActions,
) {
   var showImportConfirm by remember { mutableStateOf(false) }

   if (showImportConfirm) {
      AlertDialog(
         onDismissRequest = { showImportConfirm = false },
         title = {
            Text(stringResource(R.string.import_settings_confirm_title))
         },
         text = {
            Text(stringResource(R.string.import_settings_confirm_text))
         },
         confirmButton = {
            TextButton(
               onClick = {
                  showImportConfirm = false
                  actions.startImportFilePicker()
               },
            ) {
               Text(stringResource(sharedR.string.ok))
            }
         },
         dismissButton = {
            TextButton(
               onClick = {
                  showImportConfirm = false
               },
            ) {
               Text(stringResource(sharedR.string.cancel))
            }
         },
      )
   }

   CompositionLocalProvider(
      LocalPreferenceTheme provides preferenceTheme(
         verticalSpacing = 0.dp,
         padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      )
   ) {
      LazyVerticalGrid(
         GridCells.Adaptive(160.dp),
         horizontalArrangement = Arrangement.spacedBy(16.dp),
         verticalArrangement = Arrangement.spacedBy(16.dp),
         contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
         modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxSize()
      ) {
         item {
            ToolButton(onClick = actions::openPermissions, icon = R.drawable.permissions, text = R.string.permissions)
         }

         item {
            ErrorAlertDialog(loggingTransmissionState)

            if (loggingTransmissionState is Outcome.Progress<*>) {
               CircularProgressIndicator(
                  Modifier
                     .size(60.dp)
                     .wrapContentWidth()
               )
            } else {
               ToolButton(onClick = actions::startLogSaving, icon = R.drawable.logs, text = R.string.save_logs)

               val context = LocalContext.current
               SideEffect {
                  loggingTransmissionState?.data?.let { targetUri ->
                     val activityIntent = Intent(Intent.ACTION_SEND)
                     activityIntent.putExtra(Intent.EXTRA_STREAM, targetUri)
                     activityIntent.setType("application/zip")

                     activityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                     activityIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

                     context.startActivity(Intent.createChooser(activityIntent, null))
                     actions.notifyLogIntentSent()
                  }
               }
            }
         }

         item {
            ErrorAlertDialog(settingsExportState)

            if (settingsExportState is Outcome.Progress<*>) {
               CircularProgressIndicator(
                  Modifier
                     .size(60.dp)
                     .wrapContentWidth()
               )
            } else {
               ToolButton(
                  onClick = actions::startSettingsExport,
                  icon = R.drawable.settings_export,
                  text = R.string.export_settings
               )

               val context = LocalContext.current
               SideEffect {
                  settingsExportState?.data?.let { targetUri ->
                     val activityIntent = Intent(Intent.ACTION_SEND)
                     activityIntent.putExtra(Intent.EXTRA_STREAM, targetUri)
                     activityIntent.setType("application/zip")

                     activityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                     activityIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

                     context.startActivity(Intent.createChooser(activityIntent, null))
                     actions.notifySettingsExportIntentSent()
                  }
               }
            }
         }

         item {
            ErrorAlertDialog(
               settingsImportState,
               errorText = { exception ->
                  if (exception is InvalidImportFileException) {
                     stringResource(R.string.import_settings_invalid_file)
                  } else {
                     exception.commonUserFriendlyMessage()
                  }
               }
            )

            ToolButton(
               onClick = { showImportConfirm = true },
               icon = R.drawable.settings_import,
               text = R.string.import_settings,
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            SwitchPreference(
               state.preferences[GlobalPreferenceKeys.muteWatch],
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.muteWatch, it)
               },
               title = { Text(stringResource(sharedR.string.setting_mute_watch)) },
               summary = { Text(stringResource(sharedR.string.setting_mute_watch_description)) }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            SwitchPreference(
               state.preferences[GlobalPreferenceKeys.mutePhone],
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.mutePhone, it)
               },
               title = { Text(stringResource(sharedR.string.setting_mute_phone)) },
               summary = { Text(stringResource(sharedR.string.setting_mute_phone_description)) }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            Preference(
               title = { Text(stringResource(R.string.setting_action_order)) },
               summary = { Text(stringResource(R.string.setting_action_order_description)) },
               onClick = actions::openActionOrderDialog
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            TextFieldPreference(
               state.preferences[GlobalPreferenceKeys.autoCloseSeconds].toString(),
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.autoCloseSeconds, it)
               },
               title = { Text(stringResource(R.string.setting_auto_close)) },
               textToValue = { it.toIntOrNull() ?: 0 },
               summary = {
                  Text(
                     stringResource(
                        R.string.setting_auto_close_description,
                        state.preferences[GlobalPreferenceKeys.autoCloseSeconds]
                     )
                  )
               },
               textField = { value, onValueChange, onOk ->
                  OutlinedTextField(
                     value = value,
                     onValueChange = { textFieldValue ->
                        onValueChange(textFieldValue.copy(text = textFieldValue.text.filter { it.isDigit() }))
                     },
                     modifier = Modifier.fillMaxWidth(),
                     keyboardActions = KeyboardActions { onOk() },
                     keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                     singleLine = true,
                  )
               }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            SwitchPreference(
               state.preferences[GlobalPreferenceKeys.showMessagingStyleChronologically],
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.showMessagingStyleChronologically, it)
               },
               title = { Text(stringResource(R.string.setting_messaging_style_chronological)) },
               summary = { Text(stringResource(R.string.setting_messaging_style_chronological_description)) }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            SwitchPreference(
               state.preferences[GlobalPreferenceKeys.notifyOnReconnect],
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.notifyOnReconnect, it)
               },
               title = { Text(stringResource(R.string.setting_notify_on_reconnect)) },
               summary = { Text(stringResource(R.string.setting_notify_on_reconnect_description)) }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            SwitchPreference(
               state.preferences[GlobalPreferenceKeys.scrollWrapAround],
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.scrollWrapAround, it)
               },
               title = { Text(stringResource(R.string.setting_wrap_around)) },
               summary = { Text(stringResource(R.string.setting_wrap_around_description)) }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            SwitchPreference(
               state.preferences[GlobalPreferenceKeys.turnOnBacklight],
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.turnOnBacklight, it)
               },
               title = { Text(stringResource(R.string.setting_turn_on_backlight)) },
               summary = { Text(stringResource(R.string.setting_turn_on_backlight_description)) }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            SwitchPreference(
               state.preferences[GlobalPreferenceKeys.largeStatusBarFont],
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.largeStatusBarFont, it)
               },
               title = { Text(stringResource(R.string.setting_large_status_bar_font)) },
               summary = { Text(stringResource(R.string.setting_large_status_bar_font_description)) }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            SwitchPreference(
               state.preferences[GlobalPreferenceKeys.muteScreenOn],
               onValueChange = {
                  actions.updatePreference(GlobalPreferenceKeys.muteScreenOn, it)
               },
               title = { Text(stringResource(R.string.setting_mute_screen_on)) },
               summary = { Text(stringResource(R.string.setting_mute_screen_on_description)) }
            )
         }

         item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
               stringResource(R.string.version, state.versionName),
               Modifier
                  .fillMaxWidth()
                  .wrapContentWidth(Alignment.CenterHorizontally)
            )
         }
      }
   }
}

@Composable
private fun ToolButton(onClick: () -> Unit, icon: Int, text: Int) {
   Button(onClick = onClick, Modifier.sizeIn(minHeight = 60.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
         Icon(
            painterResource(icon),
            contentDescription = null,
            modifier = Modifier.padding(end = 8.dp)
         )

         Text(stringResource(text))
      }
   }
}

@FullScreenPreviews
@Composable
@ShowkaseComposable(group = "test", tags = ["tall"])
internal fun ToolsScreenPreview() {
   PreviewTheme {
      ToolsScreenContent(
         state = ToolsState("1.0.0-alpha07", emptyPreferences()),
         loggingTransmissionState = Outcome.Success(null),
         settingsExportState = Outcome.Success(null),
         settingsImportState = Outcome.Success(Unit),
         actions = object : ToolsActions {
            override fun openPermissions() {}

            override fun startLogSaving() {}

            override fun notifyLogIntentSent() {}

            override fun startSettingsExport() {}

            override fun notifySettingsExportIntentSent() {}

            override fun startImportFilePicker() {}

            override fun openActionOrderDialog() {}

            override fun updatePreference(preference: PreferenceKeyWithDefault<*>, value: Any) {}
         }
      )
   }
}
