package com.example.data

data class PresetScenario(
    val id: String,
    val title: String,
    val description: String,
    val imageUrl: String,
    val sampleObjects: List<EspObject>
)

object PresetScenarios {
    val list = listOf(
        PresetScenario(
            id = "sports_car",
            title = "Pistte Spor Araba",
            description = "Tekil lüks spor araç tespiti ve marka/model analizi",
            imageUrl = "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=800",
            sampleObjects = listOf(
                EspObject(
                    box_2d = listOf(350, 150, 800, 850),
                    label = "Porsche 911 Carrera GTS",
                    category = "araba",
                    sub_category = "coupe",
                    tracking_id = 412,
                    details = "Koyu metalik gri renk, LED far tasarımı, 20-inç jantlar, arkadan itişli gövde",
                    gender = "belirsiz",
                    estimated_distance = "3.8m"
                )
            )
        ),
        PresetScenario(
            id = "city_traffic",
            title = "Şehir İçi Kavşak",
            description = "Çoklu araç tespiti, SUV/Sedan sınıflandırma ve marka tespiti",
            imageUrl = "https://images.unsplash.com/photo-1506015391300-4802dc74de2e?w=800",
            sampleObjects = listOf(
                EspObject(
                    box_2d = listOf(560, 200, 740, 480),
                    label = "Toyota RAV4 Hybrid",
                    category = "araba",
                    sub_category = "suv",
                    tracking_id = 101,
                    details = "İnci beyazı rengi, 2021 model kasa tasarımı, LED imzalı ön ızgara",
                    gender = "belirsiz",
                    estimated_distance = "5.2m"
                ),
                EspObject(
                    box_2d = listOf(570, 520, 700, 750),
                    label = "Tesla Model 3",
                    category = "araba",
                    sub_category = "sedan",
                    tracking_id = 102,
                    details = "Gece grisi rengi, otonom sürüş sensörleri aktif, aerodinamik kapaklar",
                    gender = "belirsiz",
                    estimated_distance = "8.1m"
                ),
                EspObject(
                    box_2d = listOf(540, 10, 610, 150),
                    label = "Ford Transit Custom",
                    category = "araba",
                    sub_category = "van",
                    tracking_id = 103,
                    details = "Mavi renkli hafif ticari, yan sürgülü kapı tasarımı",
                    gender = "belirsiz",
                    estimated_distance = "14.5m"
                )
            )
        ),
        PresetScenario(
            id = "pedestrians",
            title = "Yaya Geçidi Koordinasyon",
            description = "Kalabalık insan takibi, cinsiyet tespiti, kıyafet ve hız analizi",
            imageUrl = "https://images.unsplash.com/photo-1485738422979-f5c462d49f74?w=800",
            sampleObjects = listOf(
                EspObject(
                    box_2d = listOf(140, 220, 880, 480),
                    label = "Kadın (Kot Ceket)",
                    category = "insan",
                    sub_category = "yaya",
                    tracking_id = 12,
                    details = "Mavi kot ceket, siyah tayt, sarı omuz boyu saçlar, tahmini yaş 27, elinde çanta",
                    gender = "kadin",
                    estimated_distance = "2.6m"
                ),
                EspObject(
                    box_2d = listOf(180, 530, 910, 750),
                    label = "Erkek (Kahve Trençkot)",
                    category = "insan",
                    sub_category = "yaya",
                    tracking_id = 13,
                    details = "Geniş kahverengi palto, koyu renk pantolon, esmer, tahmini hız 4.8 km/h",
                    gender = "erkek",
                    estimated_distance = "4.1m"
                ),
                EspObject(
                    box_2d = listOf(220, 770, 810, 930),
                    label = "Kadın (Gözlüklü)",
                    category = "insan",
                    sub_category = "yaya",
                    tracking_id = 14,
                    details = "Siyah çerçeveli gözlük, telefonla konuşuyor, bej kazak, otonom kilit aktif",
                    gender = "kadin",
                    estimated_distance = "1.9m"
                )
            )
        ),
        PresetScenario(
            id = "business_meeting",
            title = "Ofis Analiz",
            description = "Ofis içi insan tespiti, giyim tarzı ve duruş analizi",
            imageUrl = "https://images.unsplash.com/photo-1542838132-92c53300491e?w=800",
            sampleObjects = listOf(
                EspObject(
                    box_2d = listOf(120, 150, 750, 420),
                    label = "Erkek (Takım Elbise)",
                    category = "insan",
                    sub_category = "ofis",
                    tracking_id = 5,
                    details = "Koyu lacivert takım elbise, beyaz gömlek, kravat takılı, yaş tahmini 38",
                    gender = "erkek",
                    estimated_distance = "1.5m"
                ),
                EspObject(
                    box_2d = listOf(150, 460, 820, 710),
                    label = "Kadın (Ofis Şık)",
                    category = "insan",
                    sub_category = "ofis",
                    tracking_id = 6,
                    details = "Gri blazer ceket, siyah pantolon, gözlüklü, elinde tablet taşıyor",
                    gender = "kadin",
                    estimated_distance = "2.1m"
                )
            )
        )
    )
}
