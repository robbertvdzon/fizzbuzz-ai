package nl.robbertvdzon.fizzbuzz.model.impl

import kotlin.math.*
import kotlin.random.Random
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.common.Prediction
import nl.robbertvdzon.fizzbuzz.common.Weights
import nl.robbertvdzon.fizzbuzz.model.TrainableModel

/**
 * Een neuraal netwerk met één verborgen laag. Bij de standaardinstellingen gaan
 * tien bits via 64 neuronen naar vier scores. De spelregels komen hier nergens voor.
 *
 * Elke rij bevat de inkomende gewichten van één neuron of uitgang.
 * w1[h][i] verbindt bit i met neuron h. w2[k][h] verbindt neuron h met klasse k.
 * De bijbehorende bias wordt ook opgeteld als alle invoerwaarden nul zijn.
 */
class ModelService(private val width: Int, seed: Int, hidden: Int = 64) : TrainableModel {
    private val random = Random(seed)

    // Hoe meer invoerwaarden we optellen, hoe kleiner we de beginwaarden kiezen.
    private fun weights(rows: Int, cols: Int) = Array(rows) {
        DoubleArray(cols) { random.nextDouble(-1.0, 1.0) * sqrt(6.0 / cols) }
    }
    private val w1 = weights(hidden, width)
    private val b1 = DoubleArray(hidden)
    private val w2 = weights(Label.entries.size, hidden)
    private val b2 = DoubleArray(w2.size)

    /** Kopieer ook de rijen, zodat verder trainen deze momentopname intact laat. */
    fun snapshot() = Weights(
        w1.map { it.copyOf() }.toTypedArray(), b1.copyOf(),
        w2.map { it.copyOf() }.toTypedArray(), b2.copyOf()
    )

    /** Vermenigvuldig bij elkaar horende waarden en tel de producten op. */
    private fun dot(row: DoubleArray, x: DoubleArray): Double {
        var sum = 0.0
        for (i in row.indices) sum += row[i] * x[i]
        return sum
    }

    /** ReLU laat de positieve sommen door en vervangt negatieve sommen door nul. */
    private fun activate(x: DoubleArray): DoubleArray {
        require(x.size == width)
        return DoubleArray(w1.size) { h -> max(0.0, dot(w1[h], x) + b1[h]) }
    }

    private fun softmax(a: DoubleArray): DoubleArray {
        val scores = DoubleArray(w2.size) { k -> dot(w2[k], a) + b2[k] }
        // Dezelfde score van alle scores aftrekken houdt de exponenten klein.
        // De verhoudingen tussen de kansen blijven daarbij gelijk.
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
        val a = activate(input)
        // Voor softmax met cross-entropy is de helling per score gelijk aan kans − doel.
        // Alleen de juiste klasse heeft doel 1. De andere drie hebben doel 0.
        val error = softmax(a)
        error[target.ordinal] -= 1.0

        // Gebruik de oude uitvoergewichten om de fout terug te rekenen.
        for (h in a.indices) {
            // Voor een inactief neuron nemen we de helling van ReLU als nul.
            if (a[h] <= 0.0) continue
            var slope = 0.0
            for (k in error.indices) slope += w2[k][h] * error[k]
            for (i in input.indices) w1[h][i] -= rate * slope * input[i]
            b1[h] -= rate * slope
        }
        // Nu mag W₂ veranderen. Een neuron met activatie nul draagt niets bij
        // aan dit gewicht, maar de bias van de uitgang kan wel veranderen.
        for (k in error.indices) {
            for (h in a.indices) w2[k][h] -= rate * error[k] * a[h]
            b2[k] -= rate * error[k]
        }
    }
}
