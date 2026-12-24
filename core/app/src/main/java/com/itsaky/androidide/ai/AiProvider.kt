/*
 * This file is part of AndroidIDE.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.itsaky.androidide.ai

/**
 * Built-in provider metadata. Model identifiers are provider API IDs, not display labels.
 * The catalog is deliberately independent of UI and networking so providers can be tested
 * and extended without coupling them to the settings screen.
 */
data class AiProvider(
  val id: String,
  val displayName: String,
  val defaultBaseUrl: String,
  val models: List<AiModel>,
  val requiresApiKey: Boolean = true,
)

data class AiModel(
  val id: String,
  val displayName: String,
  val supportsImages: Boolean = false,
)

object AiProviderCatalog {
  val providers: List<AiProvider> = listOf(
    AiProvider(
      id = "openai",
      displayName = "OpenAI",
      defaultBaseUrl = "https://api.openai.com/v1",
      models = listOf(
        AiModel("gpt-4.1", "GPT-4.1", supportsImages = true),
        AiModel("gpt-4.1-mini", "GPT-4.1 mini", supportsImages = true),
        AiModel("gpt-4.1-nano", "GPT-4.1 nano", supportsImages = true),
      ),
    ),
    AiProvider(
      id = "anthropic",
      displayName = "Anthropic",
      defaultBaseUrl = "https://api.anthropic.com",
      models = listOf(
        AiModel("claude-sonnet-4-20250514", "Claude Sonnet 4", supportsImages = true),
        AiModel("claude-3-7-sonnet-latest", "Claude 3.7 Sonnet", supportsImages = true),
        AiModel("claude-3-5-haiku-latest", "Claude 3.5 Haiku"),
      ),
    ),
    AiProvider(
      id = "google",
      displayName = "Google Gemini",
      defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
      models = listOf(
        AiModel("gemini-2.5-pro", "Gemini 2.5 Pro", supportsImages = true),
        AiModel("gemini-2.5-flash", "Gemini 2.5 Flash", supportsImages = true),
        AiModel("gemini-2.0-flash", "Gemini 2.0 Flash", supportsImages = true),
      ),
    ),
    AiProvider(
      id = "openrouter",
      displayName = "OpenRouter",
      defaultBaseUrl = "https://openrouter.ai/api/v1",
      models = listOf(
        AiModel("openai/gpt-4.1", "GPT-4.1", supportsImages = true),
        AiModel("anthropic/claude-sonnet-4", "Claude Sonnet 4", supportsImages = true),
        AiModel("google/gemini-2.5-flash", "Gemini 2.5 Flash", supportsImages = true),
      ),
    ),
    AiProvider(
      id = "custom",
      displayName = "Custom OpenAI-compatible",
      defaultBaseUrl = "",
      models = emptyList(),
    ),
  )

  fun find(providerId: String): AiProvider? = providers.firstOrNull { it.id == providerId }

  fun defaultModel(providerId: String): AiModel? = find(providerId)?.models?.firstOrNull()
}
