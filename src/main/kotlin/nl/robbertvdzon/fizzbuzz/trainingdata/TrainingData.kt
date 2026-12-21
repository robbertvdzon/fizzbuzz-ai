package nl.robbertvdzon.fizzbuzz.trainingdata

import nl.robbertvdzon.fizzbuzz.common.Example

interface TrainingData {
    fun examples(range: IntRange): List<Example>
}
