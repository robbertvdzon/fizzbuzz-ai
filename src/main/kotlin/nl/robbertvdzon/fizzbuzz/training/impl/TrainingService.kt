package nl.robbertvdzon.fizzbuzz.training.impl

import kotlin.random.Random
import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.TrainableModel
import nl.robbertvdzon.fizzbuzz.training.Training

class TrainingService(
    private val seed: Int,
    private val afterEpoch: (Int) -> Unit = {}
) : Training {
    override fun fit(model: TrainableModel, examples: List<Example>, epochs: Int) {
        val shuffled = examples.toMutableList()
        val random = Random(seed)
        repeat(epochs) { epoch ->
            shuffled.shuffle(random)
            val rate = 0.05 / (1 + epoch * 0.005)
            for (e in shuffled) model.learn(e.input, e.target, rate)
            afterEpoch(epoch + 1)
        }
    }
}
