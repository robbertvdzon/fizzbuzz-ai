package nl.robbertvdzon.fizzbuzz.model.impl

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import nl.robbertvdzon.fizzbuzz.common.Label

/** ReLU passes positive sums through and clips negative sums to zero. */
internal fun relu(sum: Double): Double = max(0.0, sum)

/** Convert scores to probabilities. Subtracting the maximum prevents overflow. */
internal fun softmax(scores: DoubleArray): DoubleArray {
    val highest = scores.max()
    val exponentials = DoubleArray(scores.size) { exp(scores[it] - highest) }
    val total = exponentials.sum()
    return DoubleArray(scores.size) { exponentials[it] / total }
}

/**
 * Measure the penalty for assigning little probability to the correct class.
 * This is -ln(P(target)), computed from scores so it still works if P rounds to zero.
 * Subtract the maximum before adding the logarithm to retain precision for large scores.
 */
fun crossEntropyLoss(scores: DoubleArray, target: Label): Double {
    val highest = scores.max()
    val total = scores.sumOf { exp(it - highest) }
    return (highest - scores[target.ordinal]) + ln(total)
}
