package me.proxer.app.util.http

import org.chromium.net.CronetEngine
import java.io.IOException
import org.chromium.net.UrlRequest
import org.chromium.net.UrlResponseInfo
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Blocking GET via Cronet (Chromium network stack, browser-like TLS fingerprint).
 * Used for hosts that some networks refuse for plain OkHttp connections.
 */
fun CronetEngine.getString(url: String, headers: Map<String, String> = emptyMap(), timeoutSeconds: Long = 15): String {
    val latch = CountDownLatch(1)
    val output = ByteArrayOutputStream()
    var result: String? = null
    var failure: Exception? = null

    val callback = object : UrlRequest.Callback() {
        private val buffer = ByteBuffer.allocateDirect(16 * 1024)

        override fun onResponseStarted(request: UrlRequest, info: UrlResponseInfo) {
            request.read(buffer)
        }

        override fun onReadCompleted(request: UrlRequest, info: UrlResponseInfo, byteBuffer: ByteBuffer) {
            byteBuffer.flip()
            val bytes = ByteArray(byteBuffer.remaining())
            byteBuffer.get(bytes)
            output.write(bytes)
            byteBuffer.clear()
            request.read(byteBuffer)
        }

        override fun onSucceeded(request: UrlRequest, info: UrlResponseInfo) {
            result = output.toString("UTF-8")
            latch.countDown()
        }

        override fun onRedirectReceived(request: UrlRequest, info: UrlResponseInfo, newLocationUrl: String) {
            request.followRedirect()
        }

        override fun onFailed(request: UrlRequest, info: UrlResponseInfo?, error: org.chromium.net.CronetException) {
            failure = error
            latch.countDown()
        }

        override fun onCanceled(request: UrlRequest, info: UrlResponseInfo) {
            failure = IOException("Request was canceled")
            latch.countDown()
        }
    }

    val request = newUrlRequestBuilder(url, callback, Executors.newSingleThreadExecutor())
        .apply { headers.forEach { (key, value) -> addHeader(key, value) } }
        .build()

    request.start()
    latch.await(timeoutSeconds, TimeUnit.SECONDS)
    request.cancel()

    failure?.let { throw it }
    return result ?: error("Cronet request to $url timed out")
}
