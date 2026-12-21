package nl.robbertvdzon.fizzbuzz

import nl.robbertvdzon.fizzbuzz.api.impl.FizzBuzzMessages
import nl.robbertvdzon.fizzbuzz.common.ExperimentConfig
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.encoder.impl.BinaryEncoder
import nl.robbertvdzon.fizzbuzz.model.Model
import nl.robbertvdzon.fizzbuzz.model.TrainableModel
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.report.impl.ReportService
import nl.robbertvdzon.fizzbuzz.training.impl.FizzBuzzExamples
import nl.robbertvdzon.fizzbuzz.training.impl.TrainingService
import nl.robbertvdzon.fizzbuzz.training.impl.randomSplit
import org.junit.Assert.*
import org.junit.Test

class TrainingTest {
    private val encoder = BinaryEncoder(6)
    private val examples = FizzBuzzExamples(encoder).examples(1..63)

    @Test fun everyEpochVisitsEachExampleOnceBeforeTheCallback() {
        val visited = mutableListOf<List<Double>>()
        val rates = mutableListOf<Double>()
        val network = object : TrainableModel {
            override fun predict(input: DoubleArray) = error("Training should call learn")
            override fun learn(input: DoubleArray, target: Label, learningRate: Double) {
                visited.add(input.toList())
                rates.add(learningRate)
            }
        }
        val originalOrder = examples.map { it.input.toList() }
        var completed = 0
        TrainingService(42) { epoch ->
            assertEquals(++completed, epoch)
            assertEquals(examples.size, visited.size)
            assertEquals(originalOrder.toSet(), visited.toSet())
            assertEquals(setOf(0.05 / (1 + (epoch - 1) * 0.005)), rates.toSet())
            visited.clear()
            rates.clear()
        }.fit(network, examples, 3)
        assertEquals(3, completed)
        assertEquals(originalOrder, examples.map { it.input.toList() })
    }

    @Test fun evaluationPredictsExactlyOnceAndPreservesTheNetwork() {
        val model = ModelService(6, 42)
        val before = model.snapshot()
        var calls = 0
        val counted = object : Model {
            override fun predict(input: DoubleArray) = model.predict(input).also { calls++ }
        }
        val report = ReportService()
        val result = report.evaluate(counted, examples)
        assertEquals(examples.size, calls)
        assertEquals(examples.size, result.correct + result.mistakes.size)
        assertEquals(result.correct / 63.0, result.accuracy, 0.0)
        val after = model.snapshot()
        assertTrue(before.w1.contentDeepEquals(after.w1))
        assertTrue(before.w2.contentDeepEquals(after.w2))
        assertArrayEquals(before.b1, after.b1, 0.0)
        assertArrayEquals(before.b2, after.b2, 0.0)
        assertThrows(IllegalArgumentException::class.java) { report.evaluate(model, emptyList()) }
    }

    @Test fun randomSplitIsRepeatableAndHasNoOverlap() {
        val split = randomSplit(examples, 10, 42)
        assertEquals(split, randomSplit(examples, 10, 42))
        assertNotEquals(split, randomSplit(examples, 10, 43))
        assertEquals(43, split.training.size)
        assertEquals(10, split.validation.size)
        assertEquals(10, split.test.size)
        val combined = split.training + split.validation + split.test
        assertEquals((1..63).toList(), combined.map { it.number }.sorted())
        assertThrows(IllegalArgumentException::class.java) { randomSplit(examples, 32, 42) }
    }

    @Test fun configurationGuardsTheSplitAndLearningRate() {
        val config = ExperimentConfig(inputBits = 6, testSize = 10)
        assertEquals(1..10, config.testRange)
        assertEquals(11..63, config.trainingRange)
        assertThrows(IllegalArgumentException::class.java) { config.copy(testSize = 63) }
        assertThrows(IllegalArgumentException::class.java) { config.copy(initialLearningRate = Double.NaN) }
        assertThrows(IllegalArgumentException::class.java) { config.copy(hiddenNeurons = 0) }
    }

    @Test fun rejectInvalidTrainingSettings() {
        val config = ExperimentConfig()
        for (invalid in listOf(-1, 0)) {
            assertThrows(IllegalArgumentException::class.java) { config.copy(epochs = invalid) }
            assertThrows(IllegalArgumentException::class.java) { config.copy(testSize = invalid) }
            assertThrows(IllegalArgumentException::class.java) { config.copy(inputBits = invalid) }
            assertThrows(IllegalArgumentException::class.java) { config.copy(serverPort = invalid) }
        }
        assertThrows(IllegalArgumentException::class.java) { config.copy(inputBits = 31) }
        assertThrows(IllegalArgumentException::class.java) { config.copy(serverPort = 65536) }
        assertThrows(IllegalArgumentException::class.java) { config.copy(initialLearningRate = 0.0) }
        assertThrows(IllegalArgumentException::class.java) { config.copy(learningRateDecay = -0.5) }
        assertThrows(IllegalArgumentException::class.java) { config.copy(learningRateDecay = Double.NaN) }
        val model = ModelService(6, 42)
        val trainer = TrainingService(42)
        assertThrows(IllegalArgumentException::class.java) { trainer.fit(model, emptyList(), 1) }
        assertThrows(IllegalArgumentException::class.java) { trainer.fit(model, examples, 0) }
    }

    @Test fun apiRespectsTheInjectedEncoderWidth() {
        for (width in listOf(1, 6, 10, 12)) {
            val encoder = BinaryEncoder(width)
            val model = ModelService(width, 42)
            val messages = FizzBuzzMessages(encoder, model) {}
            val maximum = (1 shl width) - 1
            assertFalse(messages.answer(maximum.toString()).startsWith("Enter"))
            assertEquals("Enter one integer from 1 to $maximum.", messages.answer((maximum + 1).toString()))
        }
    }
}
