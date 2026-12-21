package nl.robbertvdzon.fizzbuzz.encoder

/** Convert a number into exactly [width] input values. */
interface Encoder {
    val width: Int
    fun encode(number: Int): DoubleArray
}
