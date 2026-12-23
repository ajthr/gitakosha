package org.gitakosha.android.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    val data: T? = null,
    val error: ApiFailure? = null,
)

@Serializable
data class ApiFailure(
    val code: String = "",
    val message: String = "",
)

@Serializable
data class VerseDetail(
    val id: String = "",
    @SerialName("chapter_id") val chapterId: Int = 0,
    val number: Int = 0,
    val sanskrit: String? = null,
    val iast: String? = null,
    @SerialName("translation_preview") val translationPreview: String? = null,
    val translations: List<Translation> = emptyList(),
) {
    val reference: String
        get() = if (chapterId > 0 && number > 0) "$chapterId.$number" else id
}

@Serializable
data class Translation(
    val language: String = "",
    val kind: String = "",
    val body: String = "",
    val license: String? = null,
    val attribution: String? = null,
) {
    val englishBody: String?
        get() = body.takeIf { language == "en" && it.isNotBlank() }
}
