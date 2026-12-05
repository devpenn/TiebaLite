package com.huanchengfly.tieba.post.api.models.protos

object ProtoTextRuntime {
    var registerEmoticon: (String, String) -> Unit = { _, _ -> }
    var plainText: (List<PbContent>) -> String = { "" }
}
