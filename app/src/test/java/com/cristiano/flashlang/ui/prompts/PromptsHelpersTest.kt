package com.cristiano.flashlang.ui.prompts

import com.cristiano.flashlang.data.model.UserPrompt
import com.cristiano.flashlang.data.prompts.PromptTemplates
import com.cristiano.flashlang.data.prompts.isClozePromptBody
import com.cristiano.flashlang.data.prompts.toPromptTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptsHelpersTest {

    @Test
    fun promptTemplate_isClozeDrivenByCardFormatMetadata() {
        val clozeIds = PromptTemplates.all.filter { it.isCloze }.map { it.id }
        assertEquals(listOf("cloze-text-sentences", "collocations-in-context"), clozeIds)

        val chunks = PromptTemplates.all.single { it.id == "chunks-and-expressions" }
        assertFalse(chunks.isCloze)
    }

    @Test
    fun isClozePromptBody_detectsClozeFormatInUserPrompts() {
        assertTrue(isClozePromptBody("Gere cards com \"format\": \"cloze\" em todos."))
        assertTrue(isClozePromptBody("Use format: cloze na resposta."))
        assertFalse(isClozePromptBody("Extraia vocabulário geral de um artigo."))

        val ownCloze = UserPrompt(
            id = 1,
            title = "Prática diária",
            description = "Sem a palavra cloze no título",
            body = "Retorne todos os cards com \"format\": \"cloze\".",
        ).toPromptTemplate()
        assertTrue(ownCloze.isCloze)
    }
}
