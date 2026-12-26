package com.redcart.android.devicetests

import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject

/** What our product server says, as `./gradlew :app:recordAnswers` has written it down. */
object RecordedAnswers {
    /** The JSON for each request, named by its method, its address and its body. */
    private val answers: Map<String, String> by lazy {
        InstrumentationRegistry.getInstrumentation().context.assets.open("dummy-data/server-answers.tsv").bufferedReader().useLines { lines ->
            lines.associate { it.substringBefore('\t') to it.substringAfter('\t') }
        }
    }

    /** Nothing when the recording does not reach that far. */
    fun answerTo(request: String): String? = answers[request]

    fun product(id: Int): JSONObject? = answerTo("GET /app/goods/info/info?id=$id")?.let { JSONObject(it).getJSONObject("data") }
}
