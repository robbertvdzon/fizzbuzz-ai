package nl.robbertvdzon.fizzbuzz.report.impl

import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.Model
import nl.robbertvdzon.fizzbuzz.report.EvaluationResult
import nl.robbertvdzon.fizzbuzz.report.Mistake
import nl.robbertvdzon.fizzbuzz.report.Report

class ReportService : Report {
    override fun evaluate(model: Model, examples: List<Example>): EvaluationResult {
        require(examples.isNotEmpty()) { "Evaluation requires at least one example" }
        val mistakes = examples.mapNotNull { example ->
            val predicted = model.predict(example.input).label
            if (predicted == example.target) null else Mistake(example.number, example.target, predicted)
        }
        return EvaluationResult(examples.groupingBy { it.target }.eachCount(), mistakes)
    }
}
