package nl.robbertvdzon.fizzbuzz.messages

/** Process one text message and return a plain text answer. */
interface Messages {
    fun answer(text: String): String
}
