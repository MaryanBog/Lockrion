package com.lockrion.app

import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal const val FEED_URL = "https://lockrion.com/journal.json"

internal fun parseFeed(raw:String): Pair<List<Entry>, List<Entry>> {
    val rows = JSONArray(raw)
    require(rows.length() in 1..250)
    val ids = mutableSetOf<String>()
    val known = projects(false).map { it.id }.toSet()
    val en = mutableListOf<Entry>()
    val ru = mutableListOf<Entry>()
    for(i in 0 until rows.length()) {
        val row = rows.getJSONObject(i)
        fun field(name:String, limit:Int) = (row.get(name) as String).trim().also {
            require(it.length in 1..limit)
        }
        val id = field("key",80)
        require(ids.add(id))
        val project = field("project",40)
        val date = field("date",10)
        require(date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")))
        if(project !in known) continue
        fun entry(lang:String) = Entry(id,project,date,field("title_"+lang,160),field("body_"+lang,5000))
        en.add(entry("en"))
        ru.add(entry("ru"))
    }
    require(en.isNotEmpty())
    return en.sortedByDescending { it.date } to ru.sortedByDescending { it.date }
}

internal fun downloadFeed():String {
    val connection = URL(FEED_URL).openConnection() as HttpsURLConnection
    try {
        connection.connectTimeout=5000
        connection.readTimeout=6000
        connection.instanceFollowRedirects=false
        connection.useCaches=false
        require(connection.responseCode==200)
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            val data=StringBuilder()
            val buffer=CharArray(4096)
            while(true) {
                val n=reader.read(buffer)
                if(n<0) break
                require(data.length+n<=512000)
                data.append(buffer,0,n)
            }
            data.toString()
        }
    } finally {
        connection.disconnect()
    }
}
