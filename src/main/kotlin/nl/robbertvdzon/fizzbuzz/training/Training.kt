package nl.robbertvdzon.fizzbuzz.training

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.TrainableModel

interface Training {
    fun fit(model: TrainableModel, examples: List<Example>, epochs: Int)
}
