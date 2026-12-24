/*
 * This file is part of AndroidIDE.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.itsaky.androidide.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores AI provider credentials encrypted with an AES-256 key held by Android Keystore.
 * API keys are never written to preferences in plaintext. If decryption fails, the error is
 * surfaced rather than silently replacing or exposing the credential.
 */
class AiProviderStore(context: Context) {
  private val preferences = context.applicationContext
    .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

  fun saveApiKey(providerId: String, apiKey: String) {
    require(providerId.isNotBlank()) { "Provider ID must not be blank" }
    val key = apiKey.trim()
    if (key.isEmpty()) {
      preferences.edit().remove(keyFor(providerId)).apply()
      return
    }
    preferences.edit().putString(keyFor(providerId), encrypt(key)).apply()
  }

  fun readApiKey(providerId: String): String? {
    val encrypted = preferences.getString(keyFor(providerId), null) ?: return null
    return decrypt(encrypted)
  }

  fun saveBaseUrl(providerId: String, baseUrl: String) {
    require(providerId.isNotBlank()) { "Provider ID must not be blank" }
    preferences.edit().putString("provider_base_url.$providerId", baseUrl.trim()).apply()
  }

  fun readBaseUrl(providerId: String): String? =
    preferences.getString("provider_base_url.$providerId", null)

  fun saveSelection(providerId: String, modelId: String) {
    require(providerId.isNotBlank()) { "Provider ID must not be blank" }
    require(modelId.isNotBlank()) { "Model ID must not be blank" }
    preferences.edit()
      .putString(KEY_SELECTED_PROVIDER, providerId)
      .putString(KEY_SELECTED_MODEL, modelId)
      .apply()
  }

  fun selectedProviderId(): String =
    preferences.getString(KEY_SELECTED_PROVIDER, DEFAULT_PROVIDER) ?: DEFAULT_PROVIDER

  fun selectedModelId(): String? = preferences.getString(KEY_SELECTED_MODEL, null)

  fun clearApiKey(providerId: String) {
    preferences.edit().remove(keyFor(providerId)).apply()
  }

  private fun encrypt(value: String): String {
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
    val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
  }

  private fun decrypt(value: String): String {
    try {
      val payload = Base64.decode(value, Base64.NO_WRAP)
      require(payload.size > GCM_IV_BYTES) { "Invalid encrypted API key payload" }
      val iv = payload.copyOfRange(0, GCM_IV_BYTES)
      val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
      return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    } catch (error: Exception) {
      throw IllegalStateException("Could not decrypt the saved AI provider key", error)
    }
  }

  private fun getOrCreateKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
    (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
    generator.init(
      KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .setRandomizedEncryptionRequired(true)
        .build(),
    )
    return generator.generateKey()
  }

  private fun keyFor(providerId: String): String = "$KEY_API_KEY_PREFIX$providerId"

  private companion object {
    const val PREFERENCES_NAME = "ai_provider_secure_store"
    const val KEY_ALIAS = "androidide.ai.providers.aes256"
    const val KEY_API_KEY_PREFIX = "provider_api_key."
    const val KEY_SELECTED_PROVIDER = "selected_provider"
    const val KEY_SELECTED_MODEL = "selected_model"
    const val DEFAULT_PROVIDER = "openai"
    const val ANDROID_KEY_STORE = "AndroidKeyStore"
    const val TRANSFORMATION = "AES/GCM/NoPadding"
    const val GCM_IV_BYTES = 12
    const val GCM_TAG_BITS = 128
  }
}
