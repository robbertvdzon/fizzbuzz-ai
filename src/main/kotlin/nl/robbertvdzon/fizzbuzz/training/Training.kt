package nl.robbertvdzon.fizzbuzz.training

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.TrainableModel

/**
 * Organizes repeated passes over the training set. The trainer chooses the order
 * of examples and the learning rate. [TrainableModel.learn] handles one update.
 */
interface Training {
    /**
     * Train [model] in place using the labeled [examples]. An epoch is one pass
     * through the entire training set. Keep test examples out of this list.
     *
     * For example, when the trainer reaches 105, it gives [TrainableModel.learn]
     * the bits 0001101001, the expected class FizzBuzz and the current learning rate.
     * The model predicts from the bits, compares its probabilities with the target
     * and updates its weights and biases. The next example uses those new values.
     *
     * With 923 examples and [epochs] set to 500, this makes 461,500 calls to learn.
     * There is no return value. Call predict on the same model after fit completes.
     */
    fun fit(model: TrainableModel, examples: List<Example>, epochs: Int)
}
