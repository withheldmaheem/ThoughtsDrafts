package com.marufallammahim.thoughtsdrafts.data

/**
 * Converts untrusted user text into a safe Room FTS4 MATCH expression.
 *
 * Punctuation, symbols and whitespace are token boundaries. Each token is quoted so
 * FTS operators (for example OR, NOT and NEAR) are treated as ordinary search terms.
 * The final token is a prefix term to support incremental typing.
 *
 * A null result means the input contains no searchable tokens; callers must return
 * an empty result without issuing an FTS MATCH query.
 */
object FtsQuerySanitizer {
    private val separators = Regex("[\\p{P}\\p{S}\\s]+")

    fun toMatchQuery(input: String): String? {
        val tokens = input
            .trim()
            .split(separators)
            .asSequence()
            .filter(String::isNotEmpty)
            .toList()

        if (tokens.isEmpty()) return null

        val completeTerms = tokens.dropLast(1).map { token -> "\"$token\"" }
        val finalPrefix = "\"${tokens.last()}\"*"
        return (completeTerms + finalPrefix).joinToString(" AND ")
    }
}
