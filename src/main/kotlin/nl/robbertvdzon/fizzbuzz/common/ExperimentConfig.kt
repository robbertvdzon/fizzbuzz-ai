package nl.robbertvdzon.fizzbuzz.common

/** The published run uses the defaults. Change one setting at a time for a controlled comparison. */
data class ExperimentConfig(
    val inputBits: Int = 10,
    val hiddenNeurons: Int = DEFAULT_HIDDEN,
    val epochs: Int = 500,
    val seed: Int = 42,
    val initialLearningRate: Double = DEFAULT_RATE,
    val learningRateDecay: Double = DEFAULT_DECAY,
    val testSize: Int = 100,
    val serverPort: Int = 18185
) {
    companion object {
        const val DEFAULT_HIDDEN = 64
        const val DEFAULT_RATE = 0.05
        const val DEFAULT_DECAY = 0.005
    }

    val maximumInput = (1 shl inputBits) - 1
    val testRange = 1..testSize
    val trainingRange = (testSize + 1)..maximumInput

    init {
        require(inputBits in 1..30) { "Input width must be between 1 and 30 bits" }
        require(testSize in 1 until maximumInput) { "Both the test and training sets must contain examples" }
        require(hiddenNeurons > 0 && epochs > 0) { "Specify positive neuron and epoch counts" }
        require(initialLearningRate.isFinite() && initialLearningRate > 0)
        require(learningRateDecay.isFinite() && learningRateDecay >= 0)
        require(serverPort in 1..65535)
    }
}
