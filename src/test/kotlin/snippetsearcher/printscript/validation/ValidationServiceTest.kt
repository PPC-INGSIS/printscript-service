package snippetsearcher.printscript.validation

import org.junit.jupiter.api.Test
import org.printscript.common.Version
import java.io.InputStream
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidationServiceTest {
    private val service = ValidationService()

    @Test
    fun `un snippet válido no tiene errores`() {
        val errors = service.validate(Version.V10, snippet("10-hola-mundo.ps"))

        assertTrue(errors.isEmpty())
    }

    @Test
    fun `un error de sintaxis trae su mensaje, línea y columna en base 1`() {
        val errors = service.validate(Version.V10, snippet("con-error-de-sintaxis.ps"))

        // let x: number = ;  →  el ; está en la línea 1, columna 17
        val error = errors.single()
        assertTrue(error.message.isNotBlank())
        assertEquals(1, error.line)
        assertEquals(17, error.column)
    }

    @Test
    fun `const no existe en la 1_0`() {
        val errors = service.validate(Version.V10, snippet("11-const-y-boolean.ps"))

        // const nombre: string  →  sin la palabra const, nombre queda en la línea 1, columna 7
        val first = errors.first()
        assertEquals(1, first.line)
        assertEquals(7, first.column)
    }

    // El error de sintaxis solo no dice nada de versiones: el aviso es lo que le explica qué pasó
    @Test
    fun `un código que solo vale en una versión más nueva lo dice, sin perder sus errores`() {
        val errors = service.validate(Version.V10, snippet("11-const-y-boolean.ps"))

        val hint = errors.last()
        assertEquals(
            "Este código no es válido en PrintScript 1.0, pero sí en 1.1: usa algo que la 1.0 no tiene. " +
                "Elegí la versión 1.1.",
            hint.message,
        )
        assertNull(hint.line)
        assertNull(hint.column)
        // Los errores de sintaxis siguen: con su línea y su columna se ve dónde está
        assertTrue(errors.size > 1)
    }

    // Un error que tampoco vale en la última no es de versión: agregar el aviso confundiría
    @Test
    fun `un error que tampoco es válido en la última versión no agrega el aviso`() {
        val errors = service.validate(Version.V10, snippet("con-error-de-sintaxis.ps"))

        assertTrue(errors.none { it.message.contains("Elegí la versión") })
    }

    @Test
    fun `en la última versión no hay a cuál sugerir`() {
        val errors = service.validate(Version.V11, snippet("con-error-de-sintaxis.ps"))

        assertTrue(errors.none { it.message.contains("Elegí la versión") })
    }

    @Test
    fun `const es válido en la 1_1`() {
        val errors = service.validate(Version.V11, snippet("11-const-y-boolean.ps"))

        assertTrue(errors.isEmpty())
    }

    private fun snippet(name: String): InputStream = javaClass.getResourceAsStream("/snippets/$name")!!
}
