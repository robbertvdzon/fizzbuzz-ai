package nl.robbertvdzon.fizzbuzz.model

import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.common.Prediction

/** Alleen voorspellen. De aanroeper geeft de bits mee, zonder het juiste antwoord. */
interface Model {
    /** Bereken alle klassekansen en kies de klasse met de hoogste kans. */
    fun predict(input: DoubleArray): Prediction
}

/** De trainer gebruikt dit uitgebreidere contract om ook gewichten te kunnen aanpassen. */
interface TrainableModel : Model {
    /** Voer één update uit met het juiste antwoord [target] en leersnelheid [rate]. */
    fun learn(input: DoubleArray, target: Label, rate: Double)
}
