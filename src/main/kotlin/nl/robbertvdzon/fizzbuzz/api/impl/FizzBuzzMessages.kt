package nl.robbertvdzon.fizzbuzz.api.impl

import java.util.Locale
import nl.robbertvdzon.fizzbuzz.api.Messages
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.encoder.Encoder
import nl.robbertvdzon.fizzbuzz.model.Model

/** Validate the input, make one prediction and log the probability of the returned answer. */
class FizzBuzzMessages(
    private val encoder: Encoder,
    private val model: Model,
    private val log: (String) -> Unit = ::println
) : Messages {
    override fun answer(text: String): String {
        val number = text.trim().toIntOrNull()
        if (number == null || number !in 1..encoder.maximumInput) {
            val error = "Enter one integer from 1 to ${encoder.maximumInput}."
            log("Input: ${number ?: "invalid"} | Answer: $error | Model probability: N/A")
            return error
        }

        val prediction = model.predict(encoder.encode(number))
        val label = prediction.label
        val answer = if (label == Label.Number) number.toString() else label.name
        val percentage = "%.4f%%".format(Locale.ROOT, prediction.probability * 100)
        log("Input: $number | Answer: $answer | Model probability: $percentage")
        return answer
    }
}
