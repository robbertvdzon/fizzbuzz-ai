package nl.robbertvdzon.fizzbuzz.training

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.encoder.Encoder

/**
 * Maakt zowel trainings- als testvoorbeelden. De aanroeper bepaalt het bereik.
 * Voor 45 levert dit bij tien bits de invoer 0000101101 en het doel FizzBuzz.
 *
 * De spelregels leveren het antwoord waarmee we de voorspelling vergelijken.
 * Het model krijgt bij het voorspellen alleen de bits. Tijdens het leren gebruikt
 * het daarna het doel om te bepalen hoe de gewichten moeten veranderen.
 */
class FizzBuzzExamples(private val encoder: Encoder) {
    fun examples(range: IntRange) = range.map { n ->
        // Controleer de combinatie eerst, anders wordt 15 al bij Fizz ingedeeld.
        val target = when {
            n % 15 == 0 -> Label.FizzBuzz
            n % 3 == 0 -> Label.Fizz
            n % 5 == 0 -> Label.Buzz
            else -> Label.Getal
        }
        Example(n, encoder.encode(n), target)
    }
}
