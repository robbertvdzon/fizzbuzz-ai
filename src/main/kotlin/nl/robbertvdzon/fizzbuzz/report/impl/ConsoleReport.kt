package nl.robbertvdzon.fizzbuzz.report.impl

import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.report.EvaluationResult

/** Keep the format of the published experiment independent of the evaluation logic. */
fun EvaluationResult.printSummary(range: IntRange, details: Boolean = false) {
    println("$range  correct $correct/$total")
    if (!details) return
    for (label in Label.entries) {
        val count = counts[label] ?: continue
        val errors = mistakes.count { it.expected == label }
        println("$label  ${count - errors}/$count")
    }
    for (mistake in mistakes) {
        println("${mistake.number}  expected ${mistake.expected}  predicted ${mistake.predicted}")
    }
}
