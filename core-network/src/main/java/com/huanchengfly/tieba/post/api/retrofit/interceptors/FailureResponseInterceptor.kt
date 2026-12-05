package com.huanchengfly.tieba.post.api.retrofit.interceptors

import android.util.Log

import com.google.gson.Gson
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaApiException
import okhttp3.Interceptor
import okhttp3.Response

object FailureResponseInterceptor : Interceptor {
    private const val TAG = "FailureResponseInterceptor"
    private val gson = Gson()

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val body = response.body
        if (!response.isSuccessful || body == null || body.contentLength() == 0L) return response

        //获取字符集
        val contentType = body.contentType()
        val charset = if (contentType == null) {
            Charsets.UTF_8
        } else {
            contentType.charset(Charsets.UTF_8)!!
        }

        val bodyText = body.source().also {
            it.request(Long.MAX_VALUE)
        }.buffer.clone().readString(charset)

        val commonResponse = runCatching {
            gson.fromJson<CommonResponse>(
                gson.newJsonReader(bodyText.reader()),
                CommonResponse::class.java
            )
        }.onFailure { exception ->
            Log.w(TAG, "failed to parse API error body", exception)
        }.getOrNull() ?: return response

        if (commonResponse.errorCode != null && commonResponse.errorCode != 0) {
            Log.w(
                TAG,
                "api error url=${response.request.url} code=${commonResponse.errorCode} body=${bodyText.take(1024)}"
            )
            throw TiebaApiException(commonResponse)
        }
        return response
    }
}
