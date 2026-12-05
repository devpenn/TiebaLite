package com.huanchengfly.tieba.post.initializer

import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ProtoTextRuntime
import org.junit.Assert.assertEquals
import org.junit.Test
import com.huanchengfly.tieba.post.api.models.protos.renders

class CorePlainTextRuntimeTest {
    @Test
    fun plainTextUsesHostBaseCaseWithoutRecursion() {
        ProtoTextRuntime.plainText = ::protoPlainText
        val content = listOf(PbContent(type = 0, text = "base"))
        assertEquals(1, content.renders.size)
        assertEquals("base", protoPlainText(content))
        val post = Post(
            content = content,
        )

        assertEquals("base", post.content.plainText)
    }
}
