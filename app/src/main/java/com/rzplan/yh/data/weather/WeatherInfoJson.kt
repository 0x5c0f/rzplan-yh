package com.rzplan.yh.data.weather

import org.json.JSONArray
import org.json.JSONObject

/** WeatherInfo ↔ JSON 序列化，用于本地缓存（断网回退显示上次天气）。 */
object WeatherInfoJson {

    fun toJson(i: WeatherInfo): String {
        val o = JSONObject()
        o.put("locationName", i.locationName)
        o.put("source", i.source)
        o.put("accuracy", i.accuracy)
        o.put("tempC", i.tempC.toDouble())
        o.put("condition", i.condition)
        i.humidity?.let { o.put("humidity", it) }
        i.windDir?.let { o.put("windDir", it) }
        i.windScale?.let { o.put("windScale", it) }
        o.put("updatedAt", i.updatedAt)

        val daily = JSONArray()
        i.daily.forEach { d ->
            val jo = JSONObject()
            jo.put("date", d.date)
            jo.put("dayCondition", d.dayCondition)
            jo.put("tempMinC", d.tempMinC.toDouble())
            jo.put("tempMaxC", d.tempMaxC.toDouble())
            daily.put(jo)
        }
        o.put("daily", daily)
        i.dailyDays?.let { o.put("dailyDays", it) }

        val hourly = JSONArray()
        i.hourly.forEach { h ->
            val jo = JSONObject()
            jo.put("time", h.time)
            jo.put("condition", h.condition)
            jo.put("tempC", h.tempC.toDouble())
            h.pop?.let { jo.put("pop", it) }
            h.dayLabel?.let { jo.put("dayLabel", it) }
            hourly.put(jo)
        }
        o.put("hourly", hourly)

        i.minuteSummary?.let { o.put("minuteSummary", it) }
        return o.toString()
    }

    fun fromJson(s: String): WeatherInfo? = try {
        val o = JSONObject(s)
        val daily = mutableListOf<DailyForecast>()
        o.optJSONArray("daily")?.let { a ->
            (0 until a.length()).forEach { idx ->
                val jo = a.getJSONObject(idx)
                daily.add(
                    DailyForecast(
                        date = jo.getString("date"),
                        dayCondition = jo.getString("dayCondition"),
                        tempMinC = jo.optDouble("tempMinC").toFloat(),
                        tempMaxC = jo.optDouble("tempMaxC").toFloat()
                    )
                )
            }
        }
        val hourly = mutableListOf<HourlyForecast>()
        o.optJSONArray("hourly")?.let { a ->
            (0 until a.length()).forEach { idx ->
                val jo = a.getJSONObject(idx)
                hourly.add(
                    HourlyForecast(
                        time = jo.getString("time"),
                        condition = jo.getString("condition"),
                        tempC = jo.optDouble("tempC").toFloat(),
                        pop = if (jo.has("pop")) jo.getInt("pop") else null,
                        dayLabel = if (jo.has("dayLabel")) jo.getString("dayLabel") else null
                    )
                )
            }
        }
        WeatherInfo(
            locationName = o.getString("locationName"),
            source = o.getString("source"),
            accuracy = o.getString("accuracy"),
            tempC = o.optDouble("tempC").toFloat(),
            condition = o.getString("condition"),
            humidity = if (o.has("humidity")) o.getInt("humidity") else null,
            windDir = if (o.has("windDir")) o.getString("windDir") else null,
            windScale = if (o.has("windScale")) o.getString("windScale") else null,
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            daily = daily,
            dailyDays = if (o.has("dailyDays")) o.getInt("dailyDays") else null,
            hourly = hourly,
            minuteSummary = if (o.has("minuteSummary")) o.getString("minuteSummary") else null
        )
    } catch (_: Exception) { null }
}
