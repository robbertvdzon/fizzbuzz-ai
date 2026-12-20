package nl.robbertvdzon.fizzbuzz.impl

import nl.robbertvdzon.fizzbuzz.*

class BinaryEncoder(override val width: Int) : Encoder {
    init { require(width in 1..30) }

    override fun encode(number: Int): DoubleArray {
        require(number in 1 until (1 shl width))
        return DoubleArray(width) { i -> ((number shr (width - 1 - i)) and 1).toDouble() }
    }
}
