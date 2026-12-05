package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaLocalException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AccountIdentityMergeTest {
    @Test
    fun fetchedIdentityIsFilledFromLoginIdentity() {
        val base = Account(
            id = 7,
            uid = "123",
            name = "alice",
            tbs = "tbs",
            portrait = "portrait",
            nameShow = "Alice",
        )
        val fetched = Account(
            uid = "123",
            name = "",
            tbs = "",
            portrait = "",
        )

        val merged = fetched.withIdentityFrom(base).requireLoginIdentity(requireTbs = true)

        assertEquals(7, merged.id)
        assertEquals("123", merged.uid)
        assertEquals("alice", merged.name)
        assertEquals("tbs", merged.tbs)
        assertEquals("portrait", merged.portrait)
        assertEquals("Alice", merged.nameShow)
    }

    @Test
    fun emptyShellIdentityThrowsInsteadOfSaving() {
        val shell = Account(uid = "0", name = "", tbs = "")

        assertThrows(TiebaLocalException::class.java) {
            shell.requireLoginIdentity(requireTbs = true)
        }
    }
}
