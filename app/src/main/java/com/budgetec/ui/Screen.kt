package com.budgetec.ui

sealed interface Screen {
    data object Today : Screen
    data object Calendar : Screen
    data object History : Screen
    data object Budget : Screen
    data class QuickAdd(val bill: Int? = null, val custom: Boolean = false) : Screen
}
