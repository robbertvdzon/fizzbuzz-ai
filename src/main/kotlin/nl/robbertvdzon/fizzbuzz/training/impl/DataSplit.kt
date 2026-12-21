package nl.robbertvdzon.fizzbuzz.training.impl

import kotlin.random.Random
import nl.robbertvdzon.fizzbuzz.common.Example

/** Keep the same three groups for every network in one comparison. */
internal data class DataSplit(
    val training: List<Example>,
    val validation: List<Example>,
    val test: List<Example>
)

/** Reserve equally sized validation and test sets before training any candidate. */
internal fun randomSplit(examples: List<Example>, holdoutSize: Int, seed: Int): DataSplit {
    require(holdoutSize in 1..(examples.size - 1) / 2) { "Leave examples for all three sets" }
    val shuffled = examples.shuffled(Random(seed))
    return DataSplit(
        training = shuffled.drop(2 * holdoutSize),
        validation = shuffled.subList(holdoutSize, 2 * holdoutSize),
        test = shuffled.take(holdoutSize)
    )
}
