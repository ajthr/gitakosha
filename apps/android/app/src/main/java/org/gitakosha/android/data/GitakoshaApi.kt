package org.gitakosha.android.data

import retrofit2.http.GET

interface GitakoshaApi {
    @GET("v1/verse-of-the-day")
    suspend fun verseOfTheDay(): ApiEnvelope<VerseDetail>
}
