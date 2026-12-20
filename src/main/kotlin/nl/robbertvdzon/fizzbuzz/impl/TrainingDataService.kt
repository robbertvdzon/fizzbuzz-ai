package nl.robbertvdzon.fizzbuzz.impl

import nl.robbertvdzon.fizzbuzz.*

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
