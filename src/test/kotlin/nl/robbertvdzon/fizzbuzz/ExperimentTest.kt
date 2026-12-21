package nl.robbertvdzon.fizzbuzz

import com.fasterxml.jackson.databind.ObjectMapper
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import nl.robbertvdzon.fizzbuzz.common.ExperimentConfig
import org.junit.Assert.*
import org.junit.Test

internal fun outputOf(vararg arguments: String, config: ExperimentConfig = ExperimentConfig()): String {
    val original = System.out
    val buffer = ByteArrayOutputStream()
    try {
        System.setOut(PrintStream(buffer, true, Charsets.UTF_8))
        runCommand(arrayOf(*arguments), config)
    } finally {
        System.setOut(original)
    }
    return buffer.toString(Charsets.UTF_8).replace("\r\n", "\n")
}

class ExperimentTest {
    @Test fun predictPrintsOneLabelAndFourProbabilitiesPerNumber() {
        val lines = outputOf("predict", "45", "23").trim().lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0].startsWith("45  FizzBuzz  ["))
        assertTrue(lines[1].startsWith("23  Number  ["))
        for (line in lines) {
            val probabilities = line.substringAfter('[').substringBefore(']').split(", ").map(String::toDouble)
            assertEquals(4, probabilities.size)
            assertEquals(1.0, probabilities.sum(), 1e-12)
        }
    }

    @Test fun invalidArgumentListsAreRejectedBeforeTraining() {
        for (command in listOf("predict", "predict abc", "predict 0", "predict 45 1024", "explain 1 2", "serve 1")) {
            assertThrows(IllegalArgumentException::class.java) { runCommand(command.split(" ").toTypedArray()) }
        }
    }

    @Test fun teachingCommandsWorkOnASmallNetwork() {
        val small = ExperimentConfig(inputBits = 6, hiddenNeurons = 3, testSize = 10, epochs = 2)
        val explanation = outputOf("explain", "45", config = small)
        assertTrue(explanation.contains("Input: [1.0, 0.0, 1.0, 1.0, 0.0, 1.0]"))
        assertTrue(explanation.contains("After ReLU:"))
        assertTrue(explanation.contains("Answer:"))
        val progress = outputOf("progress", config = small)
        assertEquals(listOf("0", "1", "2"), progress.trim().lines().drop(1).map { it.trim().substringBefore(' ') })
        val comparison = outputOf("compare", config = small)
        assertTrue(comparison.contains("43 training, 10 validation, 10 test"))
        assertTrue(comparison.contains("Selected"))
    }

    @Test fun ablationMeasuresEveryEpochFromTheSameStartingWeights() {
        val small = ExperimentConfig(inputBits = 6, testSize = 10, epochs = 3)
        val data = outputOf("ablation", config = small).trim().removePrefix("const ablation = ").removeSuffix(";")
        val curves = ObjectMapper().readTree(data)["curves"]
        assertEquals(4, curves.size())
        for (curve in curves) {
            assertEquals(4, curve["trainingHits"].size())
            assertEquals(4, curve["testHits"].size())
            assertEquals(10, curve["finalTestLabels"].size())
        }
        for (start in listOf(0, 2)) {
            assertEquals(curves[start]["testHits"][0], curves[start + 1]["testHits"][0])
            assertEquals(curves[start]["trainingHits"][0], curves[start + 1]["trainingHits"][0])
        }
    }

    @Test fun unknownCommandIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { runCommand(arrayOf("unknown")) }
    }
}
