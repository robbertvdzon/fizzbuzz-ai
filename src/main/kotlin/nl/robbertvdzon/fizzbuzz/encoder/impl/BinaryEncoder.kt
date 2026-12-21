package nl.robbertvdzon.fizzbuzz.encoder.impl

import nl.robbertvdzon.fizzbuzz.encoder.Encoder

/** Encode the most significant bit first. For example, 45 becomes 0000101101 in ten bits. */
class BinaryEncoder(override val width: Int) : Encoder {
    init { require(width in 1..30) }

    override val maximumInput = (1 shl width) - 1

    override fun encode(number: Int): DoubleArray {
        require(number in 1..maximumInput)
        return DoubleArray(width) { i -> ((number shr (width - 1 - i)) and 1).toDouble() }
    }
}
