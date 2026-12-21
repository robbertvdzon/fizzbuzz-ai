package nl.robbertvdzon.fizzbuzz.messages

/** Verwerk één tekstbericht en geef het antwoord als tekst terug. */
interface Messages {
    fun answer(text: String): String
}
