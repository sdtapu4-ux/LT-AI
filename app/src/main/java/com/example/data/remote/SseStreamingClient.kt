package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSource
import org.json.JSONObject
import java.io.IOException

sealed class StreamEvent {
    data class Token(val text: String) : StreamEvent()
    data class Done(val fullText: String, val sourcesJson: String = "") : StreamEvent()
    data class Error(val message: String) : StreamEvent()
}

class SseStreamingClient(private val okHttpClient: OkHttpClient) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val requestAdapter = moshi.adapter(ChatRequestDto::class.java)

    fun streamChat(
        baseUrl: String,
        authToken: String?,
        requestDto: ChatRequestDto
    ): Flow<StreamEvent> = callbackFlow {
        val cleanBase = baseUrl.trimEnd('/')
        val jsonBody = requestAdapter.toJson(requestDto)
        val reqBuilder = Request.Builder()
            .url("$cleanBase/api/v1/chat/stream")
            .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "text/event-stream")
        if (!authToken.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $authToken")
        }

        val call = okHttpClient.newCall(reqBuilder.build())
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!call.isCanceled()) {
                    trySend(StreamEvent.Error(e.message ?: "Streaming connection failed"))
                }
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    val errText = response.body?.string()?.take(200) ?: "HTTP ${response.code}"
                    trySend(StreamEvent.Error("Backend error (${response.code}): $errText"))
                    response.close()
                    close()
                    return
                }
                val source: BufferedSource? = response.body?.source()
                if (source == null) {
                    trySend(StreamEvent.Error("Empty response stream"))
                    response.close()
                    close()
                    return
                }
                val accumulated = StringBuilder()
                var sourcesJson = ""
                try {
                    while (!source.exhausted() && !call.isCanceled()) {
                        val line = source.readUtf8Line() ?: break
                        if (line.startsWith("data:")) {
                            val payload = line.removePrefix("data:").trim()
                            if (payload == "[DONE]") {
                                break
                            }
                            runCatching {
                                val obj = JSONObject(payload)
                                if (obj.has("error")) {
                                    trySend(StreamEvent.Error(obj.getString("error")))
                                } else {
                                    val delta = obj.optString("token", obj.optString("delta", ""))
                                    if (delta.isNotEmpty()) {
                                        accumulated.append(delta)
                                        trySend(StreamEvent.Token(delta))
                                    }
                                    if (obj.has("sources")) {
                                        sourcesJson = obj.getJSONArray("sources").toString()
                                    }
                                }
                            }.onFailure {
                                if (payload.isNotBlank()) {
                                    accumulated.append(payload)
                                    trySend(StreamEvent.Token(payload))
                                }
                            }
                        }
                    }
                    if (!call.isCanceled()) {
                        trySend(StreamEvent.Done(accumulated.toString(), sourcesJson))
                    }
                } catch (e: Exception) {
                    if (!call.isCanceled()) {
                        trySend(StreamEvent.Error(e.message ?: "Stream interrupted"))
                    }
                } finally {
                    response.close()
                    close()
                }
            }
        })

        awaitClose {
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)
}
