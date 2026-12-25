package com.cristiano.flashlang.data.prompts

import com.cristiano.flashlang.data.importer.DeckImportResult
import com.cristiano.flashlang.data.importer.DeckImporter
import com.cristiano.flashlang.data.model.UserPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {
    private val vocabularyPrompt = PromptTemplates.all.first { it.id == "vocabulary-texts" }

    @Test
    fun replacesLanguageAndInputMarkers() {
        val prompt = buildPrompt(
            vocabularyPrompt,
            language = "es",
            values = PromptInputValues(text = "A short story"),
        )

        assertTrue(prompt.contains("professor de espanhol"))
        assertTrue(prompt.endsWith("TEXTO:\nA short story\n\n$FORMAT_BLOCK\nUse \"category\": \"Vocabulário\"."))
    }

    @Test
    fun replacesListAndFocusMarkers() {
        val vowelPrompt = PromptTemplates.all.first { it.id == "vowel-sounds" }
        val prompt = buildPrompt(
            vowelPrompt,
            language = "en",
            values = PromptInputValues(list = "hat, hate", focus = "vogal a"),
        )

        assertTrue(prompt.contains("Foco: vogal a;"))
        assertTrue(prompt.contains("classifique cada uma: hat, hate."))
    }

    @Test
    fun replacesEmptyMarkersWithNotProvidedText() {
        val vowelPrompt = PromptTemplates.all.first { it.id == "vowel-sounds" }
        val prompt = buildPrompt(vowelPrompt, language = "en", values = PromptInputValues())

        assertTrue(prompt.contains("Foco: (não informado)"))
        assertTrue(prompt.contains("classifique cada uma: (não informado)"))
    }

    @Test
    fun everyDeckPromptEndsWithTheSingleFormatBlock() {
        PromptTemplates.all.filter { it.generatesDeck }.forEach { template ->
            val prompt = buildPrompt(template, language = "en", values = PromptInputValues(text = "some text", list = "walk"))

            assertTrue(prompt.endsWith("$FORMAT_BLOCK\nUse \"category\": \"${template.category}\"."))
            assertEquals(1, prompt.windowed(FORMAT_BLOCK.length).count { it == FORMAT_BLOCK })
        }

        val conversation = PromptTemplates.all.single { !it.generatesDeck }
        assertFalse(buildPrompt(conversation, "en", PromptInputValues(text = "text")).endsWith(FORMAT_BLOCK))
    }

    @Test
    fun readyPromptHasItsCategoryInstructionButUserPromptDoesNot() {
        val readyPrompt = buildPrompt(vocabularyPrompt, "en", PromptInputValues(text = "story"))
        assertTrue(readyPrompt.contains("Use \"category\": \"Vocabulário\"."))

        val ownPrompt = UserPrompt(
            id = 44,
            title = "Meu vocabulário",
            description = "",
            body = "{{TEXTO}}",
        ).toPromptTemplate()
        val generatedOwnPrompt = buildPrompt(ownPrompt, "en", PromptInputValues(text = "story"))
        assertFalse(generatedOwnPrompt.contains("Use \"category\":"))
    }

    @Test
    fun requiredInputsControlWhetherPromptCanBeCopied() {
        val verbPrompt = PromptTemplates.all.first { it.id == "ed-pronunciation" }
        assertFalse(canGeneratePrompt(verbPrompt, PromptInputValues()))
        assertTrue(canGeneratePrompt(verbPrompt, PromptInputValues(list = "walk, play")))

        val vowelPrompt = PromptTemplates.all.first { it.id == "vowel-sounds" }
        assertTrue(canGeneratePrompt(vowelPrompt, PromptInputValues()))
    }

    @Test
    fun detectsOwnPromptInputsFromBodyMarkers() {
        val template = UserPrompt(
            id = 8,
            title = "Meu prompt",
            description = "",
            body = "{{IDIOMA}} {{TEXTO}} {{LISTA}} {{FOCO}}",
            generatesDeck = false,
        ).toPromptTemplate()

        assertTrue(template.needsLanguage)
        assertFalse(template.generatesDeck)
        assertEquals(
            listOf(PromptInputType.TEXT, PromptInputType.LIST, PromptInputType.FOCUS),
            template.inputs.map { it.type },
        )
        assertTrue(template.inputs.first { it.type == PromptInputType.TEXT }.required)
        assertTrue(template.inputs.first { it.type == PromptInputType.LIST }.required)
        assertFalse(template.inputs.first { it.type == PromptInputType.FOCUS }.required)
    }

    @Test
    fun clozePromptGeneratesDeckFormatAndIncludesClozeInstructions() {
        val template = PromptTemplates.all.single { it.id == "cloze-text-sentences" }
        val generated = buildPrompt(template, "en", PromptInputValues(text = "A short story"))

        assertTrue(template.generatesDeck)
        assertTrue(template.isCloze)
        assertTrue(generated.contains("Use \"format\": \"cloze\" em todos os cards."))
        assertTrue(generated.endsWith("$FORMAT_BLOCK\nUse \"category\": \"Vocabulário\"."))
    }

    @Test
    fun promptTemplates_haveUniqueIdsAndExpectedCategoryOrderWithFluency() {
        val ids = PromptTemplates.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)

        val grouped = PromptTemplates.all.groupBy { it.category }
        assertEquals(
            listOf("Vocabulário", "Fluência", "Pronúncia", "Conversa"),
            grouped.keys.toList(),
        )

        val fluency = grouped.getValue("Fluência")
        assertEquals(
            listOf("collocations-in-context", "chunks-and-expressions"),
            fluency.map { it.id },
        )

        val collocations = fluency.first { it.id == "collocations-in-context" }
        assertEquals("Collocations em contexto", collocations.title)
        assertEquals("cloze", collocations.cardFormat)
        assertTrue(collocations.isCloze)
        assertTrue(collocations.generatesDeck)

        val chunks = fluency.first { it.id == "chunks-and-expressions" }
        assertEquals("Chunks e expressões prontas", chunks.title)
        assertEquals("basic", chunks.cardFormat)
        assertFalse(chunks.isCloze)
        assertTrue(chunks.generatesDeck)
    }

    @Test
    fun phrasalVerbsPrompt_keepsIdAndFocusesExclusivelyOnPhrasalVerbs() {
        val template = PromptTemplates.all.single { it.id == "phrasal-verbs-and-collocations" }
        assertEquals("Vocabulário", template.category)
        assertEquals("Phrasal verbs do texto", template.title)
        assertEquals("Extraia phrasal verbs úteis que aparecem em um texto.", template.description)
        assertFalse(template.body.contains("colocações", ignoreCase = true))
        assertFalse(template.body.contains("collocations", ignoreCase = true))
        assertFalse(template.isCloze)
    }

    @Test
    fun fluencyPrompts_generateValidFormatBlockAndMatchDeckImporterSchemas() {
        val collocations = PromptTemplates.all.single { it.id == "collocations-in-context" }
        val generatedCollocations = buildPrompt(
            collocations,
            language = "en",
            values = PromptInputValues(text = "Reunião de trabalho"),
        )
        assertTrue(generatedCollocations.contains("professor de inglês"))
        assertTrue(generatedCollocations.contains("TEXTO OU TEMA:\nReunião de trabalho"))
        assertTrue(generatedCollocations.contains("Use \"format\": \"cloze\" em todos os cards."))
        assertTrue(generatedCollocations.endsWith("$FORMAT_BLOCK\nUse \"category\": \"Fluência\"."))

        val chunks = PromptTemplates.all.single { it.id == "chunks-and-expressions" }
        val generatedChunks = buildPrompt(
            chunks,
            language = "es",
            values = PromptInputValues(text = "Entrevistas de emprego"),
        )
        assertTrue(generatedChunks.contains("professor de espanhol"))
        assertTrue(generatedChunks.contains("TEXTO OU TEMA:\nEntrevistas de emprego"))
        assertTrue(generatedChunks.contains("\"format\": \"basic\""))
        assertTrue(generatedChunks.endsWith("$FORMAT_BLOCK\nUse \"category\": \"Fluência\"."))

        val importer = DeckImporter()
        val collocationsJson = """
            {
              "deckName": "Collocations no trabalho",
              "language": "en",
              "category": "Fluência",
              "cards": [
                {
                  "term": "make",
                  "type": "word",
                  "termTranslation": "tomar uma decisão",
                  "example": "We need to ___ a decision before Friday.",
                  "exampleTranslation": "Precisamos tomar uma decisão antes de sexta-feira.",
                  "ipa": "/meɪk/",
                  "note": "make a decision — Evite traduzir literalmente como 'do a decision'. Registro: neutro.",
                  "format": "cloze"
                }
              ]
            }
        """.trimIndent()
        val collocationsResult = importer.parse(collocationsJson) as DeckImportResult.Success
        assertEquals("Fluência", collocationsResult.deck.category)
        assertEquals("cloze", collocationsResult.deck.cards.single().format)

        val chunksJson = """
            {
              "deckName": "Chunks em reuniões",
              "language": "en",
              "category": "Fluência",
              "cards": [
                {
                  "term": "when it comes to",
                  "type": "expression",
                  "termTranslation": "quando se trata de",
                  "example": "When it comes to deadlines, she is very organized.",
                  "exampleTranslation": "Quando se trata de prazos, ela é muito organizada.",
                  "ipa": "/wɛn ɪt kʌmz tu/",
                  "note": "Padrão: when it comes to + substantivo / verbo-ing. Usado na fala e na escrita para introduzir um tópico. Registro: neutro.",
                  "format": "basic"
                }
              ]
            }
        """.trimIndent()
        val chunksResult = importer.parse(chunksJson) as DeckImportResult.Success
        assertEquals("Fluência", chunksResult.deck.category)
        assertEquals("basic", chunksResult.deck.cards.single().format)
    }
}
