package nl.robbertvdzon.fizzbuzz.report

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.Model

interface Report {
    fun evaluate(model: Model, examples: List<Example>, details: Boolean = false)
}
