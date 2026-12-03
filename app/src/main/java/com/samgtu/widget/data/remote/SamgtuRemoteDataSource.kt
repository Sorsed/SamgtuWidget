package com.samgtu.widget.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class SamgtuRemoteDataSource {

    suspend fun fetchSchedulePageHtml(): String =
        httpGet("https://samgtu.ru/students/schedule")

    suspend fun fetchGroupsJson(facultyId: Int, course: Int): String =
        httpGet("https://samgtu.ru/students/getgrouplist?Course=$course&Faculty=$facultyId")

    suspend fun fetchScheduleJson(groupId: Int, weekNumber: Int): String =
        httpGet("https://samgtu.ru/students/getschedule?GroupID=$groupId&WeekNumber=$weekNumber")

    private suspend fun httpGet(urlString: String): String = withContext(Dispatchers.IO) {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) SamgtuWidget/1.0")
            setRequestProperty("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("HTTP $code from $urlString")
            }
            body
        } finally {
            connection.disconnect()
        }
    }
}
