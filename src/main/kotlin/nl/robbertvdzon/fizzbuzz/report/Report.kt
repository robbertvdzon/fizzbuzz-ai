package nl.robbertvdzon.fizzbuzz.report

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.Model

/** Vergelijk voorspellingen met bekende antwoorden zonder de gewichten te wijzigen. */
interface Report {
    fun evaluate(model: Model, examples: List<Example>, details: Boolean = false)
}
