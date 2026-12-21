package nl.robbertvdzon.fizzbuzz

import com.fasterxml.jackson.databind.ObjectMapper
import java.net.BindException
import java.util.Locale
import kotlin.system.exitProcess
import nl.robbertvdzon.fizzbuzz.api.impl.FizzBuzzMessages
import nl.robbertvdzon.fizzbuzz.api.impl.MessagesApi
import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.common.Label
import nl.robbertvdzon.fizzbuzz.common.ExperimentConfig
import nl.robbertvdzon.fizzbuzz.encoder.Encoder
import nl.robbertvdzon.fizzbuzz.encoder.impl.BinaryEncoder
import nl.robbertvdzon.fizzbuzz.model.Weights
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.model.impl.crossEntropyLoss
import nl.robbertvdzon.fizzbuzz.report.impl.ReportService
import nl.robbertvdzon.fizzbuzz.report.impl.printSummary
import nl.robbertvdzon.fizzbuzz.tools.exportSnapshots
import nl.robbertvdzon.fizzbuzz.training.impl.FizzBuzzExamples
import nl.robbertvdzon.fizzbuzz.training.impl.TrainingService
import nl.robbertvdzon.fizzbuzz.training.impl.randomSplit

private const val USAGE = "Usage: java -jar target/fizzbuzz.jar [experiment | predict N... | explain N | progress | ablation | compare | serve | export]"

fun main(args: Array<String>) {
    try {
        runCommand(args)
    } catch (error: IllegalArgumentException) {
        System.err.println(error.message)
        System.err.println(USAGE)
        exitProcess(2)
    } catch (error: BindException) {
        System.err.println("Could not start the server. Check whether the port is in use. (${error.message})")
        exitProcess(1)
    }
}

/** Validate all arguments before training or printing the first answer. */
internal fun runCommand(args: Array<String>, config: ExperimentConfig = ExperimentConfig()) {
    val command = args.firstOrNull() ?: "experiment"
    val encoder = BinaryEncoder(config.inputBits)
    val dataset = FizzBuzzExamples(encoder)
    val arguments = args.drop(1)
    if (command in listOf("predict", "explain")) {
        val numbers = parseNumbers(arguments, encoder.maximumInput)
        require(command != "explain" || numbers.size == 1) { "Explain accepts exactly one number" }
        val model = trainModel(config, dataset.examples(config.trainingRange))
        for (number in numbers) {
            printPrediction(model, encoder, number, explain = command == "explain")
        }
        return
    }

    require(arguments.isEmpty()) { "Unexpected arguments for $command" }
    // Only the randomized comparison uses a different split.
    val trainingSet by lazy { dataset.examples(config.trainingRange) }
    val testSet by lazy { dataset.examples(config.testRange) }
    when (command) {
        "experiment" -> runExperiment(config, trainingSet, testSet)
        "progress" -> showProgress(config, trainingSet, testSet)
        "ablation" -> printAblation(config, trainingSet, testSet)
        "compare" -> compareNetworks(config, dataset.examples(1..config.maximumInput))
        "serve" -> startServer(config, encoder, trainingSet)
        "export" -> exportSnapshots(collectSnapshots(trainingSet, config))
        else -> throw IllegalArgumentException("Unknown command '$command'")
    }
}

private fun parseNumbers(arguments: List<String>, maximum: Int): List<Int> {
    require(arguments.isNotEmpty()) { "Provide at least one number" }
    return arguments.map { text ->
        text.toIntOrNull()?.takeIf { it in 1..maximum }
            ?: throw IllegalArgumentException("Invalid input '$text'. Enter an integer from 1 to $maximum.")
    }
}

/** All commands use the same initialization, training order and learning rate schedule. */
private fun trainModel(
    config: ExperimentConfig,
    trainingSet: List<Example>,
    useBias: Boolean = true,
    useRelu: Boolean = true,
    onCheckpoint: (Int, ModelService) -> Unit = { _, _ -> }
): ModelService {
    val model = ModelService(config.inputBits, config.seed, config.hiddenNeurons, useBias, useRelu)
    onCheckpoint(0, model)
    val trainer = TrainingService(config.seed, config.initialLearningRate, config.learningRateDecay) { epoch ->
        onCheckpoint(epoch, model)
    }
    trainer.fit(model, trainingSet, config.epochs)
    return model
}

private fun checkpoints(config: ExperimentConfig) = setOf(0, 1, 10, 100, config.epochs)

internal fun collectSnapshots(
    trainingSet: List<Example>,
    config: ExperimentConfig = ExperimentConfig()
): Map<Int, Weights> {
    val snapshots = linkedMapOf<Int, Weights>()
    val epochs = checkpoints(config)
    trainModel(config, trainingSet) { epoch, model ->
        if (epoch in epochs) snapshots[epoch] = model.snapshot()
    }
    return snapshots
}

/** Reproduce the original experiment. Keep these numbers separate from model selection. */
private fun runExperiment(config: ExperimentConfig, training: List<Example>, test: List<Example>) {
    val report = ReportService()
    for (offset in 0..2) {
        val seed = config.seed + offset
        val model = trainModel(config.copy(seed = seed), training)
        println("Seed $seed")
        report.evaluate(model, training).printSummary(config.trainingRange)
        report.evaluate(model, test).printSummary(config.testRange, details = true)
    }
}

private fun printPrediction(model: ModelService, encoder: Encoder, number: Int, explain: Boolean) {
    val input = encoder.encode(number)
    if (!explain) {
        val prediction = model.predict(input)
        println("$number  ${prediction.label}  ${prediction.probabilities.contentToString()}")
        return
    }
    val pass = model.explain(input)
    println("Input: ${pass.input.contentToString()}")
    println("Hidden sums: ${pass.hiddenSums.contentToString()}")
    println("After ReLU: ${pass.activations.contentToString()}")
    println("Scores: ${pass.scores.contentToString()}")
    println("Class order: ${Label.entries}")
    println("Probabilities: ${pass.probabilities.contentToString()}")
    println("Answer: " + if (pass.label == Label.Number) number.toString() else pass.label.name)
}

private fun Double.percent() = "%.2f%%".format(Locale.ROOT, this * 100)

/** Measure the fixed experiment at the same checkpoints as the website. */
private fun showProgress(config: ExperimentConfig, training: List<Example>, test: List<Example>) {
    val report = ReportService()
    val epochs = checkpoints(config)
    println("Epoch  Training loss  Training accuracy  Test accuracy")
    trainModel(config, training) { epoch, model ->
        if (epoch in epochs) {
            var totalLoss = 0.0
            var correct = 0
            for (example in training) {
                val pass = model.explain(example.input)
                totalLoss += crossEntropyLoss(pass.scores, example.target)
                if (pass.label == example.target) correct++
            }
            val loss = totalLoss / training.size
            val trainAccuracy = correct.toDouble() / training.size
            val testAccuracy = report.evaluate(model, test).accuracy
            println("%5d  %13.6f  %17s  %13s".format(Locale.ROOT, epoch, loss, trainAccuracy.percent(), testAccuracy.percent()))
        }
    }
}

private data class Candidate(val size: Int, val model: ModelService, val validationHits: Int)

/** Select on validation accuracy alone. In a tie, keep the smaller network. */
private fun compareNetworks(config: ExperimentConfig, examples: List<Example>) {
    val sizes = listOf(8, 16, 32, 64, 128)
    val report = ReportService()
    // Reproduce the article's fixed split for each size. Do not select a model from these scores.
    val fixedTraining = examples.filter { it.number in config.trainingRange }
    val fixedTest = examples.filter { it.number in config.testRange }
    println("Fixed split: ${config.trainingRange} training, ${config.testRange} test")
    println("Neurons  Training accuracy  Test accuracy")
    for (size in sizes) {
        val model = trainModel(config.copy(hiddenNeurons = size), fixedTraining)
        val trainAccuracy = report.evaluate(model, fixedTraining).accuracy
        val testAccuracy = report.evaluate(model, fixedTest).accuracy
        println("%7d  %17s  %13s".format(size, trainAccuracy.percent(), testAccuracy.percent()))
    }

    val split = randomSplit(examples, config.testSize, config.seed)
    println("Random split (seed ${config.seed}): ${split.training.size} training, ${split.validation.size} validation, ${split.test.size} test")
    println("Neurons  Training accuracy  Validation accuracy")
    val candidates = sizes.map { size ->
        val model = trainModel(config.copy(hiddenNeurons = size), split.training)
        val training = report.evaluate(model, split.training)
        val validation = report.evaluate(model, split.validation)
        println("%7d  %17s  %19s".format(size, training.accuracy.percent(), validation.accuracy.percent()))
        Candidate(size, model, validation.correct)
    }
    val (size, winner) = candidates.maxBy { it.validationHits }
    val test = report.evaluate(winner, split.test)
    println("Selected $size neurons. Test: ${test.correct}/${test.total} (${test.accuracy.percent()})")
}

/** Train once before opening the port. Every request reuses the same model. */
private fun startServer(config: ExperimentConfig, encoder: Encoder, trainingSet: List<Example>) {
    println("Training started · ${trainingSet.size} examples · ${config.epochs} epochs")
    val model = trainModel(config, trainingSet) { epoch, _ ->
        if (epoch > 0 && epoch % 100 == 0) println("Training · epoch $epoch of ${config.epochs}")
    }
    println("Training complete. Starting the server.")
    MessagesApi(FizzBuzzMessages(encoder, model)).start(config.serverPort)
    println("Server ready at http://127.0.0.1:${config.serverPort}/v1/messages")
}

/** The website plots counts, so the percentages can be calculated without rounding the data. */
private data class AccuracyCurve(
    val bias: Boolean,
    val relu: Boolean,
    val trainingHits: MutableList<Int> = mutableListOf(),
    val testHits: MutableList<Int> = mutableListOf(),
    val finalTestLabels: MutableList<Label> = mutableListOf()
)

/** Recreate the same initial weights and shuffle sequence for each combination of switches. */
private fun printAblation(config: ExperimentConfig, training: List<Example>, test: List<Example>) {
    val curves = listOf(
        AccuracyCurve(bias = false, relu = false),
        AccuracyCurve(bias = true, relu = false),
        AccuracyCurve(bias = false, relu = true),
        AccuracyCurve(bias = true, relu = true)
    )
    fun hits(model: ModelService, examples: List<Example>) = examples.count { example ->
        val prediction = model.predict(example.input)
        check(prediction.probabilities.all { it.isFinite() }) { "Non-finite probability for ${example.number}" }
        prediction.label == example.target
    }
    for (curve in curves) {
        val trained = trainModel(config, training, curve.bias, curve.relu) { _, model ->
            curve.trainingHits.add(hits(model, training))
            curve.testHits.add(hits(model, test))
        }
        // Equal accuracy can hide different errors. Retain the final answers in test-set order.
        test.mapTo(curve.finalTestLabels) { trained.predict(it.input).label }
    }
    val data = mapOf("trainingSize" to training.size, "testSize" to test.size, "curves" to curves)
    println("const ablation = " + ObjectMapper().writeValueAsString(data) + ";")
}
