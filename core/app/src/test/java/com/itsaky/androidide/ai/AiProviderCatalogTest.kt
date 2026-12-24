package com.itsaky.androidide.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AiProviderCatalogTest {
  @Test
  fun catalogContainsExpectedProviders() {
    assertEquals(
      listOf("openai", "anthropic", "google", "openrouter", "custom"),
      AiProviderCatalog.providers.map { it.id },
    )
  }

  @Test
  fun providerLookupIsStable() {
    assertEquals("Google Gemini", AiProviderCatalog.find("google")?.displayName)
    assertNull(AiProviderCatalog.find("missing"))
  }

  @Test
  fun defaultModelsAreAvailableForBuiltInProviders() {
    listOf("openai", "anthropic", "google", "openrouter").forEach { providerId ->
      assertNotNull(AiProviderCatalog.defaultModel(providerId))
    }
    assertNull(AiProviderCatalog.defaultModel("custom"))
  }

  @Test
  fun imageCapabilityIsExplicitPerModel() {
    assertEquals(true, AiProviderCatalog.find("google")?.models?.first()?.supportsImages)
    assertEquals(false, AiProviderCatalog.find("anthropic")?.models?.last()?.supportsImages)
  }
}
