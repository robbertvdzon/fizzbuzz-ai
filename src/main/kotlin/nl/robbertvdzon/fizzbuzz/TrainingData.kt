package nl.robbertvdzon.fizzbuzz

data class Example(val number: Int, val input: DoubleArray, val target: Label)

interface TrainingData {
    fun examples(range: IntRange): List<Example>
}
