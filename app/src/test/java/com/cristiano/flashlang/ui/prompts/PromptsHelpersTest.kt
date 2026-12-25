package com.cristiano.flashlang.ui.prompts

import com.cristiano.flashlang.data.prompts.PromptTemplates
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptsHelpersTest {

    @Test
    fun isClozePrompt_matchesOnlyRealClozeTemplatesOrBodies() {
        val clozeTemplate = PromptTemplates.all.first { it.id == "cloze-text-sentences" }
        assertTrue(isClozePrompt(clozeTemplate.id, clozeTemplate.body))

        assertTrue(isClozePrompt("custom-1", "Gere cards com \"format\": \"cloze\" em todos."))
        assertTrue(isClozePrompt("custom-2", "Use format: cloze na resposta."))

        val nonClozeTemplates = PromptTemplates.all.filterNot { it.id == "cloze-text-sentences" }
        nonClozeTemplates.forEach { template ->
            assertFalse(
                "Expected ${template.id} not to be flagged as cloze",
                isClozePrompt(template.id, template.body),
            )
        }
        assertFalse(isClozePrompt("custom-3", "Extraia vocabulário geral de um artigo."))
    }
}
