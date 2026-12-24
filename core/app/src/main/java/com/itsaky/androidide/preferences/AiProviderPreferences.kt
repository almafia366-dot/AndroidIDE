/*
 * This file is part of AndroidIDE.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.itsaky.androidide.preferences

import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import androidx.preference.Preference
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.itsaky.androidide.R
import com.itsaky.androidide.ai.AiProviderCatalog
import com.itsaky.androidide.ai.AiProviderStore
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize

@Parcelize
class AiProviderPreferencesScreen(
  override val key: String = "idepref_ai_providers",
  override val title: Int = R.string.ai_provider_manager_title,
  override val summary: Int? = R.string.ai_provider_manager_summary,
  override val children: List<IPreference> = mutableListOf(),
) : IPreferenceScreen() {
  init {
    addPreference(AiProviderManagerEntry())
  }
}

@Parcelize
class AiProviderManagerEntry(
  override val key: String = "idepref_ai_provider_manager",
  override val title: Int = R.string.ai_provider_manager_entry_title,
  override val summary: Int? = R.string.ai_provider_manager_entry_summary,
) : SimplePreference() {

  @IgnoredOnParcel
  private val storeFactory: (Context) -> AiProviderStore = ::AiProviderStore

  override fun onPreferenceClick(preference: Preference): Boolean {
    val context = preference.context
    val store = storeFactory(context)
    val providers = AiProviderCatalog.providers
    val selectedId = store.selectedProviderId()
    val labels = providers.map { provider ->
      if (provider.id == selectedId) "✓  ${provider.displayName}" else provider.displayName
    }.toTypedArray()

    MaterialAlertDialogBuilder(context)
      .setTitle(R.string.ai_provider_choose_title)
      .setSingleChoiceItems(labels, providers.indexOfFirst { it.id == selectedId }) { dialog, which ->
        dialog.dismiss()
        val provider = providers[which]
        if (provider.id == "custom") {
          configureCustomProvider(context, store)
        } else {
          configureApiKey(context, store, provider.id) {
            chooseModel(context, store, provider.id, provider.models.map { it.id }.toTypedArray(),
              provider.models.map { it.displayName }.toTypedArray())
          }
        }
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
    return true
  }

  private fun configureApiKey(
    context: Context,
    store: AiProviderStore,
    providerId: String,
    onContinue: () -> Unit,
  ) {
    val input = EditText(context).apply {
      inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
      hint = context.getString(R.string.ai_provider_api_key_hint)
      setSingleLine(true)
    }
    MaterialAlertDialogBuilder(context)
      .setTitle(R.string.ai_provider_api_key_title)
      .setMessage(R.string.ai_provider_api_key_message)
      .setView(input)
      .setPositiveButton(android.R.string.ok) { _, _ ->
        val key = input.text?.toString().orEmpty().trim()
        if (key.isNotEmpty()) store.saveApiKey(providerId, key)
        onContinue()
      }
      .setNeutralButton(R.string.ai_provider_remove_key) { _, _ ->
        store.clearApiKey(providerId)
        onContinue()
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  private fun configureCustomProvider(context: Context, store: AiProviderStore) {
    val endpoint = EditText(context).apply {
      inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
      hint = "https://your-provider.example/v1"
      setSingleLine(true)
      setText(store.readBaseUrl("custom").orEmpty())
    }
    MaterialAlertDialogBuilder(context)
      .setTitle(R.string.ai_provider_custom_endpoint_title)
      .setView(endpoint)
      .setPositiveButton(android.R.string.ok) { _, _ ->
        val url = endpoint.text?.toString().orEmpty().trim()
        if (url.startsWith("https://")) {
          store.saveBaseUrl("custom", url)
          configureApiKey(context, store, "custom") {
            val model = EditText(context).apply {
              hint = context.getString(R.string.ai_provider_custom_model_hint)
              setSingleLine(true)
            }
            MaterialAlertDialogBuilder(context)
              .setTitle(R.string.ai_provider_custom_model_title)
              .setView(model)
              .setPositiveButton(android.R.string.ok) { _, _ ->
                val modelId = model.text?.toString().orEmpty().trim()
                if (modelId.isNotEmpty()) finishSelection(context, store, "custom", modelId)
              }
              .setNegativeButton(android.R.string.cancel, null)
              .show()
          }
        } else {
          Toast.makeText(context, R.string.ai_provider_https_required, Toast.LENGTH_LONG).show()
        }
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  private fun chooseModel(
    context: Context,
    store: AiProviderStore,
    providerId: String,
    modelIds: Array<String>,
    modelLabels: Array<String>,
  ) {
    val current = store.selectedModelId()
    val selected = modelIds.indexOf(current).coerceAtLeast(0)
    MaterialAlertDialogBuilder(context)
      .setTitle(R.string.ai_provider_choose_model_title)
      .setSingleChoiceItems(modelLabels, selected) { dialog, which ->
        dialog.dismiss()
        finishSelection(context, store, providerId, modelIds[which])
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  private fun finishSelection(context: Context, store: AiProviderStore, providerId: String, modelId: String) {
    store.saveSelection(providerId, modelId)
    Toast.makeText(context, R.string.ai_provider_saved, Toast.LENGTH_SHORT).show()
  }
}
