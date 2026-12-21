package nl.robbertvdzon.fizzbuzz.api.impl

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.UUID
import nl.robbertvdzon.fizzbuzz.api.Messages

// Local subset of the Anthropic Messages API. Each request is independent and uses no tools.
class MessagesApi(private val messages: Messages) {
    private val json = ObjectMapper()
    private val reminder = Regex("(?s)<system-reminder>.*?</system-reminder>")

    fun start(port: Int): HttpServer {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", port), 0)
        server.createContext("/v1/messages") { exchange ->
            exchange.use { handle(it) }
        }
        server.start()
        return server
    }

    private fun handle(http: HttpExchange) {
        if (http.requestMethod != "POST") return fail(http, 405, "POST required")
        if (http.requestURI.path != "/v1/messages") return fail(http, 404, "Unknown route")
        val bytes = http.requestBody.readNBytes(1_048_577)
        if (bytes.size > 1_048_576) return fail(http, 413, "Request too large")
        val body = runCatching { json.readTree(bytes) }.getOrNull()
            ?: return fail(http, 400, "Invalid JSON")
        if (body.path("model").asText() != "fizzbuzz") return fail(http, 404, "Select the fizzbuzz model")
        val text = lastText(body) ?: return fail(http, 400, "Missing user text")
        val answer = messages.answer(text)
        val stream = body.path("stream").asBoolean()
        val message = mapOf(
            "id" to "msg_${UUID.randomUUID()}", "type" to "message",
            "model" to "fizzbuzz", "role" to "assistant",
            "content" to if (stream) emptyList() else listOf(block(answer)),
            "stop_reason" to if (stream) null else "end_turn", "stop_sequence" to null,
            // Count one input number and one answer as placeholder token counts for the API.
            "usage" to mapOf("input_tokens" to 1, "output_tokens" to if (stream) 0 else 1)
        )
        if (stream) sendEvents(http, message, answer) else sendJson(http, 200, message)
    }

    private fun lastText(body: JsonNode): String? {
        val turns = body.path("messages")
        if (!turns.isArray) return null
        val content = turns.lastOrNull { it.path("role").asText() == "user" }?.path("content")
            ?: return null
        val text = when {
            content.isTextual -> content.asText()
            content.isArray -> content.filter { it.path("type").asText() == "text" }
                .joinToString("\n") { it.path("text").asText() }
            else -> return null
        }
        // Preserve the boundary between digits on either side of a reminder.
        return text.replace(reminder, " ").trim().ifEmpty { null }
    }

    private fun block(text: String) = mapOf("type" to "text", "text" to text)

    private fun sendEvents(http: HttpExchange, message: Map<String, Any?>, answer: String) {
        http.responseHeaders.set("Content-Type", "text/event-stream; charset=utf-8")
        http.sendResponseHeaders(200, 0)
        val out = http.responseBody.bufferedWriter()
        fun event(type: String, vararg fields: Pair<String, Any>) {
            val data = json.writeValueAsString(mapOf("type" to type) + fields)
            out.write("event: $type\ndata: $data\n\n")
            out.flush()
        }
        event("message_start", "message" to message)
        event("content_block_start", "index" to 0, "content_block" to block(""))
        event("content_block_delta", "index" to 0,
            "delta" to mapOf("type" to "text_delta", "text" to answer))
        event("content_block_stop", "index" to 0)
        event("message_delta", "delta" to mapOf("stop_reason" to "end_turn", "stop_sequence" to null),
            "usage" to mapOf("output_tokens" to 1))
        event("message_stop")
    }

    private fun fail(http: HttpExchange, status: Int, reason: String) =
        sendJson(http, status, mapOf("type" to "error",
            "error" to mapOf("type" to "invalid_request_error", "message" to reason)))

    private fun sendJson(http: HttpExchange, status: Int, value: Any) {
        val bytes = json.writeValueAsBytes(value)
        http.responseHeaders.set("Content-Type", "application/json")
        http.sendResponseHeaders(status, bytes.size.toLong())
        http.responseBody.write(bytes)
    }
}
