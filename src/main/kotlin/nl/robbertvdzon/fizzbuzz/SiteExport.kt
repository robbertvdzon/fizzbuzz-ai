package nl.robbertvdzon.fizzbuzz

import com.fasterxml.jackson.databind.ObjectMapper
import nl.robbertvdzon.fizzbuzz.impl.ModelService
import nl.robbertvdzon.fizzbuzz.impl.TrainingService
import java.io.File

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
