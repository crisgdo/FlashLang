package com.cristiano.flashlang.data.repository

import com.cristiano.flashlang.data.local.DeckDao
import com.cristiano.flashlang.data.model.Card
import com.cristiano.flashlang.data.model.Deck
import com.cristiano.flashlang.data.model.DeckWithCards
import com.cristiano.flashlang.data.model.DeckListItem
import com.cristiano.flashlang.data.model.DeckCategoryCount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckRepositoryTest {
    @Test
    fun insertDeckWithCards_returnsIdAndPersistsAssociatedCards() = runBlocking {
        val dao = FakeDeckDao()
        val repository = DeckRepository(dao)
        val deck = Deck(name = "Viagem", language = "en", createdAt = 10)
        val card = Card(
            deckId = 0,
            term = "ticket",
            type = "word",
            termTranslation = "bilhete",
            example = "I need a ticket.",
            exampleTranslation = "Eu preciso de um bilhete.",
        )

        val deckId = repository.insertDeck(deck, listOf(card))
        val insertedCard = repository.getCards(deckId).single()

        assertEquals(1L, deckId)
        assertEquals(card.term, insertedCard.term)
        assertEquals(2.5, insertedCard.easeFactor, 0.0)
        assertEquals(0, insertedCard.intervalDays)
        assertEquals(0, insertedCard.repetitions)
        assertTrue(insertedCard.dueAt <= System.currentTimeMillis())
    }

    @Test
    fun deleteDeck_removesDeckAndItsCards() = runBlocking {
        val dao = FakeDeckDao()
        val repository = DeckRepository(dao)
        val deckId = repository.insertDeck(Deck(name = "Espanhol", language = "es"))
        repository.insertDeck(
            Deck(name = "Outro", language = "es"),
            listOf(Card(deckId = 0, term = "hola", type = "word", termTranslation = "olá", example = "Hola.", exampleTranslation = "Olá.")),
        )

        repository.deleteDeck(deckId)

        assertTrue(repository.getDecks().none { it.id == deckId })
        assertTrue(repository.getCards(deckId).isEmpty())
    }

    @Test
    fun addCard_createsPendingCardWithFreshSchedule() = runBlocking {
        val repository = DeckRepository(FakeDeckDao())
        val deckId = repository.insertDeck(Deck(name = "Viagem", language = "en"))

        val cardId = repository.addCard(deckId, "gate", "word", "portão", "Go to the gate.", "Vá para o portão.")
        val card = repository.getCard(cardId)!!

        assertEquals(2.5, card.easeFactor, 0.0)
        assertEquals(0, card.intervalDays)
        assertEquals(0, card.repetitions)
        assertTrue(card.dueAt <= System.currentTimeMillis())
    }

    @Test
    fun updateCardContent_preservesSpacedRepetitionState() = runBlocking {
        val dao = FakeDeckDao()
        val repository = DeckRepository(dao)
        val deckId = repository.insertDeck(Deck(name = "Viagem", language = "en"))
        val cardId = repository.addCard(deckId, "ticket", "word", "bilhete", "Need a ticket.", "Preciso de bilhete.")
        dao.updateCard(repository.getCard(cardId)!!.copy(easeFactor = 1.7, intervalDays = 12, repetitions = 4, dueAt = 456L))

        repository.updateCardContent(cardId, "boarding pass", "expression", "cartão de embarque", "Show your boarding pass.", "Mostre seu cartão de embarque.")
        val updated = repository.getCard(cardId)!!

        assertEquals("boarding pass", updated.term)
        assertEquals("expression", updated.type)
        assertEquals(1.7, updated.easeFactor, 0.0)
        assertEquals(12, updated.intervalDays)
        assertEquals(4, updated.repetitions)
        assertEquals(456L, updated.dueAt)
    }

    @Test
    fun deleteCard_removesOnlySelectedCard() = runBlocking {
        val repository = DeckRepository(FakeDeckDao())
        val deckId = repository.insertDeck(Deck(name = "Viagem", language = "en"))
        val cardId = repository.addCard(deckId, "gate", "word", "portão", "Go to the gate.", "Vá para o portão.")
        repository.addCard(deckId, "ticket", "word", "bilhete", "Need a ticket.", "Preciso de bilhete.")

        repository.deleteCard(cardId)

        assertEquals(1, repository.getCards(deckId).size)
        assertTrue(repository.getCard(cardId) == null)
    }

    @Test
    fun renameDeck_changesDeckName() = runBlocking {
        val repository = DeckRepository(FakeDeckDao())
        val deckId = repository.insertDeck(Deck(name = "Antigo", language = "es"))

        repository.renameDeck(deckId, "Novo nome")

        assertEquals("Novo nome", repository.getDecks().single().name)
    }

    @Test
    fun categoriesNormalizeCaseRenameEveryDeckAndRemovalKeepsDecks() = runBlocking {
        val repository = DeckRepository(FakeDeckDao())
        val firstId = repository.insertDeck(Deck(name = "Verb forms", language = "en", category = " Pronúncia "))
        val secondId = repository.insertDeck(Deck(name = "Sounds", language = "en", category = "pronúncia"))

        assertEquals("Pronúncia", repository.getDecks().first { it.id == secondId }.category)
        repository.renameCategory("pronúncia", "Fonética")
        assertTrue(repository.getDecks().all { it.category == "Fonética" })

        repository.removeCategory("fonética")
        assertTrue(repository.getDecks().all { it.category == null })
        assertEquals(2, repository.getDecks().size)
        assertTrue(repository.getDecks().any { it.id == firstId })
    }

    @Test
    fun observeDecksWithCardCount_withTimeFlow_updatesPendingCountWhenTimeAdvances() = runBlocking {
        val dao = FakeDeckDao()
        val repository = DeckRepository(dao)
        val deckId = repository.insertDeck(Deck(name = "English", language = "en"))

        dao.insertCards(
            listOf(
                Card(
                    id = 1,
                    deckId = deckId,
                    term = "cat",
                    type = "word",
                    termTranslation = "gato",
                    example = "A cat",
                    exampleTranslation = "Um gato",
                    dueAt = 1000L,
                ),
            ),
        )

        val timeFlow = MutableStateFlow(500L)
        val flow = repository.observeDecksWithCardCount(timeFlow)

        val initialEmission = flow.first()
        assertEquals(1, initialEmission.single().cardCount)
        assertEquals(0, initialEmission.single().pendingCount)

        timeFlow.value = 1500L
        val updatedEmission = flow.first { it.single().pendingCount == 1 }
        assertEquals(1, updatedEmission.single().pendingCount)
    }

    private class FakeDeckDao : DeckDao {
        private val decks = mutableListOf<Deck>()
        private val cards = mutableListOf<Card>()
        private var nextDeckId = 1L
        private var nextCardId = 1L

        override suspend fun insertDeck(deck: Deck): Long {
            val id = nextDeckId++
            decks += deck.copy(id = id)
            return id
        }

        override suspend fun insertCards(cards: List<Card>) {
            cards.forEach { this.cards += it.copy(id = nextCardId++) }
        }

        override suspend fun insertCard(card: Card): Long {
            val id = nextCardId++
            cards += card.copy(id = id)
            return id
        }

        override suspend fun insertDeckWithCards(deck: Deck, cards: List<Card>): Long {
            val id = insertDeck(deck)
            insertCards(cards.map { it.copy(id = 0, deckId = id) })
            return id
        }

        override fun observeDecks(): Flow<List<Deck>> = MutableStateFlow(decks)
        override fun observeDecksWithCardCount(now: Long): Flow<List<DeckListItem>> =
            MutableStateFlow(decks.map { deck ->
                DeckListItem(
                    deck = deck,
                    cardCount = cards.count { it.deckId == deck.id },
                    pendingCount = cards.count { it.deckId == deck.id && it.dueAt <= now },
                    clozeCount = cards.count { it.deckId == deck.id && it.format.trim().equals("cloze", ignoreCase = true) },
                )
            })
        override suspend fun getDecks(): List<Deck> = decks.toList()
        override fun observeCategoryCounts(): Flow<List<DeckCategoryCount>> = MutableStateFlow(
            decks.groupBy { it.category?.trim()?.lowercase() ?: "" }.map { (_, groupedDecks) ->
                DeckCategoryCount(groupedDecks.first().category, groupedDecks.size)
            },
        )
        override suspend fun findCategory(category: String): String? = decks.firstOrNull {
            it.category?.trim()?.equals(category.trim(), ignoreCase = true) == true
        }?.category
        override fun observeCards(deckId: Long): Flow<List<Card>> = MutableStateFlow(cards.filter { it.deckId == deckId })
        override fun observeAllCards(): Flow<List<Card>> = MutableStateFlow(cards.toList())
        override suspend fun getCards(deckId: Long): List<Card> = cards.filter { it.deckId == deckId }
        override suspend fun getAllCards(): List<Card> = cards.toList()
        override suspend fun getCard(cardId: Long): Card? = cards.firstOrNull { it.id == cardId }
        override suspend fun getDueCards(deckId: Long, now: Long): List<Card> = cards.filter { it.deckId == deckId && it.dueAt <= now }
        override suspend fun updateCard(card: Card) {
            val index = cards.indexOfFirst { it.id == card.id }
            if (index >= 0) cards[index] = card
        }

        override suspend fun deleteCard(cardId: Long) {
            cards.removeAll { it.id == cardId }
        }

        override suspend fun deleteCardsForDeck(deckId: Long) {
            cards.removeAll { it.deckId == deckId }
        }

        override suspend fun updateDeckContent(deckId: Long, name: String, language: String, category: String?) {
            val index = decks.indexOfFirst { it.id == deckId }
            if (index >= 0) decks[index] = decks[index].copy(name = name, language = language, category = category)
        }

        override suspend fun renameDeck(deckId: Long, name: String) {
            val index = decks.indexOfFirst { it.id == deckId }
            if (index >= 0) decks[index] = decks[index].copy(name = name)
        }

        override suspend fun updateDeckCategory(deckId: Long, category: String?) {
            val index = decks.indexOfFirst { it.id == deckId }
            if (index >= 0) decks[index] = decks[index].copy(category = category)
        }

        override suspend fun renameCategory(oldCategory: String, newCategory: String) {
            decks.indices.forEach { index ->
                if (decks[index].category?.equals(oldCategory, ignoreCase = true) == true) {
                    decks[index] = decks[index].copy(category = newCategory)
                }
            }
        }

        override suspend fun removeCategory(category: String) {
            decks.indices.forEach { index ->
                if (decks[index].category?.equals(category, ignoreCase = true) == true) {
                    decks[index] = decks[index].copy(category = null)
                }
            }
        }

        override suspend fun replaceDeck(deckId: Long, deck: Deck, cards: List<Card>) {
            updateDeckContent(deckId, deck.name, deck.language, deck.category)
            deleteCardsForDeck(deckId)
            insertCards(cards.map { it.copy(id = 0, deckId = deckId) })
        }

        override suspend fun deleteDeck(deckId: Long) {
            decks.removeAll { it.id == deckId }
            cards.removeAll { it.deckId == deckId }
        }
    }
}
