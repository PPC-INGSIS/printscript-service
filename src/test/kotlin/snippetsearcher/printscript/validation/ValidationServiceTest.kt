package snippetsearcher.printscript.validation

import org.junit.jupiter.api.Test
import org.printscript.common.Version
import snippetsearcher.printscript.common.SourceError
import java.io.InputStream
import kotlin.test.assertEquals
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

    /*
     * Si el código vale entero en la 1.1, todos los errores de la 1.0 son por la versión: queda uno solo,
     * en el lugar del primero, que es donde está lo que la 1.0 no entiende. El de sintaxis despistaría
     */
    @Test
    fun `un código que solo vale en una versión más nueva queda en un solo error que lo dice`() {
        val errors = service.validate(Version.V10, snippet("11-const-y-boolean.ps"))

        // const nombre: string  →  donde la 1.0 deja de entender, línea 1, columna 7
        assertEquals(
            listOf(SourceError("Esto no existe en PrintScript 1.0. El código es válido en la 1.1.", 1, 7)),
            errors,
        )
    }

    // Un error que tampoco vale en la última no es de versión: agregar el aviso confundiría
    @Test
    fun `un error que tampoco es válido en la última versión no agrega el aviso`() {
        val errors = service.validate(Version.V10, snippet("con-error-de-sintaxis.ps"))

        assertTrue(errors.none { it.message.contains("Esto no existe en PrintScript") })
    }

    @Test
    fun `en la última versión no hay a cuál sugerir`() {
        val errors = service.validate(Version.V11, snippet("con-error-de-sintaxis.ps"))

        assertTrue(errors.none { it.message.contains("Esto no existe en PrintScript") })
    }

    @Test
    fun `const es válido en la 1_1`() {
        val errors = service.validate(Version.V11, snippet("11-const-y-boolean.ps"))

        assertTrue(errors.isEmpty())
    }

    private fun snippet(name: String): InputStream = javaClass.getResourceAsStream("/snippets/$name")!!
}
