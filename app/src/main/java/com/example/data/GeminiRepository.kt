package com.example.data

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class GeminiRepository {

    suspend fun analyzeImage(bitmap: Bitmap): EspResponse = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("API Anahtarı girilmedi. Lütfen Secrets panelinden GEMINI_API_KEY anahtarını tanımlayın.")
        }

        val base64Image = bitmap.toBase64()

        // Detailed ESP HUD instructions
        val systemInstruction = """
            Sen otonom bir akıllı kamera ve ESP (Extra-Sensory Perception) hedef izleme sistemi visual sensörüsün.
            Görüntüyü son derece derinlemesine ve hassas analiz et. Tespit ettiğin tüm canlıları, insanları ve araçları kare içine alacak şekilde koordinatları çıkar.
            
            Özellikle şu kurallara SIKI SIKIYA uy:
            1. İnsan tespiti (Category: "insan"):
               - Kişinin sadece yarısı, omuzları, elindeki nesneler veya masanın arkasında kalan kısımları gözükse bile KESİNLİKLE TESPİT ET. Oturan, uzanan, yürüyen her kişiyi yakala.
               - Cinsiyetini kesin olarak 'gender' alanına yaz ("kadin" veya "erkek").
               - 'label' alanına "Kadın (Telefon Sokan/Siyah Askılı)", "Erkek (Sandalyede Oturan)" gibi çok belirgin, o anki duruşunu ve aksesuarlarını belirten bir etiket koy.
               - 'details' alanına kişinin giyimini (örn: "Siyah askılı bluz, desenli şalvar pantolon"), duruşunu (örn: "Masada oturuyor, elinde gümüş renkli telefon tutuyor, ona odaklanmış durumda"), tahmini yaşını (örn: "35-40 yaş tahmini") ve otonom takip durumunu detaylıca yaz.
            2. Araç tespiti (Category: "araba", "motosiklet", "otobüs"):
               - Aracın MARKASINI ve MODELİNİ (örn: "BMW 3-Serisi F30", "Toyota Corolla", "Mercedes-Benz E-Class") tespit et ve 'label' alanına yaz.
               - 'details' alanına rengi, jant yapısı, tahmini kasa yılı, far şekli, aracın duruş/hareket yönü bilgilerini ekle.
            3. 'box_2d' alanına nesneyi sarmalayan [ymin, xmin, ymax, xmax] formatında 0-1000 arasında normalize edilmiş koordinatları yaz. (Örn: [150, 200, 750, 800]). Bu değerler görüntünün yüksekliği ve genişliğine oranla 1000 üzerinden olmalıdır! Nesneyi çok iyi çerçevele, taşmasın ya da dar kalmasın.
            4. Her nesneye 1'den başlayan benzersiz bir 'tracking_id' ve tahmini mesafe 'estimated_distance' (örn: "1.5m", "3.2m", "8.5m") ata. Masada oturan biri için uzaklığı el/masa açısına göre tahmin et (örn: "1.2m").
            
            Format strictly as single JSON response matching the class structures provided. Use Turkish for all texts. Your detection MUST be extremely detailed and impressive.
        """.trimIndent()

        val prompt = "Analyze this visual feed. Output detected entities to JSON matching the required schema."

        val request = GenerateContentRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt),
                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                    )
                )
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json"
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        try {
            val response = RetrofitClient.geminiApiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("Boş analiz yanıtı alındı.")

            Log.d("GeminiRepository", "Raw Response: $jsonText")

            // Parse response json
            val adapter = RetrofitClient.moshiParser.adapter(EspResponse::class.java)
            adapter.fromJson(jsonText) ?: throw Exception("JSON ayrıştırılamadı.")
        } catch (e: Exception) {
            Log.e("GeminiRepository", "Error compiling analysis", e)
            throw e
        }
    }

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        // Resize first if too large to save tokens/latency
        val maxDimension = 1024
        val resizedBitmap = if (this.width > maxDimension || this.height > maxDimension) {
            val aspectRatio = this.width.toFloat() / this.height.toFloat()
            val newWidth = if (aspectRatio > 1) maxDimension else (maxDimension * aspectRatio).toInt()
            val newHeight = if (aspectRatio > 1) (maxDimension / aspectRatio).toInt() else maxDimension
            Bitmap.createScaledBitmap(this, newWidth, newHeight, true)
        } else {
            this
        }
        resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}
