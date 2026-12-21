package nl.robbertvdzon.fizzbuzz

import java.io.File
import nl.robbertvdzon.fizzbuzz.api.impl.FizzBuzzMessages
import nl.robbertvdzon.fizzbuzz.encoder.impl.BinaryEncoder
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.tools.exportSnapshots
import nl.robbertvdzon.fizzbuzz.training.impl.FizzBuzzExamples
import nl.robbertvdzon.fizzbuzz.training.impl.TrainingService
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** These tests intentionally pin the article's defaults, including its six mistakes. */
class PublishedExperimentTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test fun publishedResults() {
        val encoder = BinaryEncoder(10)
        val data = FizzBuzzExamples(encoder)
        val train = data.examples(101..1023)
        val model = ModelService(10, 42)
        TrainingService(42).fit(model, train, 500)
        assertTrue(train.all { model.predict(it.input).label == it.target })
        val misses = data.examples(1..100).filter { model.predict(it.input).label != it.target }
        assertEquals(listOf(12,16,24,25,50,79), misses.map { it.number })
        val messages = FizzBuzzMessages(encoder, model)
        assertEquals("FizzBuzz", messages.answer("15"))
        assertEquals("12", messages.answer("12"))
        assertTrue(messages.answer("1024").contains("1023"))
    }

    @Test fun defaultExperimentReproducesEveryPublishedScoreAndMistake() {
        val expected = File("docs/resultaten.txt").readText().replace("\r\n", "\n")
        assertEquals(expected, outputOf())
    }

    @Test fun exportReproducesTheWebsiteWithoutOverwritingIt() {
        val trainingSet = FizzBuzzExamples(BinaryEncoder(10)).examples(101..1023)
        val snapshots = collectSnapshots(trainingSet)
        assertEquals(listOf(0, 1, 10, 100, 500), snapshots.keys.toList())
        val destination = temporaryFolder.newFile("weights.js")
        exportSnapshots(snapshots, destination)
        val expected = File("docs/weights.js").readText().replace("\r\n", "\n")
        assertEquals(expected, destination.readText())
    }
}
