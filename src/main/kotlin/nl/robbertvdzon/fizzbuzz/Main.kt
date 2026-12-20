package nl.robbertvdzon.fizzbuzz

import nl.robbertvdzon.fizzbuzz.impl.*
import nl.robbertvdzon.fizzbuzz.api.MessagesApi

fun main(args: Array<String>) {
    val encoder: Encoder = BinaryEncoder(10)
    val data: TrainingData = TrainingDataService(encoder)
    val train = data.examples(101..1023)
    val report: Report = ReportService()
    val command = args.firstOrNull() ?: "experiment"
    if (command == "export") return exportSnapshots(encoder.width, train)
    require(command in setOf("predict", "serve", "experiment")) { "Gebruik experiment, predict, serve of export" }
    val seeds = if (command == "experiment") listOf(42, 43, 44) else listOf(42)
    for (seed in seeds) {
        val model = ModelService(encoder.width, seed)
        val trainer: Training = TrainingService(seed)
        trainer.fit(model, train, 500)
        when (command) {
            "serve" -> {
                MessagesApi(FizzBuzzMessages(encoder, model)).start(18185)
                println("FizzBuzz op http://127.0.0.1:18185/v1/messages")
            }
            "experiment" -> {
                println("Seed $seed")
                report.evaluate(model, train)
                report.evaluate(model, data.examples(1..100), details = true)
            }
            "predict" -> for (arg in args.drop(1)) {
                val x = encoder.encode(arg.toInt())
                println("$arg  ${model.predict(x)}  ${model.probabilities(x).contentToString()}")
            }
        }
    }
}
