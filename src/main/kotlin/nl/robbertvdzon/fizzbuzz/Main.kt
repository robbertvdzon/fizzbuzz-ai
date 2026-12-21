package nl.robbertvdzon.fizzbuzz

import java.net.BindException
import kotlin.system.exitProcess
import nl.robbertvdzon.fizzbuzz.api.MessagesApi
import nl.robbertvdzon.fizzbuzz.encoder.Encoder
import nl.robbertvdzon.fizzbuzz.encoder.impl.BinaryEncoder
import nl.robbertvdzon.fizzbuzz.export.exportSnapshots
import nl.robbertvdzon.fizzbuzz.messages.impl.FizzBuzzMessages
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.report.Report
import nl.robbertvdzon.fizzbuzz.report.impl.ReportService
import nl.robbertvdzon.fizzbuzz.training.FizzBuzzExamples
import nl.robbertvdzon.fizzbuzz.training.Training
import nl.robbertvdzon.fizzbuzz.training.impl.TrainingService

fun main(args: Array<String>) {
    val encoder: Encoder = BinaryEncoder(10)
    val data = FizzBuzzExamples(encoder)
    // Alleen deze 923 voorbeelden mogen de gewichten veranderen. 1..100 blijft apart voor de test.
    val train = data.examples(101..1023)
    val report: Report = ReportService()
    val command = args.firstOrNull() ?: "experiment"
    if (command == "export") return exportSnapshots(encoder.width, train)
    require(command in setOf("predict", "serve", "experiment")) { "Gebruik experiment, predict, serve of export" }
    val seeds = if (command == "experiment") listOf(42, 43, 44) else listOf(42)
    for (seed in seeds) {
        val model = ModelService(encoder.width, seed)
        val epochs = 500
        val serving = command == "serve"
        if (serving) println("Training gestart · ${train.size} voorbeelden · $epochs rondes")
        val trainer: Training = TrainingService(seed) { round ->
            if (serving && round % 100 == 0) println("Training · ronde $round van $epochs")
        }
        trainer.fit(model, train, epochs)
        when (command) {
            "serve" -> {
                println("Training voltooid. De server start nu.")
                val port = 18185
                try {
                    MessagesApi(FizzBuzzMessages(encoder, model)).start(port)
                } catch (e: BindException) {
                    System.err.println("Server niet gestart. Controleer of poort $port al in gebruik is. (${e.message})")
                    exitProcess(1)
                }
                println("Server klaar voor verzoeken op http://127.0.0.1:$port/v1/messages")
            }
            "experiment" -> {
                println("Seed $seed")
                report.evaluate(model, train)
                report.evaluate(model, data.examples(1..100), details = true)
            }
            "predict" -> for (arg in args.drop(1)) {
                val x = encoder.encode(arg.toInt())
                val prediction = model.predict(x)
                println("$arg  ${prediction.label}  ${prediction.probabilities.contentToString()}")
            }
        }
    }
}
