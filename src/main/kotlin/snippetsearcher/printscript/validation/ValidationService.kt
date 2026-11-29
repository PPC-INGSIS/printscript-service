package snippetsearcher.printscript.validation

import org.printscript.common.Version
import org.printscript.lexer.source.StreamSourceReader
import org.printscript.runner.ValidateRunner
import org.springframework.stereotype.Service
import snippetsearcher.printscript.common.SourceError
import snippetsearcher.printscript.common.handlingDeepNesting
import snippetsearcher.printscript.common.toSourceError
import java.io.ByteArrayInputStream
import java.io.InputStream

@Service
class ValidationService {
    /**
     * Los errores del código en esa versión. Lista vacía = es válido.
     *
     * **Si falla en una versión vieja y es válido en una más nueva, lo dice.** El error que da la
     * librería es el de sintaxis: en 1.0, `const` es un identificador más, y el parser se queja de lo
     * que viene después sin mencionar la versión. Quien eligió 1.0 y escribió un `if` no tiene cómo
     * darse cuenta. Por eso se valida de nuevo con las versiones más nuevas y, si alguna lo acepta, se
     * agrega un error sin posición que lo explica. Los errores originales quedan: su línea y su columna
     * siguen sirviendo.
     *
     * No sabe **qué** cambió entre versiones, solo que con una más nueva anda: una versión nueva no
     * obliga a tocar esto.
     *
     * El código se lee a memoria porque se valida más de una vez. Su tamaño ya está acotado: el
     * `LimitedInputStream` del controller corta la lectura si se pasa del máximo.
     */
    fun validate(
        version: Version,
        source: InputStream,
    ): List<SourceError> {
        val code = source.readBytes()
        val errors = validate(version, code)
        // Solo cuando hay errores en una versión que no es la última: un código válido no paga nada de más
        if (errors.isEmpty()) return errors

        val newer = Version.entries.drop(version.ordinal + 1).firstOrNull { validate(it, code).isEmpty() }
        return if (newer == null) errors else errors + versionHint(version, newer)
    }

    // ValidateRunner abre la fuente una sola vez, así que alcanza con un stream nuevo por validación
    private fun validate(
        version: Version,
        code: ByteArray,
    ): List<SourceError> =
        handlingDeepNesting({ listOf(it) }) {
            ValidateRunner(version)
                .validate { StreamSourceReader.of(ByteArrayInputStream(code)) }
                .map { it.toSourceError() }
        }

    // Sin posición: no es un error de una línea, es del snippet entero
    private fun versionHint(
        version: Version,
        newer: Version,
    ) = SourceError(
        "Este código no es válido en PrintScript ${version.id}, pero sí en ${newer.id}: usa algo que la " +
            "${version.id} no tiene. Elegí la versión ${newer.id}.",
        line = null,
        column = null,
    )
}
