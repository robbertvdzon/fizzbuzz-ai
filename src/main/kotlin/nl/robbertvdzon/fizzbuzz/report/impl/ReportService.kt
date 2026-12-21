package nl.robbertvdzon.fizzbuzz.report.impl

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.model.Model
import nl.robbertvdzon.fizzbuzz.model.predict
import nl.robbertvdzon.fizzbuzz.report.Report

class ReportService : Report {
    override fun evaluate(model: Model, examples: List<Example>, details: Boolean) {
        val wrong = examples.filter { model.predict(it.input) != it.target }
        println("${examples.first().number}..${examples.last().number}  correct ${examples.size - wrong.size}/${examples.size}")
        if (!details) return
        for (label in Label.entries) {
            val count = examples.count { it.target == label }
            println("$label  ${count - wrong.count { it.target == label }}/$count")
        }
        for (e in wrong) println("${e.number}  verwacht ${e.target}  voorspeld ${model.predict(e.input)}")
    }
}
