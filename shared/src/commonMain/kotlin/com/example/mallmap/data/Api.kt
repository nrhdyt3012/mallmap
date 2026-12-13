package com.example.mallmap.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.accept
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy

class ApiException(val code: Int, message: String) : Exception(message)

@OptIn(ExperimentalSerializationApi::class)
val apiJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    namingStrategy = JsonNamingStrategy.SnakeCase
}

object Api {
    var baseUrl = "https://enjoyer-revivable-sighing.ngrok-free.dev/api"
    var token: String? = null

    val client = HttpClient {
        install(ContentNegotiation) { json(apiJson) }
        install(HttpTimeout) {
            requestTimeoutMillis = 90_000
            connectTimeoutMillis = 90_000
            socketTimeoutMillis = 90_000
        }
    }

    suspend fun request(
        method: HttpMethod,
        path: String,
        block: HttpRequestBuilder.() -> Unit = {},
    ): HttpResponse {
        val res = client.request(baseUrl + path) {
            this.method = method
            accept(ContentType.Application.Json)
            header("ngrok-skip-browser-warning", "true")   // BARU
            token?.let { bearerAuth(it) }
            block()
        }
        if (!res.status.isSuccess()) {
            val msg = runCatching { res.body<ApiError>().message }.getOrNull()
            val text = msg?.ifBlank { null } ?: "Error ${res.status.value}"
            throw ApiException(
                res.status.value,
                // 5xx = kesalahan di backend; detailnya hanya ada di log Laravel
                if (res.status.value >= 500) "Server error ${res.status.value}: cek storage/logs/laravel.log. $text".take(300) else text,
            )
        }
        return res
    }

    suspend inline fun <reified T> get(path: String): T =
        request(HttpMethod.Get, path).body()

    suspend inline fun <reified B> push(method: HttpMethod, path: String, body: B) {
        request(method, path) {
            contentType(ContentType.Application.Json)
            setBody(body)
        }
    }

    /** POST yang mengembalikan data yang baru dibuat. */
    suspend inline fun <reified B, reified R> create(path: String, body: B): R =
        request(HttpMethod.Post, path) {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.body()

    suspend fun delete(path: String) {
        request(HttpMethod.Delete, path)
    }

    suspend fun login(email: String, password: String): LoginResp = session("/login", LoginReq(email, password))

    private suspend inline fun <reified B> session(path: String, body: B): LoginResp {
        val res: LoginResp = create(path, body)
        token = res.token
        return res
    }

    /** Lupakan token di aplikasi dan kembalikan nilainya supaya bisa dicabut di server. */
    fun forgetToken(): String? = token.also { token = null }

    suspend fun revoke(oldToken: String) {
        request(HttpMethod.Post, "/logout") { bearerAuth(oldToken) }
    }
}
