package nl.robbertvdzon.fizzbuzz.encoder

/**
 * Converts a game number into the numeric input expected by the network.
 * Training and prediction must use the same encoding so each weight always
 * receives the same kind of input.
 */
interface Encoder {
    /** Number of input values per example. Each hidden neuron has this many input weights. */
    val width: Int

    /** Largest positive number this encoder accepts. */
    val maximumInput: Int

    /**
     * Encode [number] as a vector of exactly [width] values.
     *
     * The ten-bit binary encoder represents 45 as `0000101101`, with the most
     * significant bit first. The four ones select the weights for 32, 8, 4 and 1.
     * The leading zeros keep those positions aligned across different numbers.
     *
     * @return The input vector alone. The training examples supply the target separately.
     * @throws IllegalArgumentException If the number is outside the encoder's range
     * (1 through 1023 for the ten-bit FizzBuzz encoder).
     */
    fun encode(number: Int): DoubleArray
}
