package com.huanchengfly.tieba.post.api.interfaces

import com.huanchengfly.tieba.post.api.ForumSortType
import com.huanchengfly.tieba.post.api.models.ForumGuideBean
import com.huanchengfly.tieba.post.api.models.ForumPageBean
import com.huanchengfly.tieba.post.api.models.SubFloorListBean
import com.huanchengfly.tieba.post.api.models.protos.GeneralTabList.GeneralTabListResponse
import com.huanchengfly.tieba.post.api.models.protos.forumGuide.ForumGuideResponse
import com.huanchengfly.tieba.post.api.models.protos.forumRecommend.ForumRecommendResponse
import com.huanchengfly.tieba.post.api.models.web.ForumHome
import com.huanchengfly.tieba.post.api.retrofit.ApiResult
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow
import retrofit2.Call

interface ForumPageApi {
    /**
     * 吧页面
     *
     * @param forumName 吧名
     * @param page 分页页码（从 1 开始）
     * @param sortType 排序类型 [com.huanchengfly.tieba.api.ForumSortType]
     * @param goodClassifyId 精品贴分类 ID
     */
    fun forumPage(
        forumName: String,
        page: Int = 1,
        sortType: ForumSortType = ForumSortType.REPLY_TIME,
        goodClassifyId: String? = null
    ): Call<ForumPageBean>


    /**
     * 吧页面（异步）
     *
     * @param forumName 吧名
     * @param page 分页页码（从 1 开始）
     * @param sortType 排序类型 [com.huanchengfly.tieba.api.ForumSortType]
     * @param goodClassifyId 精品贴分类 ID
     */
    fun forumPageAsync(
        forumName: String,
        page: Int = 1,
        sortType: ForumSortType = ForumSortType.REPLY_TIME,
        goodClassifyId: String? = null
    ): Deferred<ApiResult<ForumPageBean>>


    /**
     * 楼中楼页面
     *
     * @param threadId 贴 ID
     * @param page 分页页码
     * @param postId 回复 ID
     * @param subPostId 楼中楼回复 ID
     */
    fun floor(
        threadId: String,
        page: Int = 1,
        postId: String?,
        subPostId: String?
    ): Call<SubFloorListBean>


    /**
     * 获取首页关注吧列表（网页版接口）
     *
     * @param sortType 排序方式（0 = 等级排序，1 = 关注顺序）
     * @param page 分页页码（从 0 开始）
     */
    fun forumHomeAsync(
        sortType: Int,
        page: Int = 0
    ): Deferred<ApiResult<ForumHome>>


    /**
     * 关注吧列表
     *
     * **需登录**
     *
     * **返回列表限制200个吧**
     *
     * @param sortType 排序（0=更新排序 1=等级排序）
     */
    fun forumRecommendNewFlow(
        sortType: Int = 1
    ): Flow<ForumRecommendResponse>


    /**
     * 关注吧列表_V12版本
     *
     * **需登录**
     *
     * **返回列表限制200个吧**
     *
     * @param sortType 排序（0=更新排序 1=等级排序）
     */
    fun forumGuideNewFlow(
        sortType: Int = 2
    ): Flow<ForumGuideResponse>


    /**
     * 吧页面 - 通用标签列表
     */
    fun generalTabList(
        forumId: Long,
        forumName: String,
        tabId: Int,
        tabType: Int,
        tabName: String,
        isGeneralTab: Int,
        pn: Int = 1,
        sortType: Int = -1,
        lastThreadId: Long = 0,
        isDefaultNavTab: Int = 0,
    ): Flow<GeneralTabListResponse>


    /**
     * 关注吧列表(分页)
     * @param sortType 排序方式
     * @param callFrom 1来自主页?(包含热搜数据),3 来自签到页?
     * @param pageNo 页码
     * @param resNum 单页数量
     * @param topForumNum 置顶吧数量
     */
    fun forumGuideFlow(
        sortType: Int? = 3,
        callFrom: Int? = 3,
        pageNo: Int,
        resNum: Int,
        topForumNum: Int? = 0,
    ): Flow<ForumGuideBean>


    /**
     * 关注吧列表
     * @param sortType 排序方式
     * @param callFrom 1来自主页?(包含热搜数据),3 来自签到页?
     */
    fun allForumGuideFlow(
        sortType: Int? = 3,
        callFrom: Int? = 3,
    ): Flow<ForumGuideBean>
}
