package org.gitakosha.android.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface GitaRepository {
    suspend fun load(): GitaData
}

/** Reads the complete edition bundled in `assets/gita.json`; the API remains an optional enhancement. */
class BundledGitaRepository(context: Context) : GitaRepository {
    private val appContext = context.applicationContext

    override suspend fun load(): GitaData = withContext(Dispatchers.IO) {
        appContext.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { reader ->
            GitaDataLoader.parse(reader.readText())
        }
    }

    companion object {
        const val ASSET_NAME = "gita.json"
    }
}
