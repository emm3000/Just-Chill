package com.emm.buildlogic.internal

internal class KotlinCommentFinder(private val source: String) {

    private val enclosing: ArrayDeque<Scope> = ArrayDeque(listOf(Scope.Code))
    private val standaloneLines: MutableSet<Int> = mutableSetOf()
    private val refusedLines: MutableList<Int> = mutableListOf()

    fun refusedLines(): List<Int> {
        var next: MatchResult? = enclosing.last().delimiter.find(source)
        while (next != null) {
            val resumeAt: Int = when (val scope: Scope = enclosing.last()) {
                Scope.Code -> readCode(next)
                is Scope.Text -> readText(scope, next)
            }
            next = enclosing.last().delimiter.find(source, resumeAt)
        }
        return refusedLines
    }

    private fun readCode(token: MatchResult): Int {
        val start: Int = token.range.first
        val end: Int = token.range.last + 1
        when {
            token.value == LINE_COMMENT -> return lineEnd(start).also { readLineComment(start) }
            token.value == BLOCK_OPEN -> return blockEnd(start).also { refusedLines.add(lineOf(start)) }
            token.value == BRACE_OPEN -> enclosing.addLast(Scope.Code)
            token.value == BRACE_CLOSE -> leave()
            token.value.endsWith(RAW_QUOTE) -> enclosing.addLast(Scope.RawString(templateDollars(token)))
            token.value.endsWith(QUOTE) -> enclosing.addLast(Scope.PlainString(templateDollars(token)))
        }
        return end
    }

    private fun readLineComment(start: Int) {
        val line: Int = lineOf(start)
        if (!standsAlone(start)) {
            refusedLines.add(line)
            return
        }
        standaloneLines.add(line)
        val exceedsLimit: Boolean = (line - MAX_CONSECUTIVE_LINES..line).all { it in standaloneLines }
        if (exceedsLimit) refusedLines.add(line)
    }

    private fun standsAlone(start: Int): Boolean =
        source.substring(0, start).substringAfterLast('\n').isBlank()

    private fun readText(scope: Scope.Text, token: MatchResult): Int {
        when {
            token.value.startsWith(QUOTE) -> leave()
            token.value.endsWith(BRACE_OPEN) && opensTemplate(scope, token) -> enclosing.addLast(Scope.Code)
        }
        return token.range.last + 1
    }

    private fun opensTemplate(scope: Scope.Text, token: MatchResult): Boolean =
        token.value.count { it == DOLLAR } >= scope.templateDollars

    private fun leave() {
        if (enclosing.size > 1) enclosing.removeLast()
    }

    private fun templateDollars(opening: MatchResult): Int = opening.value.count { it == DOLLAR }.coerceAtLeast(1)

    private fun lineEnd(start: Int): Int = source.indexOf('\n', start).takeIf { it >= 0 } ?: source.length

    private fun blockEnd(start: Int): Int {
        var depth: Int = 0
        val close: MatchResult? = BLOCK_DELIMITER.findAll(source, start).firstOrNull { delimiter ->
            depth += if (delimiter.value == BLOCK_OPEN) 1 else -1
            depth == 0
        }
        return close?.let { it.range.last + 1 } ?: source.length
    }

    private fun lineOf(offset: Int): Int = source.substring(0, offset).count { it == '\n' } + 1

    private sealed class Scope(val delimiter: Regex) {

        data object Code : Scope(CODE_DELIMITER)

        sealed class Text(delimiter: Regex, val templateDollars: Int) : Scope(delimiter)

        class PlainString(templateDollars: Int) : Text(PLAIN_STRING_DELIMITER, templateDollars)

        class RawString(templateDollars: Int) : Text(RAW_STRING_DELIMITER, templateDollars)
    }

    private companion object {
        const val MAX_CONSECUTIVE_LINES: Int = 3
        const val LINE_COMMENT: String = "//"
        const val BLOCK_OPEN: String = "/*"
        const val BRACE_OPEN: String = "{"
        const val BRACE_CLOSE: String = "}"
        const val QUOTE: String = "\""
        const val RAW_QUOTE: String = "\"\"\""
        const val DOLLAR: Char = '$'

        const val CHAR_LITERAL: String = """'(?:\\u[0-9a-fA-F]{4}|\\.|[^'\\\n])'"""
        const val BACKTICK_IDENTIFIER: String = """`[^`\n]*`"""

        val CODE_DELIMITER: Regex =
            Regex("""//|/\*|[{}]|\$*"(?:"")?|$CHAR_LITERAL|$BACKTICK_IDENTIFIER""")
        val PLAIN_STRING_DELIMITER: Regex = Regex("""\\.|"|\$+\{""")
        val RAW_STRING_DELIMITER: Regex = Regex(""""{3,}|\$+\{""")
        val BLOCK_DELIMITER: Regex = Regex("""/\*|\*/""")
    }
}
