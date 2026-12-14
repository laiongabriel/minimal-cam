package com.laion.minimalcam

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UiStateReadTest {
    @Test
    fun `todo campo do CameraUiState tem leitura`() {
        val sources = locateSources()
        val all = sources.joinToString("\n") { it.readText() }
        val start = all.indexOf("data class CameraUiState(")
        check(start >= 0) { "CameraUiState nao encontrado" }
        val end = all.indexOf("\n)", start)
        check(end > start) { "Fim do CameraUiState nao encontrado" }
        val fields = Regex("""(?m)^    val (\w+):""")
            .findAll(all.substring(start, end))
            .map { it.groupValues[1] }
            .toList()
        val notRead = fields.filter { field ->
            !Regex("""\.${Regex.escape(field)}\b""").containsMatchIn(all)
        }

        assertTrue(
            "Campos escritos e nunca lidos em CameraUiState: $notRead",
            notRead.isEmpty(),
        )
    }

    private fun locateSources(): List<File> {
        val candidates = listOf(
            File("src/main/java"),
            File("app/src/main/java"),
        )
        val root = candidates.firstOrNull { it.exists() }
            ?: error("Fontes nao encontradas a partir de ${File(".").absolutePath}")
        return root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }
}
