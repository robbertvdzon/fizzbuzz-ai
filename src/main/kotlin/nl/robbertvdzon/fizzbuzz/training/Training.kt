package nl.robbertvdzon.fizzbuzz.training

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.TrainableModel

/** Elke ronde verwerkt alle meegegeven voorbeelden één keer. De aanroeper houdt de testset apart. */
interface Training {
    fun fit(model: TrainableModel, examples: List<Example>, epochs: Int)
}
