package nl.robbertvdzon.fizzbuzz.model.impl

import kotlin.math.*
import kotlin.random.Random
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.common.Weights
import nl.robbertvdzon.fizzbuzz.model.TrainableModel

class ModelService(private val width: Int, seed: Int, hidden: Int = 64) : TrainableModel {
    private val random = Random(seed)
    private fun weights(rows: Int, cols: Int) = Array(rows) {
        DoubleArray(cols) { random.nextDouble(-1.0, 1.0) * sqrt(6.0 / cols) }
    }
    private val w1 = weights(hidden, width)
    private val b1 = DoubleArray(hidden)
    private val w2 = weights(Label.entries.size, hidden)
    private val b2 = DoubleArray(w2.size)

    fun snapshot() = Weights(
        w1.map { it.copyOf() }.toTypedArray(), b1.copyOf(),
        w2.map { it.copyOf() }.toTypedArray(), b2.copyOf()
    )

    private fun dot(row: DoubleArray, x: DoubleArray): Double {
        var sum = 0.0
        for (i in row.indices) sum += row[i] * x[i]
        return sum
    }

    private fun activate(x: DoubleArray): DoubleArray {
        require(x.size == width)
        return DoubleArray(w1.size) { h -> max(0.0, dot(w1[h], x) + b1[h]) }
    }

    private fun softmax(a: DoubleArray): DoubleArray {
        val scores = DoubleArray(w2.size) { k -> dot(w2[k], a) + b2[k] }
        val highest = scores.max()
        val expScores = scores.map { exp(it - highest) }
        val total = expScores.sum()
        return DoubleArray(scores.size) { expScores[it] / total }
    }

    override fun probabilities(input: DoubleArray) = softmax(activate(input))

    override fun learn(input: DoubleArray, target: Label, rate: Double) {
        val a = activate(input)
        // Afgeleide van cross-entropy na softmax.
        val error = softmax(a)
        error[target.ordinal] -= 1.0

        // Gebruik de oude uitvoergewichten om de fout terug te rekenen.
        for (h in a.indices) {
            if (a[h] <= 0.0) continue
            var slope = 0.0
            for (k in error.indices) slope += w2[k][h] * error[k]
            for (i in input.indices) w1[h][i] -= rate * slope * input[i]
            b1[h] -= rate * slope
        }
        for (k in error.indices) {
            for (h in a.indices) w2[k][h] -= rate * error[k] * a[h]
            b2[k] -= rate * error[k]
        }
    }
}
