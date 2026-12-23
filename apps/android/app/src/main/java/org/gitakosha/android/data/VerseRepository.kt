package org.gitakosha.android.data

interface VerseRepository {
    suspend fun verseOfTheDay(): VerseDetail
}

class RemoteVerseRepository(
    private val api: GitakoshaApi = ApiClient.api,
) : VerseRepository {
    override suspend fun verseOfTheDay(): VerseDetail =
        api.verseOfTheDay().data ?: throw IllegalStateException("The API returned no verse.")
}
