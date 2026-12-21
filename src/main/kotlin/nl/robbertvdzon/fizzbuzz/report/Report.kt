package nl.robbertvdzon.fizzbuzz.report

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.Model

/**
 * Measures how often a model chooses the expected class.
 *
 * Run the report on the training set to see how well the model fits the examples
 * it practiced on. Run it again on a held-out test set to check how well it
 * handles new numbers. Neither evaluation changes the weights.
 */
interface Report {
    /**
     * Ask [model] to predict from the input bits of each of the [examples].
     * Compare the winning label with the target and print the number of matches.
     * Each correct answer counts once, regardless of the probability it received.
     *
     * With seed 42, the test summary reads `1..100  correct 94/100`. This means
     * 94 numbers received the correct label. It says nothing about the probability
     * assigned to any individual prediction.
     *
     * Set [details] to true to print the score for each target class and list
     * each mistake. For example, `12  expected Fizz  predicted Number` means
     * the model would return 12 even though the game calls for Fizz.
     *
     * @param examples A non-empty list in display order. The first and last
     * numbers form the range printed in the summary.
     */
    fun evaluate(model: Model, examples: List<Example>, details: Boolean = false)
}
