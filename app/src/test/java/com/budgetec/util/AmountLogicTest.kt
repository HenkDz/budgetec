package com.budgetec.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountLogicTest {

    @Test
    fun `bill minus change computes purchase`() {
        assertEquals(1750, AmountLogic.purchaseFromBill(2000, 250))
        assertEquals(2000, AmountLogic.purchaseFromBill(2000, 0))
        assertEquals(500, AmountLogic.purchaseFromBill(1000, 500))
    }

    @Test
    fun `change strictly less than bill is valid`() {
        assertTrue(AmountLogic.isValidChange(2000, 0))
        assertTrue(AmountLogic.isValidChange(2000, 1999))
    }

    @Test
    fun `change equal to bill is invalid`() {
        assertFalse(AmountLogic.isValidChange(2000, 2000))
    }

    @Test
    fun `change greater than bill is invalid`() {
        assertFalse(AmountLogic.isValidChange(2000, 2500))
    }

    @Test
    fun `negative change is invalid`() {
        assertFalse(AmountLogic.isValidChange(2000, -1))
    }

    @Test
    fun `keypad appends digits`() {
        assertEquals("2", AmountLogic.appendDigit("0", '2'))
        assertEquals("25", AmountLogic.appendDigit("2", '5'))
    }

    @Test
    fun `keypad caps at 6 digits`() {
        val six = "123456"
        assertEquals(six, AmountLogic.appendDigit(six, '7'))
    }

    @Test
    fun `keypad double zero`() {
        assertEquals("200", AmountLogic.appendZeroes("2"))
        assertEquals("0", AmountLogic.appendZeroes("0"))
    }

    @Test
    fun `backspace`() {
        assertEquals("25", AmountLogic.backspace("250"))
        assertEquals("0", AmountLogic.backspace("2"))
        assertEquals("0", AmountLogic.backspace("0"))
    }

    @Test
    fun `parse amount`() {
        assertEquals(250, AmountLogic.parseAmount("250"))
        assertEquals(0, AmountLogic.parseAmount("0"))
    }

    @Test
    fun `prompt when current month has no budget but previous month does`() {
        assertTrue(AmountLogic.shouldPrompt(currentBudget = null, previousBudget = 50000))
        assertFalse(AmountLogic.shouldPrompt(currentBudget = 60000, previousBudget = 50000))
        assertFalse(AmountLogic.shouldPrompt(currentBudget = null, previousBudget = null))
    }
}
