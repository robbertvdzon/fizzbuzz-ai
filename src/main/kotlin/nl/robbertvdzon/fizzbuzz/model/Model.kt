package nl.robbertvdzon.fizzbuzz.model

import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.common.Prediction

/**
 * A network that can make predictions using its current weights.
 * The server and the evaluation report only need this read-only view.
 */
interface Model {
    /**
     * Predict the class of one encoded [input] without changing the model.
     *
     * In this network, 64 hidden neurons combine the input bits. The output
     * layer turns their activations into four scores. Softmax converts those
     * scores into probabilities in [Label] order.
     *
     * For example, the published model receives the bits `0000101101` for 45.
     * It assigns about 99.9999% to FizzBuzz, so that class wins. The correct
     * answer is never supplied during prediction.
     *
     * @return A [Prediction] with the winning label and all four probabilities.
     * @throws IllegalArgumentException If the input length differs from the network width.
     */
    fun predict(input: DoubleArray): Prediction
}

/**
 * Extends [Model] with a single training step. The trainer controls which
 * example comes next and how many times to visit the training set.
 */
interface TrainableModel : Model {
    /**
     * Update this network in place using one labeled example.
     *
     * First compute the probabilities from [input]. Compare them with the desired
     * distribution, which assigns 1 to [target] and 0 to the other classes.
     * Backpropagation calculates how each weight and bias affects the loss.
     * The learning rate [rate] scales the adjustment made in the opposite
     * direction of that gradient.
     *
     * For example, if the model assigns FizzBuzz a probability of 0.07 for 105,
     * the loss gradient for that score is 0.07 − 1 = −0.93. Even a correct
     * prediction can trigger an update if its probability is below 1.
     * The next prediction uses the updated weights.
     */
    fun learn(input: DoubleArray, target: Label, rate: Double)
}
