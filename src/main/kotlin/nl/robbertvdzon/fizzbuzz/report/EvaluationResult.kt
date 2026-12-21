package nl.robbertvdzon.fizzbuzz.report

import nl.robbertvdzon.fizzbuzz.common.Label

/** Preserve the original prediction so printing a mistake never calls the model again. */
data class Mistake(val number: Int, val expected: Label, val predicted: Label)

/** Accuracy is a fraction between zero and one. Counts are grouped by the expected class. */
data class EvaluationResult(val counts: Map<Label, Int>, val mistakes: List<Mistake>) {
    val total = counts.values.sum()
    val correct = total - mistakes.size
    val accuracy = correct.toDouble() / total
}
