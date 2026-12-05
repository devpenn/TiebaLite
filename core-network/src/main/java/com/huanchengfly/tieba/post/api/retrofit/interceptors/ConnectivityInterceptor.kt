package com.huanchengfly.tieba.post.api.retrofit.interceptors

import android.util.Log
import com.huanchengfly.tieba.post.api.NetworkRuntime
import com.huanchengfly.tieba.post.api.retrofit.exception.NoConnectivityException
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLHandshakeException

object ConnectivityInterceptor : Interceptor {
    private const val TAG = "ConnectivityInterceptor"

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = runCatching { chain.proceed(chain.request()) }
        val exception = response.exceptionOrNull()

        return when {
            (exception is SocketTimeoutException || exception is SocketException || exception is SSLHandshakeException) &&
                NetworkRuntime.isNetworkConnected() -> throw NoConnectivityException(
                NetworkRuntime.connectivityTimeoutMessage,
            ).apply {
                initCause(exception)
                Log.w(
                    TAG,
                    "ConnectivityInterceptor masked: ${exception.javaClass.name}: ${exception.message}",
                    exception,
                )
            }

            exception is IOException && !NetworkRuntime.isNetworkConnected() -> {
                Log.w(
                    TAG,
                    "ConnectivityInterceptor masked: ${exception.javaClass.name}: ${exception.message}",
                    exception,
                )
                throw NoConnectivityException(
                    NetworkRuntime.noInternetMessage,
                ).apply { initCause(exception) }
            }

            else -> response.getOrThrow()
        }
    }
}
