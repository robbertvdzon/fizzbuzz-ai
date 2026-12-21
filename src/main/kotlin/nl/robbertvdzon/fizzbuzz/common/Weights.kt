package nl.robbertvdzon.fizzbuzz.common

/** Momentopname van de twee gewichtsmatrices en hun biases voor de berekeningen op de website. */
data class Weights(
    val w1: Array<DoubleArray>,
    val b1: DoubleArray,
    val w2: Array<DoubleArray>,
    val b2: DoubleArray
)
