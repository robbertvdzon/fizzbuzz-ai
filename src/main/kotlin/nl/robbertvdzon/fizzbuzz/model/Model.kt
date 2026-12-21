package nl.robbertvdzon.fizzbuzz.model

import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.common.Prediction

/** Predict from input bits alone, without access to the correct answer. */
interface Model {
    /** Compute all class probabilities and select the most likely class. */
    fun predict(input: DoubleArray): Prediction
}

/** The trainer also needs to change the weights while learning from labeled examples. */
interface TrainableModel : Model {
    /** Update the network once using the correct class [target] and learning rate [rate]. */
    fun learn(input: DoubleArray, target: Label, rate: Double)
}
