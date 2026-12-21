package nl.robbertvdzon.fizzbuzz.report

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.Model

/**
 * Measure accuracy on a training or held-out set without updating the model.
 * The caller decides how to present the results.
 */
interface Report {
    /**
     * Predict once per example using only its bits. Compare the selected label
     * with the expected class, counting each match once regardless of confidence.
     *
     * For the published seed 42, the 100 test examples yield 94 matches and
     * six mistakes. One mistake is 12, where the model chose Number instead of Fizz.
     *
     * @param examples A non-empty list. The result preserves the order of the mistakes.
     * @return Counts per target class, all mistakes, and overall accuracy.
     */
    fun evaluate(model: Model, examples: List<Example>): EvaluationResult
}
