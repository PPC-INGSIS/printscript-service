package snippetsearcher.printscript.linting

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import snippetsearcher.printscript.common.Limits
import snippetsearcher.printscript.common.deeplyNestedCode
import snippetsearcher.printscript.common.infosOf
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Cada linteo deja un INFO con la versión y cuántas violaciones encontró, y nunca el código.
 *
 * Mismas anotaciones que LintingControllerTest: Spring reusa ese contexto en vez de levantar otro.
 */
@WebMvcTest(LintingController::class)
@AutoConfigureMockMvc(addFilters = false)
@EnableConfigurationProperties(Limits::class)
@Import(LintingService::class)
class LintingLogTest(
    @Autowired private val mockMvc: MockMvc,
) {
    private val json = JsonMapper()

    @Test
    fun `un snippet que cumple deja un INFO con cero violaciones`() {
        val logs = infosOf(LintingController::class.java) { lint("println(1);") }

        assertEquals(listOf("Linteo con la versión 1.0: 0 violaciones"), logs)
    }

    @Test
    fun `un snippet que no cumple deja un INFO con cuantas violaciones`() {
        val rules = mapOf("println-argument" to true)

        val logs = infosOf(LintingController::class.java) { lint("println(1 + 2);", rules) }

        assertEquals(listOf("Linteo con la versión 1.0: 1 violaciones"), logs)
    }

    // Demasiado anidamiento: el linteo se corta con un error y devuelve lo que encontró hasta ahí
    @Test
    fun `un linteo que se corta con un error lo dice en el INFO`() {
        val logs = infosOf(LintingController::class.java) { lint(deeplyNestedCode) }

        assertEquals(1, logs.size)
        assertTrue(logs.single().endsWith("y un error"), "el log no dice que hubo un error: $logs")
    }

    // El código es del usuario y puede ser largo: no va al log
    @Test
    fun `el log no incluye el codigo del snippet`() {
        val logs = infosOf(LintingController::class.java) { lint("println(\"dato privado\");") }

        assertTrue(logs.none { "dato privado" in it }, "el log incluye el código: $logs")
    }

    private fun lint(
        code: String,
        rules: Map<String, Any> = emptyMap(),
    ) = mockMvc.post("/lint") {
        contentType = MediaType.APPLICATION_JSON
        content = json.writeValueAsString(mapOf("code" to code, "version" to "1.0", "rules" to rules))
    }
}
