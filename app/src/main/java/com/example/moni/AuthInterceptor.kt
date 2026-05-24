package com.example.moni

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val requestBuilder = chain.request().newBuilder()
        TokenHolder.idToken?.let { token ->
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }
        return chain.proceed(requestBuilder.build())
    }
}

object TokenHolder {
    @JvmField
    @Volatile
    var idToken: String? = null

    @JvmStatic
    fun clear() {
        idToken = null
    }
}
