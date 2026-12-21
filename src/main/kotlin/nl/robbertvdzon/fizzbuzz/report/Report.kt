package nl.robbertvdzon.fizzbuzz.report

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.Model

/** Compare predictions with known answers without updating the model. */
interface Report {
    fun evaluate(model: Model, examples: List<Example>, details: Boolean = false)
}
