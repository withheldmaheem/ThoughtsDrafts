package com.marufallammahim.thoughtsdrafts.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FtsQuerySanitizerTest {
    @Test
    fun blankAndWhitespaceOnlyInputReturnsNull() {
        assertNull(FtsQuerySanitizer.toMatchQuery(""))
        assertNull(FtsQuerySanitizer.toMatchQuery("  \n\t  "))
    }

    @Test
    fun punctuationAndSymbolOnlyInputReturnsNull() {
        assertNull(FtsQuerySanitizer.toMatchQuery("... -- !!!"))
        assertNull(FtsQuerySanitizer.toMatchQuery("🔥💡✨"))
    }

    @Test
    fun bengaliTextIsPreservedAsUnicodeTokens() {
        assertEquals(
            "\"আমার\" AND \"বাংলা\"*",
            FtsQuerySanitizer.toMatchQuery("আমার বাংলা")
        )
    }

    @Test
    fun mixedBengaliAndLatinTermsAreCombinedWithAnd() {
        assertEquals(
            "\"বাংলা\" AND \"Compose\" AND \"notes\"*",
            FtsQuerySanitizer.toMatchQuery("বাংলা Compose notes")
        )
    }

    @Test
    fun ftsOperatorsAreQuotedAsLiteralTerms() {
        assertEquals(
            "\"alpha\" AND \"OR\" AND \"NOT\" AND \"NEAR\"*",
            FtsQuerySanitizer.toMatchQuery("alpha OR NOT NEAR")
        )
    }

    @Test
    fun quotesAndParenthesesCannotEscapeTermQuoting() {
        assertEquals(
            "\"alpha\" AND \"beta\"*",
            FtsQuerySanitizer.toMatchQuery("\"alpha\" (beta)")
        )
    }

    @Test
    fun hyphenUnderscoreAndPeriodBecomeTokenBoundaries() {
        assertEquals(
            "\"db\" AND \"sync\" AND \"handler\" AND \"kt\"*",
            FtsQuerySanitizer.toMatchQuery("db_sync-handler.kt")
        )
    }

    @Test
    fun trailingPartialTermReceivesPrefixOperator() {
        assertEquals(
            "\"project\" AND \"archi\"*",
            FtsQuerySanitizer.toMatchQuery("project archi")
        )
    }

    @Test
    fun singleTermIsQuotedAndPrefixEnabled() {
        assertEquals("\"vault\"*", FtsQuerySanitizer.toMatchQuery("vault"))
    }
}
