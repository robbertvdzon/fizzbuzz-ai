package nl.robbertvdzon.fizzbuzz.model.impl

import kotlin.math.*
import kotlin.random.Random
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.common.Prediction
import nl.robbertvdzon.fizzbuzz.common.Weights
import nl.robbertvdzon.fizzbuzz.model.TrainableModel

/**
 * A neural network with one hidden layer. By default, ten input bits feed 64 neurons
 * that produce four class scores. The network never sees the FizzBuzz rules.
 *
 * Each row holds the incoming weights of one neuron or output.
 * `w1[h][i]` connects bit i to neuron h. `w2[k][h]` connects neuron h to class k.
 * The bias contributes even when every input is zero.
 */
class ModelService(private val width: Int, seed: Int, hidden: Int = 64) : TrainableModel {
    private val random = Random(seed)

    // Use smaller initial weights when a neuron has more inputs.
    private fun weights(rows: Int, cols: Int) = Array(rows) {
        DoubleArray(cols) { random.nextDouble(-1.0, 1.0) * sqrt(6.0 / cols) }
    }
    private val w1 = weights(hidden, width)
    private val b1 = DoubleArray(hidden)
    private val w2 = weights(Label.entries.size, hidden)
    private val b2 = DoubleArray(w2.size)

    /** Copy each row so later updates cannot change this snapshot. */
    fun snapshot() = Weights(
        w1.map { it.copyOf() }.toTypedArray(), b1.copyOf(),
        w2.map { it.copyOf() }.toTypedArray(), b2.copyOf()
    )

    /** Multiply corresponding values and add the products. */
    private fun dot(row: DoubleArray, x: DoubleArray): Double {
        var sum = 0.0
        for (i in row.indices) sum += row[i] * x[i]
        return sum
    }

    /** ReLU passes positive sums through and replaces negative sums with zero. */
    private fun activate(x: DoubleArray): DoubleArray {
        require(x.size == width)
        return DoubleArray(w1.size) { h -> max(0.0, dot(w1[h], x) + b1[h]) }
    }

    private fun softmax(activations: DoubleArray): DoubleArray {
        val scores = DoubleArray(w2.size) { k -> dot(w2[k], activations) + b2[k] }
        // Subtract the highest score before taking exponentials to avoid overflow.
        // This shifts all scores equally and preserves the softmax probabilities.
        val highest = scores.max()
        val expScores = scores.map { exp(it - highest) }
        val total = expScores.sum()
        return DoubleArray(scores.size) { expScores[it] / total }
    }

    override fun predict(input: DoubleArray): Prediction {
        val probabilities = softmax(activate(input))
        val winner = Label.entries.maxBy { probabilities[it.ordinal] }
        return Prediction(winner, probabilities)
    }

    override fun learn(input: DoubleArray, target: Label, rate: Double) {
        val activations = activate(input)
        // For softmax with cross-entropy, the loss gradient with respect to each score is probability minus target.
        // Only the correct class has target 1. All other targets are zero.
        val error = softmax(activations)
        error[target.ordinal] -= 1.0

        // Backpropagate through the original output weights before updating them.
        for (h in activations.indices) {
            // Use a zero ReLU derivative for inactive neurons.
            if (activations[h] <= 0.0) continue
            var slope = 0.0
            for (k in error.indices) slope += w2[k][h] * error[k]
            for (i in input.indices) w1[h][i] -= rate * slope * input[i]
            b1[h] -= rate * slope
        }
        // Update the output weights using the activations from the forward pass.
        // A zero activation leaves its weight unchanged, but the output bias can still change.
        for (k in error.indices) {
            for (h in activations.indices) w2[k][h] -= rate * error[k] * activations[h]
            b2[k] -= rate * error[k]
        }
    }
}
