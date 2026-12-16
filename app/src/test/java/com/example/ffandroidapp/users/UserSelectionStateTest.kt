package com.example.ffandroidapp.users

import com.example.ffandroidapp.api.UserIdentity
import org.junit.Assert.*
import org.junit.Test

class UserSelectionStateTest {
    private val first = UserIdentity("one", "同じ名前")
    private val second = UserIdentity("two", "同じ名前")

    @Test fun `selection uses id and allows switching even for equal names`() {
        val initial = UserSelectionState().withUsers(listOf(first, second))
        assertNull(initial.selected)
        assertEquals(first, initial.selecting("one").selected)
        assertEquals(second, initial.selecting("one").selecting("two").selected)
    }

    @Test fun `refresh preserves selected id only while it remains present`() {
        val selected = UserSelectionState().withUsers(listOf(first, second)).selecting("one")
        assertEquals(first, selected.withUsers(listOf(second, first)).selected)
        assertNull(selected.withUsers(listOf(second)).selected)
        assertNull(selected.withUsers(emptyList()).selected)
    }

    @Test fun `cannot select while loading or on error`() {
        val base = UserSelectionState().withUsers(listOf(first))
        assertNull(base.copy(loading = true).selecting("one").selected)
        assertNull(base.copy(error = "failed").selecting("one").selected)
        assertNull(base.selecting("missing").selected)
    }
}
