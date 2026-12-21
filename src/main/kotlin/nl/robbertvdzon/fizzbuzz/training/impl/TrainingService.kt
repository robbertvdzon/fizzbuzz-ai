package nl.robbertvdzon.fizzbuzz.training.impl

import kotlin.random.Random
import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.TrainableModel
import nl.robbertvdzon.fizzbuzz.training.Training

/** The seed controls shuffling. After each epoch, [afterEpoch] receives its one-based number. */
class TrainingService(
    private val seed: Int,
    private val afterEpoch: (Int) -> Unit = {}
) : Training {
    override fun fit(model: TrainableModel, examples: List<Example>, epochs: Int) {
        // Shuffle a copy so the caller can still report results in the original order.
        val trainingOrder = examples.toMutableList()
        val random = Random(seed)
        repeat(epochs) { epoch ->
            trainingOrder.shuffle(random)
            // Keep the learning rate fixed within each epoch and reduce it for the next one.
            val learningRate = 0.05 / (1 + epoch * 0.005)
            // Each example triggers its own update, even if the top prediction was correct.
            for (example in trainingOrder) {
                model.learn(example.input, example.target, learningRate)
            }
            // Report completed epochs only, after the last update of this pass.
            afterEpoch(epoch + 1)
        }
    }
}
