package nl.robbertvdzon.fizzbuzz

import kotlin.math.exp
import kotlin.math.ln
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.encoder.impl.BinaryEncoder
import nl.robbertvdzon.fizzbuzz.model.Weights
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.model.impl.crossEntropyLoss
import nl.robbertvdzon.fizzbuzz.model.impl.relu
import nl.robbertvdzon.fizzbuzz.model.impl.softmax
import org.junit.Assert.*
import org.junit.Test

class NetworkMathTest {
    private val input = BinaryEncoder(10).encode(105)

    @Test fun reluClipsNegativeInputs() {
        assertEquals(0.0, relu(-3.0), 0.0)
        assertEquals(0.0, relu(0.0), 0.0)
        assertEquals(2.5, relu(2.5), 0.0)
    }

    @Test fun rejectInvalidLayerSizesAndLearningRates() {
        assertThrows(IllegalArgumentException::class.java) { ModelService(0, 42) }
        assertThrows(IllegalArgumentException::class.java) { ModelService(10, 42, 0) }
        val network = ModelService(10, 42)
        for (invalid in listOf(0.0, -0.1, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) { network.learn(input, Label.FizzBuzz, invalid) }
        }
    }

    @Test fun extremeScoresKeepProbabilitiesAndLossFinite() {
        val scores = doubleArrayOf(10000.0, 10000.0, -10000.0, 0.0)
        assertArrayEquals(doubleArrayOf(0.5, 0.5, 0.0, 0.0), softmax(scores), 1e-12)
        assertEquals(20000.0 + ln(2.0), crossEntropyLoss(scores, Label.Buzz), 1e-10)
        val equal = DoubleArray(4) { -1e20 }
        assertEquals(ln(4.0), crossEntropyLoss(equal, Label.Number), 1e-12)
    }

    @Test fun explanationMatchesPredictionAndHasIndependentArrays() {
        val model = ModelService(10, 42)
        val pass = model.explain(input)
        val prediction = model.predict(input)
        assertEquals(prediction.label, pass.label)
        assertArrayEquals(prediction.probabilities, pass.probabilities, 0.0)
        assertEquals(64, pass.hiddenSums.size)
        assertEquals(4, pass.scores.size)
        assertEquals(-ln(prediction.probability), crossEntropyLoss(pass.scores, pass.label), 1e-12)
        pass.input.fill(0.0)
        pass.probabilities.fill(0.0)
        assertArrayEquals(prediction.probabilities, model.predict(input).probabilities, 0.0)
    }

    @Test fun disabledBiasesStayZeroAndLinearNeuronsPassNegativeGradients() {
        val linear = ModelService(10, 42, useBias = false, useRelu = false)
        val before = linear.snapshot()
        val pass = linear.explain(input)
        assertArrayEquals(pass.hiddenSums, pass.activations, 0.0)
        val negative = pass.hiddenSums.indexOfFirst { it < 0.0 }
        assertTrue(negative >= 0)
        linear.learn(input, Label.FizzBuzz, 0.05)
        val after = linear.snapshot()
        assertTrue(after.b1.all { it == 0.0 } && after.b2.all { it == 0.0 })
        assertFalse(before.w1[negative].contentEquals(after.w1[negative]))
    }

    @Test fun inactiveNeuronsAndZeroBitsBlockWeightUpdates() {
        val model = ModelService(10, 42)
        val activations = model.explain(input).activations
        assertTrue(activations.any { it == 0.0 } && activations.any { it > 0.0 })
        val before = model.snapshot()
        model.learn(input, Label.FizzBuzz, 0.05)
        val after = model.snapshot()
        for (neuron in activations.indices) {
            for (bit in input.indices) {
                if (input[bit] == 0.0 || activations[neuron] == 0.0) {
                    assertEquals(before.w1[neuron][bit], after.w1[neuron][bit], 0.0)
                }
            }
            if (activations[neuron] == 0.0) {
                assertEquals(before.b1[neuron], after.b1[neuron], 0.0)
                for (output in before.w2.indices) {
                    assertEquals(before.w2[output][neuron], after.w2[output][neuron], 0.0)
                }
            }
        }
    }

    @Test fun seedControlsInitializationAndSnapshotsStayUnchanged() {
        val model = ModelService(10, 42)
        val original = model.snapshot()
        val sameSeed = ModelService(10, 42).snapshot()
        assertFalse(original.w1.contentDeepEquals(ModelService(10, 43).snapshot().w1))
        model.learn(input, Label.FizzBuzz, 0.05)
        assertTrue(original.w1.contentDeepEquals(sameSeed.w1))
        assertTrue(original.w2.contentDeepEquals(sameSeed.w2))
        assertArrayEquals(original.b1, sameSeed.b1, 0.0)
        assertArrayEquals(original.b2, sameSeed.b2, 0.0)
    }

    /** Independently replay the small, well-scaled first step without using production math helpers. */
    private fun referenceLoss(weights: Weights): Double {
        fun layer(values: DoubleArray, rows: Array<DoubleArray>, biases: DoubleArray) =
            DoubleArray(rows.size) { row ->
                biases[row] + values.indices.sumOf { rows[row][it] * values[it] }
            }
        val hidden = layer(input, weights.w1, weights.b1)
        val activations = DoubleArray(hidden.size) { hidden[it].coerceAtLeast(0.0) }
        val scores = layer(activations, weights.w2, weights.b2)
        return ln(scores.sumOf { exp(it) }) - scores[Label.FizzBuzz.ordinal]
    }

    @Test fun all964GradientsMatchFiniteDifferencesFor105() {
        val model = ModelService(10, 42)
        val before = model.snapshot()
        val rate = 0.05
        model.learn(input, Label.FizzBuzz, rate)
        val after = model.snapshot()

        // Compare the slope across two nearby points to the gradient used by learn.
        val epsilon = 1e-5
        var checked = 0
        fun checkRow(name: String, original: DoubleArray, updated: DoubleArray) {
            for (index in original.indices) {
                val value = original[index]
                original[index] = value + epsilon
                val upper = referenceLoss(before)
                original[index] = value - epsilon
                val lower = referenceLoss(before)
                original[index] = value
                val numerical = (upper - lower) / (2 * epsilon)
                val applied = (value - updated[index]) / rate
                assertEquals("$name[$index]", numerical, applied, 1e-7)
                checked++
            }
        }
        for (row in before.w1.indices) checkRow("w1[$row]", before.w1[row], after.w1[row])
        for (row in before.w2.indices) checkRow("w2[$row]", before.w2[row], after.w2[row])
        checkRow("b1", before.b1, after.b1)
        checkRow("b2", before.b2, after.b2)
        assertEquals(964, checked)
    }
}
