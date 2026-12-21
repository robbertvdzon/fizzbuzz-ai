package nl.robbertvdzon.fizzbuzz.model.impl

import kotlin.math.sqrt
import kotlin.random.Random
import nl.robbertvdzon.fizzbuzz.common.ExperimentConfig
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.model.ForwardPass
import nl.robbertvdzon.fizzbuzz.model.Prediction
import nl.robbertvdzon.fizzbuzz.model.TrainableModel
import nl.robbertvdzon.fizzbuzz.model.Weights

/**
 * A neural network with one hidden layer. By default, ten input bits feed 64 neurons
 * that produce four class scores. The network never sees the FizzBuzz rules.
 *
 * Each row holds the incoming weights of one neuron or output.
 * `w1[h][i]` connects bit i to neuron h. `w2[k][h]` connects neuron h to class k.
 * The bias contributes even when every input is zero.
 */
class ModelService(
    private val width: Int,
    seed: Int,
    hidden: Int = ExperimentConfig.DEFAULT_HIDDEN,
    private val useBias: Boolean = true,
    private val useRelu: Boolean = true
) : TrainableModel {
    init {
        require(width > 0 && hidden > 0) { "Both layers need at least one input" }
    }

    private val random = Random(seed)

    // Use smaller initial weights when a neuron has more inputs.
    private fun weights(rows: Int, columns: Int) = Array(rows) {
        DoubleArray(columns) { random.nextDouble(-1.0, 1.0) * sqrt(6.0 / columns) }
    }
    private val w1 = weights(hidden, width)
    private val b1 = DoubleArray(hidden)
    private val w2 = weights(Label.entries.size, hidden)
    private val b2 = DoubleArray(w2.size)

    /** Copy each row so later updates cannot change this snapshot. */
    fun snapshot() = Weights(
        w1.map { it.copyOf() }.toTypedArray(), b1.copyOf(),
        w2.map { it.copyOf() }.toTypedArray(), b2.copyOf()
    )

    /** Follow one example from input bits to probabilities without changing any weights. */
    fun explain(input: DoubleArray): ForwardPass {
        require(input.size == width) { "Expected $width inputs, received ${input.size}" }
        val hiddenSums = weightedSums(input, w1, b1)
        // Removing ReLU means passing every sum through unchanged, including negative values.
        val activations = if (useRelu) DoubleArray(hiddenSums.size) { relu(hiddenSums[it]) } else hiddenSums.copyOf()
        val scores = weightedSums(activations, w2, b2)
        val probabilities = softmax(scores)
        val winner = Label.entries.maxBy { probabilities[it.ordinal] }
        return ForwardPass(input.copyOf(), hiddenSums, activations, scores, probabilities, winner)
    }

    /** Each row represents one neuron or output. Multiply, sum, then add its bias. */
    private fun weightedSums(
        inputs: DoubleArray,
        weights: Array<DoubleArray>,
        biases: DoubleArray
    ): DoubleArray = DoubleArray(weights.size) { row ->
        var sum = 0.0
        for (inputIndex in inputs.indices) {
            sum += weights[row][inputIndex] * inputs[inputIndex]
        }
        sum + biases[row]
    }

    override fun predict(input: DoubleArray): Prediction {
        val pass = explain(input)
        return Prediction(pass.label, pass.probabilities)
    }

    override fun learn(input: DoubleArray, target: Label, learningRate: Double) {
        require(learningRate.isFinite() && learningRate > 0)
        val pass = explain(input)

        // Backpropagation uses the original weights throughout both gradient calculations.
        val outputGradients = calculateOutputGradients(pass.probabilities, target)
        val hiddenGradients = calculateHiddenGradients(pass.activations, outputGradients)

        // Gradient descent moves each parameter in the direction that reduces the loss locally.
        updateLayer(w1, b1, input, hiddenGradients, learningRate)
        updateLayer(w2, b2, pass.activations, outputGradients, learningRate)
    }

    /** For softmax followed by cross-entropy, each score gradient is probability minus target. */
    private fun calculateOutputGradients(probabilities: DoubleArray, target: Label): DoubleArray {
        val gradients = probabilities.copyOf()
        gradients[target.ordinal] -= 1.0
        return gradients
    }

    /** Sum the four paths from each neuron to the loss. Inactive ReLUs block the gradient. */
    private fun calculateHiddenGradients(
        activations: DoubleArray,
        outputGradients: DoubleArray
    ): DoubleArray {
        val gradients = DoubleArray(activations.size)
        for (neuronIndex in activations.indices) {
            if (useRelu && activations[neuronIndex] <= 0.0) continue
            for (outputIndex in outputGradients.indices) {
                gradients[neuronIndex] += w2[outputIndex][neuronIndex] * outputGradients[outputIndex]
            }
        }
        return gradients
    }

    /** A weight's gradient includes its input value. A bias always has an implicit input of one. */
    private fun updateLayer(
        weights: Array<DoubleArray>,
        biases: DoubleArray,
        inputs: DoubleArray,
        gradients: DoubleArray,
        learningRate: Double
    ) {
        for (row in gradients.indices) {
            if (gradients[row] == 0.0) continue
            val step = learningRate * gradients[row]
            for (inputIndex in inputs.indices) {
                weights[row][inputIndex] -= step * inputs[inputIndex]
            }
            // Disabled biases stay at their initial value of zero in both layers.
            if (useBias) biases[row] -= step
        }
    }
}
