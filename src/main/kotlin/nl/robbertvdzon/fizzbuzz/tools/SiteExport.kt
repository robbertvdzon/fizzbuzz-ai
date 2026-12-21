package nl.robbertvdzon.fizzbuzz.tools

import com.fasterxml.jackson.databind.ObjectMapper
import java.io.File
import nl.robbertvdzon.fizzbuzz.model.Weights

/** Write a JavaScript lookup table keyed by epoch for the interactive website. */
fun exportSnapshots(snapshots: Map<Int, Weights>, destination: File = File("docs/weights.js")) {
    val json = ObjectMapper().writeValueAsString(snapshots)
    destination.writeText("const weights = " + json + ";\n")
}
