package nl.robbertvdzon.fizzbuzz.messages.impl

import java.util.Locale
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.encoder.Encoder
import nl.robbertvdzon.fizzbuzz.messages.Messages
import nl.robbertvdzon.fizzbuzz.model.Model

/** Controleert de invoer, vraagt één voorspelling op en logt de modelkans bij het antwoord. */
class FizzBuzzMessages(
    private val encoder: Encoder,
    private val model: Model,
    private val log: (String) -> Unit = ::println
) : Messages {
    override fun answer(text: String): String {
        val n = text.trim().toIntOrNull()
        if (n == null || n !in 1..1023) {
            val error = "Geef één geheel getal van 1 tot en met 1023."
            log("Invoer: ${n ?: "ongeldig"} | Antwoord: $error | Modelkans: n.v.t.")
            return error
        }

        val prediction = model.predict(encoder.encode(n))
        val label = prediction.label
        val answer = if (label == Label.Getal) n.toString() else label.name
        val percentage = "%.4f%%".format(Locale.forLanguageTag("nl-NL"), prediction.probability * 100)
        log("Invoer: $n | Antwoord: $answer | Modelkans: $percentage")
        return answer
    }
}
