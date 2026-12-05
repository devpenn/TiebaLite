package com.huanchengfly.tieba.post.api.interfaces.impls

import com.huanchengfly.tieba.post.initializer.AppScreenInfo
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.api.ClientVersion
import com.huanchengfly.tieba.post.api.ForumSortType
import com.huanchengfly.tieba.post.api.buildCommonRequest
import com.huanchengfly.tieba.post.api.buildProtobufRequestBody
import com.huanchengfly.tieba.post.api.getScreenHeight
import com.huanchengfly.tieba.post.api.getScreenWidth
import com.huanchengfly.tieba.post.api.interfaces.ForumPageApi
import com.huanchengfly.tieba.post.api.models.ForumGuideBean
import com.huanchengfly.tieba.post.api.models.ForumPageBean
import com.huanchengfly.tieba.post.api.models.SubFloorListBean
import com.huanchengfly.tieba.post.api.models.protos.GeneralTabList.GeneralTabListRequest
import com.huanchengfly.tieba.post.api.models.protos.GeneralTabList.GeneralTabListRequestData
import com.huanchengfly.tieba.post.api.models.protos.GeneralTabList.GeneralTabListResponse
import com.huanchengfly.tieba.post.api.models.protos.forumGuide.ForumGuideRequest
import com.huanchengfly.tieba.post.api.models.protos.forumGuide.ForumGuideRequestData
import com.huanchengfly.tieba.post.api.models.protos.forumGuide.ForumGuideResponse
import com.huanchengfly.tieba.post.api.models.protos.forumRecommend.ForumRecommendRequest
import com.huanchengfly.tieba.post.api.models.protos.forumRecommend.ForumRecommendRequestData
import com.huanchengfly.tieba.post.api.models.protos.forumRecommend.ForumRecommendResponse
import com.huanchengfly.tieba.post.api.models.web.ForumHome
import com.huanchengfly.tieba.post.api.retrofit.ApiResult
import com.huanchengfly.tieba.post.api.retrofit.RetrofitTiebaApi
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.Call

object MixedForumPageApiImpl : ForumPageApi {
    override fun forumPage(
        forumName: String, page: Int, sortType: ForumSortType, goodClassifyId: String?
    ): Call<ForumPageBean> =
        RetrofitTiebaApi.MINI_TIEBA_API.forumPage(forumName, page, sortType.value, goodClassifyId)


    override fun forumPageAsync(
        forumName: String,
        page: Int,
        sortType: ForumSortType,
        goodClassifyId: String?
    ): Deferred<ApiResult<ForumPageBean>> =
        RetrofitTiebaApi.MINI_TIEBA_API.forumPageAsync(
            forumName,
            page,
            sortType.value,
            goodClassifyId
        )


    override fun floor(
        threadId: String, page: Int, postId: String?, subPostId: String?
    ): Call<SubFloorListBean> =
        RetrofitTiebaApi.OFFICIAL_TIEBA_API.floor(threadId, page, postId, subPostId)


    override fun forumHomeAsync(sortType: Int, page: Int): Deferred<ApiResult<ForumHome>> {
        return RetrofitTiebaApi.WEB_TIEBA_API.getForumHomeAsync(
            sortType,
            page,
            20,
            "",
            ""
        )
    }

    override fun forumRecommendNewFlow(
        sortType: Int
    ): Flow<ForumRecommendResponse> {
        return RetrofitTiebaApi.OFFICIAL_PROTOBUF_TIEBA_API.forumRecommendFlow(
            buildProtobufRequestBody(
                ForumRecommendRequest(
                    ForumRecommendRequestData(
                        common = buildCommonRequest(),
                        like_forum = 1,
                        recommend = 1,
                        sort_type = sortType,
                        topic = 0
                    )
                )
            )
        )
    }


    override fun forumGuideNewFlow(
        sortType: Int,
    ): Flow<ForumGuideResponse> {
        return RetrofitTiebaApi.OFFICIAL_PROTOBUF_TIEBA_API.forumGuideFlow(
            buildProtobufRequestBody(
                ForumGuideRequest(
                    ForumGuideRequestData(
                        sort_type = sortType,
                        call_from = 0
                    )
                ),
                clientVersion = ClientVersion.TIEBA_V12
            ),
        )
    }

    override fun generalTabList(
        forumId: Long,
        forumName: String,
        tabId: Int,
        tabType: Int,
        tabName: String,
        isGeneralTab: Int,
        pn: Int,
        sortType: Int,
        lastThreadId: Long,
        isDefaultNavTab: Int,
    ): Flow<GeneralTabListResponse> {
        return RetrofitTiebaApi.OFFICIAL_PROTOBUF_TIEBA_POST_API.generalTabListFlow(
            buildProtobufRequestBody(
                GeneralTabListRequest(
                    GeneralTabListRequestData(
                        common = buildCommonRequest(clientVersion = ClientVersion.TIEBA_V12),
                        tab_id = tabId,
                        forum_id = forumId,
                        pn = pn,
                        rn = 30,
                        scr_w = getScreenWidth(),
                        scr_h = getScreenHeight(),
                        scr_dip = AppScreenInfo.DENSITY.toInt(),
                        last_thread_id = lastThreadId,
                        is_default_navtab = isDefaultNavTab,
                        tab_name = tabName,
                        is_general_tab = isGeneralTab,
                        sort_type = sortType,
                        tab_type = tabType,
                        ad_ext_params = "",
                        ad_bear_context = "",
                        has_ad_bear = 0,
                        ad_bear_sid = "",
                        ad_bear_sid_price = 0.0,
                        request_times = 0,
                        frs_common_info = "",
                        is_newfrs = 1,
                        is_video_doublerow = 0,
                    )
                ),
                clientVersion = ClientVersion.TIEBA_V12
            )
        )
    }

    override fun forumGuideFlow(
        sortType: Int?,
        callFrom: Int?,
        pageNo: Int,
        resNum: Int,
        topForumNum: Int?,
    ): Flow<ForumGuideBean> =
        RetrofitTiebaApi.OFFICIAL_TIEBA_API.forumGuideFlow(
            sortType,
            callFrom,
            pageNo,
            resNum,
            topForumNum
        )


    /**
     * 关注吧列表
     * @param sortType 排序方式
     * @param callFrom 1来自主页?(包含热搜数据),3 来自签到页?
     */
    override fun allForumGuideFlow(
        sortType: Int?,
        callFrom: Int?,
    ): Flow<ForumGuideBean> = flow {
        var currentPage = 1
        var hasMore = true
        var finalBean: ForumGuideBean? = null
        val allLikeForums = mutableListOf<ForumGuideBean.LikeForum>()


        while (hasMore) {
            val response = forumGuideFlow(
                sortType = sortType,
                callFrom = callFrom,
                pageNo = currentPage,
                resNum = 50,
                topForumNum = 0
            ).first()
            if (finalBean == null) {
                finalBean = response
            }
            response.likeForum.let { allLikeForums.addAll(it) }
            hasMore = response.likeForumHasMore == true
            currentPage++
        }

        finalBean?.apply {
            this.likeForum = allLikeForums
        }?.let {
            emit(it)
        }
    }.flowOn(Dispatchers.IO)
}
