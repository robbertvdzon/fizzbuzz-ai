package nl.robbertvdzon.fizzbuzz

import com.fasterxml.jackson.databind.ObjectMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import nl.robbertvdzon.fizzbuzz.api.Messages
import nl.robbertvdzon.fizzbuzz.api.impl.FizzBuzzMessages
import nl.robbertvdzon.fizzbuzz.api.impl.MessagesApi
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.encoder.impl.BinaryEncoder
import nl.robbertvdzon.fizzbuzz.model.Model
import nl.robbertvdzon.fizzbuzz.model.Prediction
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.training.impl.FizzBuzzExamples
import nl.robbertvdzon.fizzbuzz.training.impl.TrainingService
import org.junit.Assert.*
import org.junit.Test

class FizzBuzzTest {
    private val encoder = BinaryEncoder(10)
    private val data = FizzBuzzExamples(encoder)

    @Test fun logMatchesTheReturnedPrediction() {
        var calls = 0
        val model = object : Model {
            override fun predict(input: DoubleArray): Prediction {
                calls++
                return Prediction(Label.FizzBuzz, doubleArrayOf(0.05, 0.1, 0.05, 0.8))
            }
        }
        val lines = mutableListOf<String>()
        val messages = FizzBuzzMessages(encoder, model) { lines.add(it) }
        assertEquals("FizzBuzz", messages.answer("45"))
        assertEquals("Input: 45 | Answer: FizzBuzz | Model probability: 80.0000%", lines.single())
        messages.answer("not a number")
        messages.answer("0")
        assertEquals(3, lines.size)
        assertTrue(lines.last().endsWith("Model probability: N/A"))
        assertEquals(1, calls)
    }

    @Test fun bitsAndLabels() {
        assertEquals("0000001111", encoder.encode(15).joinToString("") { it.toInt().toString() })
        assertEquals(1023, data.examples(1..1023).map { it.input.toList() }.distinct().size)
        assertThrows(IllegalArgumentException::class.java) { encoder.encode(1024) }
        assertThrows(IllegalArgumentException::class.java) { encoder.encode(0) }
        assertEquals(listOf(Label.Number, Label.Fizz, Label.Buzz, Label.FizzBuzz),
            listOf(1,3,5,15).map { data.examples(it..it).single().target })
    }

    @Test fun predictionReportsTheHighestProbability() {
        val model = ModelService(10, 42)
        for (n in 1..100) {
            val prediction = model.predict(encoder.encode(n))
            assertEquals(prediction.probabilities.max(), prediction.probability, 0.0)
        }
    }

    @Test fun incompatibleWidthsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { BinaryEncoder(0) }
        assertThrows(IllegalArgumentException::class.java) { BinaryEncoder(31) }
        val model = ModelService(10, 42)
        assertThrows(IllegalArgumentException::class.java) { model.predict(DoubleArray(9)) }
    }

    @Test fun trainingUpdatesBothLayers() {
        val model = ModelService(10, 42)
        val x = encoder.encode(105)
        val before = model.snapshot()
        val p = model.predict(x).probabilities
        assertEquals(1.0, p.sum(), 1e-12)
        model.learn(x, Label.FizzBuzz, 0.05)
        val after = model.snapshot()
        assertFalse(before.w1.contentDeepEquals(after.w1))
        assertFalse(before.w2.contentDeepEquals(after.w2))
        assertTrue(model.predict(x).probabilities[3] > p[3])
        assertFalse(before.b1.contentEquals(after.b1))
        assertFalse(before.b2.contentEquals(after.b2))
        java.io.File("target/step.json").writeText(ObjectMapper().writeValueAsString(after))
    }

    @Test fun publishedResults() {
        val train = data.examples(101..1023)
        val model = ModelService(10, 42)
        TrainingService(42).fit(model, train, 500)
        assertTrue(train.all { model.predict(it.input).label == it.target })
        val misses = data.examples(1..100).filter { model.predict(it.input).label != it.target }
        assertEquals(listOf(12,16,24,25,50,79), misses.map { it.number })
        val messages = FizzBuzzMessages(encoder, model)
        assertEquals("FizzBuzz", messages.answer("15"))
        assertEquals("12", messages.answer("12"))
        assertTrue(messages.answer("1024").contains("1023"))
    }

    @Test fun rejectsUnsupportedMethodsAndOversizedRequestsBeforePrediction() {
        val server = MessagesApi(object : Messages {
            override fun answer(text: String): String = error("Unexpected prediction")
        }).start(0)
        try {
            val client = HttpClient.newHttpClient()
            val endpoint = URI("http://127.0.0.1:${server.address.port}/v1/messages")
            val get = HttpRequest.newBuilder(endpoint).GET().build()
            val payload = HttpRequest.BodyPublishers.ofByteArray(ByteArray(1_048_577))
            val oversized = HttpRequest.newBuilder(endpoint).POST(payload).build()
            val discard = HttpResponse.BodyHandlers.discarding()
            assertEquals(405, client.send(get, discard).statusCode())
            assertEquals(413, client.send(oversized, discard).statusCode())
        } finally {
            server.stop(0)
        }
    }

    @Test fun localMessagesProtocol() {
        val server = MessagesApi(object : Messages {
            override fun answer(text: String) = "input=$text"
        }).start(0)
        try {
            val client = HttpClient.newHttpClient()
            fun post(body: String, path: String = "/v1/messages"): HttpResponse<String> {
                val url = URI("http://127.0.0.1:${server.address.port}$path")
                val request = HttpRequest.newBuilder(url).POST(HttpRequest.BodyPublishers.ofString(body)).build()
                return client.send(request, HttpResponse.BodyHandlers.ofString())
            }
            val body = """{"model":"fizzbuzz","stream":false,"messages":[
              {"role":"user","content":"12"},
              {"role":"user","content":[{"type":"text","text":"<system-reminder>42</system-reminder>15"}]}]}"""
            val answer = post(body)
            assertEquals(200, answer.statusCode())
            assertEquals("input=15", ObjectMapper().readTree(answer.body())["content"][0]["text"].asText())
            val events = post(body.replace("false","true")).body()
            assertTrue(events.contains("event: message_stop"))
            assertTrue(events.contains("input=15"))
            val plainText = """{"model":"fizzbuzz","messages":[{"role":"user","content":"45"}]}"""
            assertTrue(post(plainText).body().contains("input=45"))
            assertEquals(404, post(plainText, "/v1/messages/unknown").statusCode())
            assertEquals(400, post("bad").statusCode())
            assertEquals(400, post("""{"model":"fizzbuzz"}""").statusCode())
            assertEquals(400, post(plainText.replace("user", "assistant")).statusCode())
            assertEquals(400, post(plainText.replace("45", "  ")).statusCode())
            assertEquals(400, post(plainText.replace("\"45\"", "45")).statusCode())
            assertEquals(404, post(body.replace("fizzbuzz","other")).statusCode())
        } finally {
            server.stop(0)
        }
    }
}
