package nl.robbertvdzon.fizzbuzz.training.impl

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.encoder.Encoder

/**
 * Build training or test examples for the range selected by the caller.
 * With ten bits, the example for 45 contains 0000101101 and the target FizzBuzz.
 *
 * The rules supply the expected answer. The model sees only the bits when predicting.
 * Training uses the target afterwards to calculate how to adjust the weights.
 */
class FizzBuzzExamples(private val encoder: Encoder) {
    fun examples(range: IntRange) = range.map { number ->
        // Check multiples of both divisors first so 15 does not get classified as Fizz.
        val target = when {
            number % 15 == 0 -> Label.FizzBuzz
            number % 3 == 0 -> Label.Fizz
            number % 5 == 0 -> Label.Buzz
            else -> Label.Number
        }
        Example(number, encoder.encode(number), target)
    }
}
