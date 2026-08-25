package com.budgetec.ui

import java.time.LocalDate

sealed interface Screen {
    data object Today : Screen
    data object Calendar : Screen
    data object History : Screen
    data object Budget : Screen
    data object Analytics : Screen
    data class QuickAdd(
        val bill: Int? = null,
        val custom: Boolean = false,
        val date: LocalDate? = null,
        val returnToCalendar: Boolean = false
    ) : Screen
}
