package com.example.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class UsageSync(private val context:Context) {
    private val client=OkHttpClient.Builder().callTimeout(25,TimeUnit.SECONDS).build()
    suspend fun sync(id:String,force:Boolean):Boolean=withContext(Dispatchers.IO) {
        val format=UsageStore.formats[id] ?: return@withContext false
        val file=File(context.filesDir,"usage-v1-$format.json")
        val cache=AtomicFile(file)
        if(file.isFile) {
            val local=runCatching { UsageStore.parse(id,cache.readFully().decodeToString(),file.lastModified()) }.getOrNull()
            if(local!=null) {
                UsageStore.publish(id,local)
                if(!force && System.currentTimeMillis()-file.lastModified()<7*86400000L)return@withContext true
            }
        }
        val request=Request.Builder().url("https://data.pkmn.cc/stats/$format.json").build()
        val raw=client.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            val source=requireNotNull(response.body).source()
            check(!source.request(12000001L))
            source.readUtf8()
        }
        val data=UsageStore.parse(id,raw,System.currentTimeMillis())
        ensureActive()
        val out=cache.startWrite()
        try { out.write(raw.toByteArray());cache.finishWrite(out) }
        catch(e:Exception){ cache.failWrite(out);throw e }
        UsageStore.publish(id,data)
        true
    }
}
