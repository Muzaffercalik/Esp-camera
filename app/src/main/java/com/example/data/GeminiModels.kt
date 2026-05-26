package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    @Json(name = "contents") val contents: List<Content>,
    @Json(name = "generationConfig") val generationConfig: GenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    @Json(name = "parts") val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class InlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
    @Json(name = "responseSchema") val responseSchema: Map<String, Any>? = null,
    @Json(name = "temperature") val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    @Json(name = "candidates") val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    @Json(name = "content") val content: Content?
)

// --- Structuring the Object Detection Result ---

@JsonClass(generateAdapter = true)
data class EspObject(
    @Json(name = "box_2d") val box_2d: List<Int>?, // [ymin, xmin, ymax, xmax] 0-1000 range
    @Json(name = "label") val label: String,       // "Mercedes C-Class" or "Kadın (Kırmızı Montlu)"
    @Json(name = "category") val category: String, // "insan", "araba", "motosiklet", "bisiklet", "diger"
    @Json(name = "sub_category") val sub_category: String?,
    @Json(name = "tracking_id") val tracking_id: Int,
    @Json(name = "details") val details: String,   // Brand details, outfit color, tracking speed, direction
    @Json(name = "gender") val gender: String?,    // "erkek", "kadin", "belirsiz"
    @Json(name = "estimated_distance") val estimated_distance: String? = null // e.g. "4.2m"
)

@JsonClass(generateAdapter = true)
data class EspResponse(
    @Json(name = "objects") val objects: List<EspObject>
)
