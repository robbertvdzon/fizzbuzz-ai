package nl.robbertvdzon.fizzbuzz.common

/** One prediction with probabilities in [Label] order. */
data class Prediction(val label: Label, val probabilities: DoubleArray) {
    /** The probability assigned to the selected class. */
    val probability: Double get() = probabilities[label.ordinal]
}
