package snippetsearcher.printscript.common

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import org.slf4j.LoggerFactory

// Los INFO que deja el logger de una clase mientras corre el bloque, ya con los argumentos reemplazados
fun infosOf(
    loggerOf: Class<*>,
    block: () -> Unit,
): List<String> {
    val logger = LoggerFactory.getLogger(loggerOf) as Logger
    val appender = ListAppender<ILoggingEvent>().apply { start() }
    logger.addAppender(appender)
    try {
        block()
    } finally {
        logger.detachAppender(appender)
    }
    return appender.list.filter { it.level == Level.INFO }.map { it.formattedMessage }
}
