package nl.robbertvdzon.fizzbuzz.export

import com.fasterxml.jackson.databind.ObjectMapper
import java.io.File
import nl.robbertvdzon.fizzbuzz.common.Example
import nl.robbertvdzon.fizzbuzz.model.impl.ModelService
import nl.robbertvdzon.fizzbuzz.training.impl.TrainingService

// Maak de rekenvoorbeelden opnieuw met dezelfde getallen als de server.
fun exportSnapshots(width: Int, train: List<Example>) {
    val model = ModelService(width, 42)
    val snapshots = linkedMapOf(0 to model.snapshot())
    TrainingService(42) { epoch ->
        if (epoch in listOf(1, 10, 100, 500)) snapshots[epoch] = model.snapshot()
    }.fit(model, train, 500)
    val file = File("docs/weights.js")
    file.writeText("const weights = " + ObjectMapper().writeValueAsString(snapshots) + ";\n")
}
