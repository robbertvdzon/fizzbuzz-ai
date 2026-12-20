package nl.robbertvdzon.fizzbuzz.impl

import nl.robbertvdzon.fizzbuzz.*

class FizzBuzzMessages(private val encoder: Encoder, private val model: Model) : Messages {
    override fun answer(text: String): String {
        val n = text.trim().toIntOrNull()
        if (n == null || n !in 1..1023) return "Geef één geheel getal van 1 tot en met 1023."
        val label = model.predict(encoder.encode(n))
        return if (label == Label.Getal) n.toString() else label.name
    }
}
