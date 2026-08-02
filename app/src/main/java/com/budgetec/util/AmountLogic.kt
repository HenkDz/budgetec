package com.budgetec.util

object AmountLogic {
    /** purchase = bill - change */
    fun purchaseFromBill(bill: Int, change: Int): Int = bill - change

    /** Change must be >= 0 and strictly less than the bill (a 0-DZD purchase is invalid). */
    fun isValidChange(bill: Int, change: Int): Boolean = change >= 0 && change < bill

    /** Append a digit to the keypad string; caps at 6 digits (999,999 DZD). */
    fun appendDigit(current: String, digit: Char): String {
        if (current == "0") return digit.toString()
        val next = current + digit
        return if (next.length > 6) current else next
    }

    /** Append "00" for the double-zero key. */
    fun appendZeroes(current: String): String {
        if (current == "0") return "0"
        val next = current + "00"
        return if (next.length > 6) current else next
    }

    fun backspace(current: String): String =
        if (current.length <= 1) "0" else current.dropLast(1)

    fun parseAmount(current: String): Int = current.toIntOrNull() ?: 0

    /** Show the month-rollover dialog when the current month has no budget but a previous one exists. */
    fun shouldPrompt(currentBudget: Int?, previousBudget: Int?): Boolean =
        currentBudget == null && previousBudget != null
}
