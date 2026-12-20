package nl.robbertvdzon.fizzbuzz

interface Encoder {
    val width: Int
    fun encode(number: Int): DoubleArray
}
