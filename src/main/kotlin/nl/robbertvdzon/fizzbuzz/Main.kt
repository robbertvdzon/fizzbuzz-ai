package nl.robbertvdzon.fizzbuzz

import java.net.BindException
import kotlin.system.exitProcess
import nl.robbertvdzon.fizzbuzz.api.impl.FizzBuzzMessages
import nl.robbertvdzon.fizzbuzz.api.impl.MessagesApi
import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.encoder.Encoder
import nl.robbertvdzon.fizzbuzz.encoder.impl.BinaryEncoder
import nl.robbertvdzon.fizzbuzz.model.Model
import nl.robbertvdzon.fizzbuzz.model.Weights
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.report.impl.ReportService
import nl.robbertvdzon.fizzbuzz.tools.exportSnapshots
import nl.robbertvdzon.fizzbuzz.training.impl.FizzBuzzExamples
import nl.robbertvdzon.fizzbuzz.training.impl.TrainingService

private const val INPUT_BITS = 10
private const val DEFAULT_SEED = 42
private const val EPOCHS = 500
private const val SERVER_PORT = 18185

fun main(args: Array<String>) {
    val encoder = BinaryEncoder(INPUT_BITS)
    val dataset = FizzBuzzExamples(encoder)

    // Keep 1..100 out of every training run so we can test on unseen numbers.
    val trainingSet = dataset.examples(101..1023)
    when (args.firstOrNull() ?: "experiment") {
        "experiment" -> runExperiment(trainingSet, dataset.examples(1..100))
        "predict" -> printPredictions(encoder, trainModel(trainingSet), args.drop(1))
        "serve" -> startServer(encoder, trainingSet)
        "export" -> exportSnapshots(collectSnapshots(trainingSet))
        else -> throw IllegalArgumentException("Use experiment, predict, serve or export")
    }
}

/** Train a fresh network. The seed controls both the initial weights and the order of examples. */
private fun trainModel(
    trainingSet: List<Example>,
    seed: Int = DEFAULT_SEED,
    onCheckpoint: (Int, ModelService) -> Unit = { _, _ -> }
): Model {
    val model = ModelService(INPUT_BITS, seed)
    // Epoch zero captures the initial weights before the first update.
    onCheckpoint(0, model)
    val trainer = TrainingService(seed) { epoch -> onCheckpoint(epoch, model) }
    // fit updates this instance in place. Return it with its learned weights.
    trainer.fit(model, trainingSet, EPOCHS)
    return model
}

/** Keep only the epochs used by the interactive article. */
internal fun collectSnapshots(trainingSet: List<Example>): Map<Int, Weights> {
    val checkpoints = setOf(0, 1, 10, 100, EPOCHS)
    val snapshots = linkedMapOf<Int, Weights>()
    trainModel(trainingSet) { epoch, model ->
        if (epoch in checkpoints) snapshots[epoch] = model.snapshot()
    }
    return snapshots
}

/** Compare three starting points on the same split. Only the test report lists individual mistakes. */
private fun runExperiment(trainingSet: List<Example>, testSet: List<Example>) {
    val report = ReportService()
    for (seed in listOf(DEFAULT_SEED, 43, 44)) {
        val model = trainModel(trainingSet, seed)
        println("Seed $seed")
        report.evaluate(model, trainingSet)
        report.evaluate(model, testSet, details = true)
    }
}

private fun printPredictions(encoder: Encoder, model: Model, numbers: List<String>) {
    for (number in numbers) {
        val input = encoder.encode(number.toInt())
        val prediction = model.predict(input)
        println("$number  ${prediction.label}  ${prediction.probabilities.contentToString()}")
    }
}

/** Train once before opening the port. Every request uses the same model until the server stops. */
private fun startServer(encoder: Encoder, trainingSet: List<Example>) {
    println("Training started · ${trainingSet.size} examples · $EPOCHS epochs")
    val model = trainModel(trainingSet) { epoch, _ ->
        if (epoch > 0 && epoch % 100 == 0) println("Training · epoch $epoch of $EPOCHS")
    }
    println("Training complete. Starting the server.")
    val messages = FizzBuzzMessages(encoder, model)
    try {
        MessagesApi(messages).start(SERVER_PORT)
    } catch (error: BindException) {
        System.err.println("Could not start the server. Check whether port $SERVER_PORT is in use. (${error.message})")
        exitProcess(1)
    }
    println("Server ready at http://127.0.0.1:$SERVER_PORT/v1/messages")
}
