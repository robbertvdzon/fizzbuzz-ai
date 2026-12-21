package nl.robbertvdzon.fizzbuzz.tools

import com.fasterxml.jackson.databind.ObjectMapper
import java.io.File
import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.training.impl.TrainingService

// Recreate the website snapshots using the same training setup as the server.
fun exportSnapshots(width: Int, trainingSet: List<Example>) {
    val model = ModelService(width, 42)
    val snapshots = linkedMapOf(0 to model.snapshot())
    TrainingService(42) { epoch ->
        if (epoch in listOf(1, 10, 100, 500)) snapshots[epoch] = model.snapshot()
    }.fit(model, trainingSet, 500)
    val file = File("docs/weights.js")
    file.writeText("const weights = " + ObjectMapper().writeValueAsString(snapshots) + ";\n")
}
