package nl.robbertvdzon.fizzbuzz.model

import nl.robbertvdzon.fizzbuzz.common.Label

/** All intermediate values for one prediction. Each array belongs to this calculation. */
data class ForwardPass(
    val input: DoubleArray,
    val hiddenSums: DoubleArray,
    val activations: DoubleArray,
    val scores: DoubleArray,
    val probabilities: DoubleArray,
    val label: Label
)
