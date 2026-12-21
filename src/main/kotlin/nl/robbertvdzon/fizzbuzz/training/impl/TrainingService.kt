package nl.robbertvdzon.fizzbuzz.training.impl

import kotlin.random.Random
import nl.robbertvdzon.fizzbuzz.common.ExperimentConfig
import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.TrainableModel
import nl.robbertvdzon.fizzbuzz.training.Training

/** The seed controls shuffling. After each epoch, [afterEpoch] receives its one-based number. */
class TrainingService(
    private val seed: Int,
    private val initialLearningRate: Double = ExperimentConfig.DEFAULT_RATE,
    private val learningRateDecay: Double = ExperimentConfig.DEFAULT_DECAY,
    private val afterEpoch: (Int) -> Unit = {}
) : Training {
    override fun fit(model: TrainableModel, examples: List<Example>, epochs: Int) {
        require(examples.isNotEmpty() && epochs > 0)
        // Shuffle a copy so the caller can still report results in the original order.
        val trainingOrder = examples.toMutableList()
        val random = Random(seed)
        repeat(epochs) { epoch ->
            trainingOrder.shuffle(random)
            // Keep the learning rate fixed within each epoch and reduce it for the next one.
            val learningRate = initialLearningRate / (1 + epoch * learningRateDecay)
            // Each example triggers its own update, even if the top prediction was correct.
            for (example in trainingOrder) {
                model.learn(example.input, example.target, learningRate)
            }
            // Report completed epochs only, after the last update of this pass.
            afterEpoch(epoch + 1)
        }
    }
}
