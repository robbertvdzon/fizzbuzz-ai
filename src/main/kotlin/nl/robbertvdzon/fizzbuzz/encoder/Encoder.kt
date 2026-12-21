package nl.robbertvdzon.fizzbuzz.encoder

/** Zet een getal om in precies [width] invoerwaarden voor het netwerk. */
interface Encoder {
    val width: Int
    fun encode(number: Int): DoubleArray
}
