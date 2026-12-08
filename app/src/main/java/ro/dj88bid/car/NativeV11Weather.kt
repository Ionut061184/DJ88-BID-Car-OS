package ro.dj88bid.car

import android.content.Context
import org.json.JSONObject

/** Reuses BID's foreground weather source without evaluating JavaScript in the editor. */
class NativeV11Weather(context: Context, sink: Sink) {
    interface Sink { fun accept(data: JSONObject) }
    private val source = BidGpsWeather(context) {}
    init { source.nativeSink = { sink.accept(it) } }
    fun start() = source.start()
    fun stop() = source.stop()
    fun close() { source.nativeSink = null; source.close() }
}
