package nl.robbertvdzon.fizzbuzz.model

import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.common.Prediction

interface Model {
    fun probabilities(input: DoubleArray): DoubleArray
}

interface TrainableModel : Model {
    fun learn(input: DoubleArray, target: Label, rate: Double)
}

fun Model.predict(input: DoubleArray): Label = prediction(input).label

fun Model.prediction(input: DoubleArray): Prediction {
    val p = probabilities(input)
    val winner = Label.entries.maxBy { p[it.ordinal] }
    return Prediction(winner, p[winner.ordinal])
}
