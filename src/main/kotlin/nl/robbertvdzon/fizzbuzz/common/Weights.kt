package nl.robbertvdzon.fizzbuzz.common

/** A snapshot of both weight matrices and their biases for the interactive website. */
data class Weights(
    val w1: Array<DoubleArray>,
    val b1: DoubleArray,
    val w2: Array<DoubleArray>,
    val b2: DoubleArray
)
