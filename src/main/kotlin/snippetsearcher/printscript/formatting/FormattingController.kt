package snippetsearcher.printscript.formatting

import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import snippetsearcher.printscript.common.Limits
import snippetsearcher.printscript.common.RulesResolution
import snippetsearcher.printscript.common.VersionResolution
import snippetsearcher.printscript.common.badRequest
import snippetsearcher.printscript.common.resolveRules
import snippetsearcher.printscript.common.resolveVersion

// Un INFO por formateo con el resultado, como en /validate: sale dentro del pedido, así que New Relic
// lo guarda con el mismo trace id que Snippets. Nunca el código: puede ser largo y es del usuario.
private val logger = LoggerFactory.getLogger(FormattingController::class.java)

@RestController
class FormattingController(
    private val formattingService: FormattingService,
    private val limits: Limits,
) {
    // Si falta un campo del body, Spring responde 400 antes de llegar acá
    @PostMapping("/format", consumes = [MediaType.APPLICATION_JSON_VALUE])
    fun format(
        @RequestBody request: FormattingRequest,
    ): ResponseEntity<*> =
        limits.rejectLargeCode(request.code) ?: when (val version = resolveVersion(request.version)) {
            is VersionResolution.Unsupported -> badRequest(version.message)
            is VersionResolution.Supported ->
                when (val rules = resolveRules(request.rules, version.version, FORMAT_RULE_SET)) {
                    is RulesResolution.Invalid -> badRequest(rules.message, rules.rule)
                    is RulesResolution.Supported -> {
                        val response =
                            formattingService
                                .format(request.code, version.version, rules.config)
                                .copy(ignoredRules = rules.ignoredRules)
                        logger.info("Formateo con la versión {}: {}", request.version, response.outcome())
                        ResponseEntity.ok(response)
                    }
                }
        }
}

private fun FormattingResponse.outcome() = if (error == null) "formateado" else "con un error en el código"
