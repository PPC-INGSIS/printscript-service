package snippetsearcher.printscript.execution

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
import snippetsearcher.printscript.common.infosOf
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Cada ejecución deja un INFO con la versión, cuántas salidas hubo y cómo terminó. Nunca el código
 * ni lo impreso: los dos son del usuario.
 *
 * Mismas anotaciones que ExecutionControllerTest: Spring reusa ese contexto en vez de levantar otro.
 */
@WebMvcTest(ExecutionController::class)
@AutoConfigureMockMvc(addFilters = false)
@EnableConfigurationProperties(Limits::class)
@Import(ExecutionService::class)
class ExecutionLogTest(
    @Autowired private val mockMvc: MockMvc,
) {
    private val json = JsonMapper()

    @Test
    fun `una ejecucion que termina deja un INFO con cuantas salidas hubo`() {
        val logs = infosOf(ExecutionController::class.java) { execute("println(1);\nprintln(2);") }

        assertEquals(listOf("Ejecución con la versión 1.0: 2 salidas, terminó"), logs)
    }

    @Test
    fun `una ejecucion que corta con un error lo dice en el INFO`() {
        val logs = infosOf(ExecutionController::class.java) { execute("println(\"antes\");\nprintln(noDeclarada);") }

        assertEquals(listOf("Ejecución con la versión 1.0: 1 salidas, cortó con un error"), logs)
    }

    // Lo impreso es del usuario: no va al log, igual que el código
    @Test
    fun `el log no incluye lo impreso`() {
        val logs = infosOf(ExecutionController::class.java) { execute("println(\"dato privado\");") }

        assertTrue(logs.none { "dato privado" in it }, "el log incluye lo impreso: $logs")
    }

    private fun execute(code: String) =
        mockMvc.post("/execute") {
            contentType = MediaType.APPLICATION_JSON
            content = json.writeValueAsString(mapOf("code" to code, "version" to "1.0", "inputs" to emptyList<Any>()))
        }
}
