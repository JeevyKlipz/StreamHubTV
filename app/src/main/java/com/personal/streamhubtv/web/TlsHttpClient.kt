package com.personal.streamhubtv.web

import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import org.conscrypt.Conscrypt
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Shared OkHttpClient explicitly bound to Conscrypt's BoringSSL `SSLSocketFactory`
 * so older Android TVs (Android 5–9) get full TLS 1.3 + modern cipher suites
 * for catalog fetches, ExoPlayer streams, and the WebView TLS bridge.
 */
object TlsHttpClient {
    val client: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionSpecs(
                listOf(
                    ConnectionSpec.MODERN_TLS,
                    ConnectionSpec.COMPATIBLE_TLS,
                    ConnectionSpec.CLEARTEXT
                )
            )

        runCatching {
            val provider = Conscrypt.newProvider()
            val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
                init(null as KeyStore?)
            }
            val trustManager = tmf.trustManagers.filterIsInstance<X509TrustManager>().first()
            val sslContext = SSLContext.getInstance("TLS", provider).apply {
                init(null, arrayOf<TrustManager>(trustManager), null)
            }
            builder.sslSocketFactory(sslContext.socketFactory, trustManager)
        }

        builder.build()
    }
}
