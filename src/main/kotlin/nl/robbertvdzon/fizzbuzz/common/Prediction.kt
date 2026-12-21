package nl.robbertvdzon.fizzbuzz.common

/** Eén voorspelling. De kansen staan in dezelfde volgorde als de klassen in [Label]. */
data class Prediction(val label: Label, val probabilities: DoubleArray) {
    /** De kans die het netwerk aan het gekozen antwoord geeft. */
    val probability: Double get() = probabilities[label.ordinal]
}
