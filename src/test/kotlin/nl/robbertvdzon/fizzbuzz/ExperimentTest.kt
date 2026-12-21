package nl.robbertvdzon.fizzbuzz

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import nl.robbertvdzon.fizzbuzz.encoder.impl.BinaryEncoder
import nl.robbertvdzon.fizzbuzz.tools.exportSnapshots
import nl.robbertvdzon.fizzbuzz.training.impl.FizzBuzzExamples
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExperimentTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    private fun outputOf(vararg arguments: String): String {
        val original = System.out
        val buffer = ByteArrayOutputStream()
        try {
            System.setOut(PrintStream(buffer, true, Charsets.UTF_8))
            main(arrayOf(*arguments))
        } finally {
            System.setOut(original)
        }
        return buffer.toString(Charsets.UTF_8).replace("\r\n", "\n")
    }

    @Test fun defaultExperimentReproducesEveryPublishedScoreAndMistake() {
        val expected = File("docs/resultaten.txt").readText().replace("\r\n", "\n")
        assertEquals(expected, outputOf())
    }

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

    @Test fun unknownCommandIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { main(arrayOf("unknown")) }
    }

    @Test fun exportReproducesTheWebsiteWithoutOverwritingIt() {
        val trainingSet = FizzBuzzExamples(BinaryEncoder(10)).examples(101..1023)
        val snapshots = collectSnapshots(trainingSet)
        assertEquals(listOf(0, 1, 10, 100, 500), snapshots.keys.toList())
        val destination = temporaryFolder.newFile("weights.js")
        exportSnapshots(snapshots, destination)
        val expected = File("docs/weights.js").readText().replace("\r\n", "\n")
        assertEquals(expected, destination.readText())
    }
}
