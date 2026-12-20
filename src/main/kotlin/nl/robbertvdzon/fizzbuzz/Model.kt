package nl.robbertvdzon.fizzbuzz

enum class Label { Getal, Fizz, Buzz, FizzBuzz }

interface Model {
    fun probabilities(input: DoubleArray): DoubleArray
}

interface TrainableModel : Model {
    fun learn(input: DoubleArray, target: Label, rate: Double)
}

fun Model.predict(input: DoubleArray): Label {
    val p = probabilities(input)
    return Label.entries.maxBy { p[it.ordinal] }
}
