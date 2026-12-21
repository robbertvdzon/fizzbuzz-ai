package nl.robbertvdzon.fizzbuzz.trainingdata.impl

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.encoder.Encoder
import nl.robbertvdzon.fizzbuzz.trainingdata.TrainingData

class TrainingDataService(private val encoder: Encoder) : TrainingData {
    override fun examples(range: IntRange) = range.map { n ->
        val target = when {
            n % 15 == 0 -> Label.FizzBuzz
            n % 3 == 0 -> Label.Fizz
            n % 5 == 0 -> Label.Buzz
            else -> Label.Getal
        }
        Example(n, encoder.encode(n), target)
    }
}
