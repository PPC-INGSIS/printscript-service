package snippetsearcher.printscript.linting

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

// Un INFO por linteo con el resultado, como en /validate: sale dentro del pedido, así que New Relic
// lo guarda con el mismo trace id que Snippets. Nunca el código: puede ser largo y es del usuario.
private val logger = LoggerFactory.getLogger(LintingController::class.java)

@RestController
class LintingController(
    private val lintingService: LintingService,
    private val limits: Limits,
) {
    // Si falta un campo del body, Spring responde 400 antes de llegar acá
    @PostMapping("/lint", consumes = [MediaType.APPLICATION_JSON_VALUE])
    fun lint(
        @RequestBody request: LintingRequest,
    ): ResponseEntity<*> =
        limits.rejectLargeCode(request.code) ?: when (val version = resolveVersion(request.version)) {
            is VersionResolution.Unsupported -> badRequest(version.message)
            is VersionResolution.Supported ->
                when (val rules = resolveRules(request.rules, version.version, LINT_RULE_SET)) {
                    is RulesResolution.Invalid -> badRequest(rules.message, rules.rule)
                    is RulesResolution.Supported -> {
                        val response =
                            lintingService
                                .lint(request.code, version.version, rules.config)
                                .copy(ignoredRules = rules.ignoredRules)
                        logger.info("Linteo con la versión {}: {}", request.version, response.outcome())
                        ResponseEntity.ok(response)
                    }
                }
        }
}

// Con error igual cuenta las violaciones: el linteo devuelve las que encontró hasta cortarse
private fun LintingResponse.outcome() =
    if (error == null) "${violations.size} violaciones" else "${violations.size} violaciones y un error"
