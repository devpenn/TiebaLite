package com.huanchengfly.tieba.post.api

import com.google.gson.Gson
import com.huanchengfly.tieba.post.api.models.SearchThreadBean
import com.huanchengfly.tieba.post.api.models.protos.Error
import com.huanchengfly.tieba.post.api.models.protos.Page
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponse
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponseData
import com.huanchengfly.tieba.post.api.models.web.HotTopicBean
import com.huanchengfly.tieba.post.api.retrofit.ApiResult
import com.huanchengfly.tieba.post.api.retrofit.getData
import com.huanchengfly.tieba.post.api.retrofit.fetchIfSuccess
import com.huanchengfly.tieba.post.api.retrofit.isSuccessful
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.EMPTY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiModelMappingTest {
    private val productionJson = Json {
        isLenient = true
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun `pb page response keeps error and nested page data through wire round trip`() {
        val fixture = PbPageResponse(
            error = Error(
                error_code = 0,
                error_msg = "success",
                user_msg = "",
            ),
            data_ = PbPageResponseData(
                forum = SimpleForum(
                    id = 4L,
                    name = "fixture-forum",
                    avatar = "fixture-avatar",
                    memberNum = 12,
                    postNum = 34,
                ),
                page = Page(
                    page_size = 30,
                    offset = 30,
                    current_page = 2,
                    total_count = 72,
                    total_page = 3,
                    has_more = 1,
                    has_prev = 1,
                    cur_good_id = 0,
                    req_num = 30,
                    pnum = 2,
                    tnum = 3,
                    total_num = 72,
                    lz_total_floor = 120,
                    new_total_page = 3,
                ),
            ),
        )

        val bytes = PbPageResponse.ADAPTER.encode(fixture)
        val decoded = PbPageResponse.ADAPTER.decode(bytes)

        assertTrue(bytes.size > 0)
        assertEquals(fixture, decoded)
        val error = requireNotNull(decoded.error)
        val data = requireNotNull(decoded.data_)
        val forum = requireNotNull(data.forum)
        val page = requireNotNull(data.page)

        assertEquals(0, error.error_code)
        assertEquals("success", error.error_msg)
        assertEquals(4L, forum.id)
        assertEquals("fixture-forum", forum.name)
        assertEquals("fixture-avatar", forum.avatar)
        assertEquals(12, forum.memberNum)
        assertEquals(34, forum.postNum)
        assertEquals(30, page.page_size)
        assertEquals(2, page.current_page)
        assertEquals(72, page.total_count)
        assertEquals(3, page.total_page)
        assertEquals(1, page.has_more)
        assertEquals(1, page.has_prev)
        assertEquals(120, page.lz_total_floor)

        val empty = PbPageResponse.ADAPTER.decode(EMPTY)
        assertNull(empty.error)
        assertNull(empty.data_)
    }

    @Test
    fun `retrofit json search thread keeps required fields defaults and nullable semantics`() {
        val fixture = """
            {
              "no": 0,
              "error": "success",
              "unknown": "ignored",
              "data": {
                "has_more": 1,
                "current_page": 2,
                "post_list": [
                  {
                    "tid": "101",
                    "pid": "202",
                    "title": "fixture-title",
                    "content": "fixture-content",
                    "time": "2026-12-05 12:00",
                    "modified_time": 1765003200,
                    "post_num": "9",
                    "like_num": "8",
                    "share_num": "7",
                    "forum_id": "303",
                    "forum_name": "fixture-forum",
                    "type": 1,
                    "user": {
                      "user_name": null,
                      "show_nickname": "fixture-nickname",
                      "portrait": "fixture-portrait"
                    },
                    "forum_info": {
                      "forum_name": "fixture-forum",
                      "avatar": "fixture-avatar"
                    }
                  }
                ]
              }
            }
        """.trimIndent()

        val decoded = productionJson.decodeFromString(SearchThreadBean.serializer(), fixture)
        val thread = decoded.data.postList.single()

        assertEquals(0, decoded.errorCode)
        assertEquals("success", decoded.errorMsg)
        assertEquals(1, decoded.data.hasMore)
        assertEquals(2, decoded.data.currentPage)
        assertEquals("101", thread.tid)
        assertEquals("202", thread.pid)
        assertEquals("0", thread.cid)
        assertEquals("fixture-title", thread.title)
        assertEquals("fixture-content", thread.content)
        assertEquals(1765003200L, thread.modifiedTime)
        assertEquals("9", thread.postNum)
        assertEquals("8", thread.likeNum)
        assertEquals("7", thread.shareNum)
        assertEquals("303", thread.forumId)
        assertEquals("fixture-forum", thread.forumName)
        assertEquals(1, thread.type)
        assertNull(thread.user.userName)
        assertEquals("fixture-nickname", thread.user.showNickname)
        assertEquals("0", thread.user.userId)
        assertEquals("fixture-portrait", thread.user.portrait)
        assertEquals("fixture-forum", thread.forumInfo.forumName)
        assertEquals("fixture-avatar", thread.forumInfo.avatar)
        assertTrue(thread.media.isEmpty())
        assertNull(thread.mainPost)
        assertNull(thread.postInfo)
    }

    @Test
    fun `web hot topic keeps wrapped status and nested topic fields`() {
        val fixture = """
            {
              "no": 7,
              "error": "web-failure",
              "data": {
                "pmy_topic_ext": "fixture-ext",
                "yuren_rand": 3,
                "topic_info": {
                  "ret": [
                    {
                      "create_time": "2026-12-05",
                      "discuss_num": "21",
                      "hot_value": "88",
                      "topic_id": "fixture-topic",
                      "topic_name": "fixture-topic-name",
                      "topic_desc": "fixture-desc",
                      "tids": "401,402",
                      "real_discuss_num": "18",
                      "extra": {
                        "head_pic": "fixture-head",
                        "share_title": "fixture-share-title",
                        "share_pic": "fixture-share-pic",
                        "topic_tid": "402"
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val decoded = Gson().fromJson(fixture, HotTopicBean::class.java)
        val topic = decoded.data.topicInfo.ret.single()

        assertEquals(7, decoded.errorCode)
        assertEquals("web-failure", decoded.errorMsg)
        assertEquals("fixture-ext", decoded.data.pmyTopicExt)
        assertEquals(3, decoded.data.yurenRand)
        assertEquals("2026-12-05", topic.field("createTime"))
        assertEquals("21", topic.field("discussNum"))
        assertEquals("88", topic.field("hotValue"))
        assertEquals("fixture-topic", topic.field("topicId"))
        assertEquals("fixture-topic-name", topic.field("topicName"))
        assertEquals("fixture-desc", topic.field("topicDesc"))
        assertEquals("401,402", topic.field("tids"))
        assertEquals("18", topic.field("realDiscussNum"))
        val extra = topic.field("extra") as HotTopicBean.TopicInfoRetExtraBean
        assertEquals("fixture-head", extra.field("headPic"))
        assertEquals("fixture-share-title", extra.field("shareTitle"))
        assertEquals("fixture-share-pic", extra.field("sharePic"))
        assertEquals("402", extra.field("topicTid"))

        val empty = Gson().fromJson("{}", HotTopicBean::class.java)
        assertEquals(0, empty.errorCode)
        assertNull(empty.errorMsg)
        assertNull(empty.data)
    }

    @Test
    fun `api result success carries payload without changing it`() = runTest {
        val payload = "fixture-payload"
        val result = ApiResult.Success(payload).fetchIfSuccess<String, String> { payload }

        assertTrue(result.isSuccessful)
        val success = result as ApiResult.Success<String>
        assertSame(payload, success.data)
    }

    @Test
    fun `api result failure maps transform exception without swallowing it`() = runTest {
        val error = IllegalStateException("fixture-transform-error")
        val result = ApiResult.Success("fixture").fetchIfSuccess<String, String> { throw error }

        assertFalse(result.isSuccessful)
        val failure = result as ApiResult.Failure<String>
        assertSame(error, failure.error)
    }

    @Test
    fun `api result failure keeps original error and skips transform`() = runTest {
        val error = IllegalStateException("fixture-request-error")
        val result = ApiResult.Failure<String>(error)
            .fetchIfSuccess<String, String> { throw AssertionError("transform must not run") }

        assertFalse(result.isSuccessful)
        assertSame(error, (result as ApiResult.Failure<String>).error)
    }

    @Test
    fun `api result deferred getter unwraps success and rethrows original failure`() = runTest {
        val payload = "fixture-deferred-payload"
        val error = IllegalStateException("fixture-deferred-error")

        assertSame(
            payload,
            CompletableDeferred(ApiResult.Success(payload)).getData(),
        )

        val thrown = runCatching {
            CompletableDeferred(ApiResult.Failure<String>(error)).getData()
        }.exceptionOrNull()

        assertSame(error, thrown)
    }

    private fun Any.field(name: String): Any? {
        return javaClass.getDeclaredField(name).apply { isAccessible = true }.get(this)
    }
}
