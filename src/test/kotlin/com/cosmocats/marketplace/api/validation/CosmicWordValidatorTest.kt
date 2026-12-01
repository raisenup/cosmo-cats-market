package com.cosmocats.marketplace.api.validation

import jakarta.validation.ConstraintValidatorContext
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock

class CosmicWordValidatorTest {
    private val validator = CosmicWordValidator()
    private val context = mock(ConstraintValidatorContext::class.java)

    @Test
    fun `isValid returns true when value contains a cosmic word`() {
        assertTrue(validator.isValid("Anti-gravity star yarn", context))
    }

    @Test
    fun `isValid matches cosmic words case-insensitively`() {
        assertTrue(validator.isValid("NEBULA treats", context))
    }

    @Test
    fun `isValid returns false when value contains no cosmic word`() {
        assertFalse(validator.isValid("Ordinary cat collar", context))
    }

    @Test
    fun `isValid returns false for null value`() {
        assertFalse(validator.isValid(null, context))
    }

    @Test
    fun `isValid returns false for blank value`() {
        assertFalse(validator.isValid("   ", context))
    }
}
