package nl.robbertvdzon.fizzbuzz.messages

/**
 * Handles the text of one user message. The HTTP adapter extracts the text
 * from the request and wraps the returned answer in JSON or streaming events.
 */
interface Messages {
    /**
     * Turn [text] into a plain text reply for the user.
     *
     * The FizzBuzz implementation accepts one integer from 1 through 1023.
     * It trims whitespace, encodes the number and asks the model for a prediction.
     * For the Number class it returns the number itself. For the other classes
     * it returns the class name.
     *
     * With the published model, `"45"` produces `"FizzBuzz"` and `"23"` produces
     * `"23"`. The server logs the probability separately. Invalid input such as
     * `"1024"` produces a validation message without calling the model.
     */
    fun answer(text: String): String
}
