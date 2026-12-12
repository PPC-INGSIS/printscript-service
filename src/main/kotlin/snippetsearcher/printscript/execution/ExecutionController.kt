package snippetsearcher.printscript.execution

import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import snippetsearcher.printscript.common.Limits
import snippetsearcher.printscript.common.VersionResolution
import snippetsearcher.printscript.common.badRequest
import snippetsearcher.printscript.common.resolveVersion

// Un INFO por ejecución con el resultado, como en /validate: sale dentro del pedido, así que New Relic
// lo guarda con el mismo trace id que Snippets. Nunca el código ni lo impreso: son del usuario.
private val logger = LoggerFactory.getLogger(ExecutionController::class.java)

@RestController
class ExecutionController(
    private val executionService: ExecutionService,
    private val limits: Limits,
) {
    // Si falta un campo del body, Spring responde 400 antes de llegar acá
    @PostMapping("/execute", consumes = [MediaType.APPLICATION_JSON_VALUE])
    fun execute(
        @RequestBody request: ExecutionRequest,
    ): ResponseEntity<*> =
        limits.rejectLargeCode(request.code) ?: when (val resolution = resolveVersion(request.version)) {
            is VersionResolution.Unsupported -> badRequest(resolution.message)
            is VersionResolution.Supported -> {
                val response = executionService.execute(request.code, resolution.version, request.inputs)
                logger.info(
                    "Ejecución con la versión {}: {} salidas, {}",
                    request.version,
                    response.outputs.size,
                    if (response.error == null) "terminó" else "cortó con un error",
                )
                ResponseEntity.ok(response)
            }
        }
}
