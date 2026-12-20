package nl.robbertvdzon.fizzbuzz

interface Report {
    fun evaluate(model: Model, examples: List<Example>, details: Boolean = false)
}
