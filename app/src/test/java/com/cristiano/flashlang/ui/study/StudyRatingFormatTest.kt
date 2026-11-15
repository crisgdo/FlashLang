package com.cristiano.flashlang.ui.study

import com.cristiano.flashlang.data.model.Card
import com.cristiano.flashlang.data.scheduler.ReviewRating
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyRatingFormatTest {

    @Test
    fun formatIntervalDays_returnsExpectedRepresentations() {
        assertEquals("1 d", formatIntervalDays(0))
        assertEquals("1 d", formatIntervalDays(1))
        assertEquals("2 d", formatIntervalDays(2))
        assertEquals("15 d", formatIntervalDays(15))
        assertEquals("29 d", formatIntervalDays(29))
        assertEquals("1 m", formatIntervalDays(30))
        assertEquals("2 m", formatIntervalDays(45))
        assertEquals("2 m", formatIntervalDays(60))
        assertEquals("12 m", formatIntervalDays(364))
        assertEquals("1 a", formatIntervalDays(365))
        assertEquals("2 a", formatIntervalDays(730))
    }

    @Test
    fun formatPredictedInterval_againRating_alwaysReturnsTwoMinutes() {
        val newCard = Card(
            deckId = 1L,
            term = "test",
            type = "word",
            termTranslation = "teste",
            example = "test example",
            exampleTranslation = "exemplo teste",
        )
        val matureCard = newCard.copy(
            intervalDays = 60,
            repetitions = 5,
            easeFactor = 2.6,
        )

        assertEquals("2 min", formatPredictedInterval(newCard, ReviewRating.AGAIN))
        assertEquals("2 min", formatPredictedInterval(matureCard, ReviewRating.AGAIN))
    }

    @Test
    fun formatPredictedInterval_newCard_differentiatesInitialIntervals() {
        val card = Card(
            deckId = 1L,
            term = "hello",
            type = "word",
            termTranslation = "olá",
            example = "hello world",
            exampleTranslation = "olá mundo",
            repetitions = 0,
            intervalDays = 0,
            easeFactor = 2.5,
        )

        assertEquals("2 min", formatPredictedInterval(card, ReviewRating.AGAIN))
        assertEquals("10 min", formatPredictedInterval(card, ReviewRating.HARD))
        assertEquals("15 min", formatPredictedInterval(card, ReviewRating.GOOD))
        assertEquals("4 d", formatPredictedInterval(card, ReviewRating.EASY))
    }

    @Test
    fun formatPredictedInterval_cardInLearningWithRepetitions_differentiatesInitialIntervals() {
        val card = Card(
            deckId = 1L,
            term = "respond",
            type = "word",
            termTranslation = "responder",
            example = "respond quickly",
            exampleTranslation = "responda rapidamente",
            repetitions = 2,
            intervalDays = 3,
            easeFactor = 2.5,
        )

        assertEquals("2 min", formatPredictedInterval(card, ReviewRating.AGAIN))
        assertEquals("10 min", formatPredictedInterval(card, ReviewRating.HARD))
        assertEquals("15 min", formatPredictedInterval(card, ReviewRating.GOOD))
        assertEquals("4 d", formatPredictedInterval(card, ReviewRating.EASY))
    }

    @Test
    fun formatPredictedInterval_cardWithOneDayInterval_remainsInLearningPhase() {
        val card = Card(
            deckId = 1L,
            term = "learn",
            type = "word",
            termTranslation = "aprender",
            example = "learn kotlin",
            exampleTranslation = "aprenda kotlin",
            repetitions = 1,
            intervalDays = 1,
            easeFactor = 2.5,
        )

        assertEquals("2 min", formatPredictedInterval(card, ReviewRating.AGAIN))
        assertEquals("10 min", formatPredictedInterval(card, ReviewRating.HARD))
        assertEquals("15 min", formatPredictedInterval(card, ReviewRating.GOOD))
        assertEquals("4 d", formatPredictedInterval(card, ReviewRating.EASY))
    }

    @Test
    fun formatPredictedInterval_graduatedCardAtThreshold_predictsDays() {
        val card = Card(
            deckId = 1L,
            term = "master",
            type = "word",
            termTranslation = "dominar",
            example = "master a language",
            exampleTranslation = "dominar um idioma",
            repetitions = 1,
            intervalDays = 4,
            easeFactor = 2.5,
        )

        assertEquals("2 min", formatPredictedInterval(card, ReviewRating.AGAIN))
        assertEquals("5 d", formatPredictedInterval(card, ReviewRating.HARD))
        assertEquals("10 d", formatPredictedInterval(card, ReviewRating.GOOD))
        assertEquals("13 d", formatPredictedInterval(card, ReviewRating.EASY))
    }

    @Test
    fun formatPredictedInterval_matureCard_predictsDaysAndMonths() {
        val card = Card(
            deckId = 1L,
            term = "fluent",
            type = "word",
            termTranslation = "fluente",
            example = "fluent speaker",
            exampleTranslation = "falante fluente",
            repetitions = 3,
            intervalDays = 15,
            easeFactor = 2.5,
        )

        assertEquals("2 min", formatPredictedInterval(card, ReviewRating.AGAIN))
        assertEquals("18 d", formatPredictedInterval(card, ReviewRating.HARD))
        assertEquals("1 m", formatPredictedInterval(card, ReviewRating.GOOD))
        assertEquals("2 m", formatPredictedInterval(card, ReviewRating.EASY))
    }
}
