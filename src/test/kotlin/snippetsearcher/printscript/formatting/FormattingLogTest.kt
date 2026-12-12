package snippetsearcher.printscript.formatting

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
 * Cada formateo deja un INFO con la versión y el resultado, y nunca el código.
 *
 * Mismas anotaciones que FormattingControllerTest: Spring reusa ese contexto en vez de levantar otro.
 */
@WebMvcTest(FormattingController::class)
@AutoConfigureMockMvc(addFilters = false)
@EnableConfigurationProperties(Limits::class)
@Import(FormattingService::class)
class FormattingLogTest(
    @Autowired private val mockMvc: MockMvc,
) {
    private val json = JsonMapper()

    @Test
    fun `un formateo deja un INFO con la version y el resultado`() {
        val logs = infosOf(FormattingController::class.java) { format("println(1);") }

        assertEquals(listOf("Formateo con la versión 1.0: formateado"), logs)
    }

    @Test
    fun `un codigo con un error lo dice en el INFO`() {
        val logs = infosOf(FormattingController::class.java) { format("let y: number = 1 # 2;") }

        assertEquals(listOf("Formateo con la versión 1.0: con un error en el código"), logs)
    }

    // El código es del usuario y puede ser largo: no va al log
    @Test
    fun `el log no incluye el codigo del snippet`() {
        val logs = infosOf(FormattingController::class.java) { format("println(\"dato privado\");") }

        assertTrue(logs.none { "dato privado" in it }, "el log incluye el código: $logs")
    }

    // Un pedido rechazado no se formateó: no hay resultado que contar
    @Test
    fun `una version que no existe no deja el INFO de formateo`() {
        val logs = infosOf(FormattingController::class.java) { format("println(1);", version = "2.0") }

        assertTrue(logs.isEmpty())
    }

    private fun format(
        code: String,
        version: String = "1.0",
    ) = mockMvc.post("/format") {
        contentType = MediaType.APPLICATION_JSON
        content = json.writeValueAsString(mapOf("code" to code, "version" to version, "rules" to mapOf<String, Any>()))
    }
}
