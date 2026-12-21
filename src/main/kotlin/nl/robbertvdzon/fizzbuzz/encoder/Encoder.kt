package nl.robbertvdzon.fizzbuzz.encoder

interface Encoder {
    val width: Int
    fun encode(number: Int): DoubleArray
}
