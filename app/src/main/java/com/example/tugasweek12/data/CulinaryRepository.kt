package com.example.tugasweek12.data

import com.example.tugasweek12.model.CulinaryMenuItem
import com.example.tugasweek12.model.CulinarySpot

object CulinaryRepository {
    val curatedSpots = mutableListOf(
        CulinarySpot(
            name = "Kantin Pusat ITS (Pujasera)",
            category = "Kantin Kampus",
            priceRange = "Rp 10k - 22k",
            description = "Pusat jajanan dan makan siang utama di dalam area Kampus ITS Sukolilo dengan banyak pilihan stan nasi, penyetan, mie, dan minuman hemat mahasiswa.",
            address = "Jl. Teknik Mesin, Kampus ITS Sukolilo, Keputih, Surabaya",
            latitude = -7.283836,
            longitude = 112.794111,
            menuList = listOf(
                CulinaryMenuItem("Nasi Ayam Penyet + Sambal", "Rp 15.000"),
                CulinaryMenuItem("Nasi Campur / Rames", "Rp 13.000"),
                CulinaryMenuItem("Mie Goreng Jawa + Telur", "Rp 12.000"),
                CulinaryMenuItem("Es Teh Manis / Es Jeruk", "Rp 4.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Kantin Teknik Sipil ITS",
            category = "Kantin Kampus",
            priceRange = "Rp 10k - 20k",
            description = "Kantin favorit mahasiswa di jalur Main Spine ITS dengan menu cepat saji rumahan, soto ayam, nasi goreng, dan minuman segar untuk jeda kuliah.",
            address = "Main Spine ITS, Kampus ITS Sukolilo, Keputih, Surabaya",
            latitude = -7.279979,
            longitude = 112.793194,
            menuList = listOf(
                CulinaryMenuItem("Soto Ayam + Nasi", "Rp 13.000"),
                CulinaryMenuItem("Nasi Goreng Jawa", "Rp 14.000"),
                CulinaryMenuItem("Tahu Tek Surabaya", "Rp 12.000"),
                CulinaryMenuItem("Es Milo / Es Teh", "Rp 5.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Warung Tegal Citra Baru (Gebang)",
            category = "Warteg 24 Jam",
            priceRange = "Rp 10k - 22k",
            description = "Warteg prasmanan 24 jam yang sangat dikenal mahasiswa dan anak kos ITS di kawasan Gebang Lor dengan puluhan lauk rumahan siap pilih.",
            address = "Jl. Gebang Lor No. 01, Gebang Putih, Sukolilo, Surabaya",
            latitude = -7.281066,
            longitude = 112.787850,
            menuList = listOf(
                CulinaryMenuItem("Nasi Rames Ayam Kecap + Sayur", "Rp 14.000"),
                CulinaryMenuItem("Nasi Telur Balado + Orek Tempe", "Rp 11.000"),
                CulinaryMenuItem("Ayam Bakar + Sambal Terasi", "Rp 16.000"),
                CulinaryMenuItem("Es Teh Manis", "Rp 3.500")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Kuliner Malam Gebang Wetan",
            category = "Penyetan & Warung Malam",
            priceRange = "Rp 12k - 28k",
            description = "Deretan warung penyetan dan lalapan malam di Jl. Gebang Wetan yang ramai mahasiswa untuk makan malam cepat dan mengenyangkan.",
            address = "Jl. Gebang Wetan, Gebang Putih, Sukolilo, Surabaya",
            latitude = -7.282185,
            longitude = 112.788976,
            menuList = listOf(
                CulinaryMenuItem("Penyetan Lele + Nasi + Lalapan", "Rp 14.000"),
                CulinaryMenuItem("Ayam Goreng Sambal Bawang", "Rp 17.000"),
                CulinaryMenuItem("Bebek Goreng + Sambal Korek", "Rp 24.000"),
                CulinaryMenuItem("Es Jeruk Segar", "Rp 5.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Kedai & Geprek Jl. Teknik Kimia",
            category = "Makan Cepat & Kopi",
            priceRange = "Rp 12k - 25k",
            description = "Area kedai makan dan minuman dekat gerbang timur ITS sepanjang Jl. Teknik Kimia, cocok untuk makan siang atau beli kopi sebelum masuk kampus.",
            address = "Jl. Teknik Kimia, Keputih, Sukolilo, Surabaya",
            latitude = -7.282507,
            longitude = 112.797730,
            menuList = listOf(
                CulinaryMenuItem("Ayam Geprek Sambal Bawang + Nasi", "Rp 15.000"),
                CulinaryMenuItem("Nasi Telur Crispy Saus Mentega", "Rp 13.000"),
                CulinaryMenuItem("Es Kopi Susu Gula Aren", "Rp 15.000"),
                CulinaryMenuItem("Es Matcha Latte", "Rp 16.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Warung Tombo Luwe",
            category = "Masakan Rumahan",
            priceRange = "Rp 10k - 20k",
            description = "Warung makan rumahan legendaris di Jl. Arief Rahman Hakim yang terkenal dengan sayur lodeh tewel, sayur sop, dan lauk hemat mahasiswa.",
            address = "Jl. Arief Rahman Hakim No. 52A, Keputih, Sukolilo, Surabaya",
            latitude = -7.290696,
            longitude = 112.792497,
            menuList = listOf(
                CulinaryMenuItem("Nasi Sayur Lodeh Tewel + Telur Dadar", "Rp 12.000"),
                CulinaryMenuItem("Nasi Sayur Sop + Dadar Jagung", "Rp 11.000"),
                CulinaryMenuItem("Nasi Rames Botok + Tempe Goreng", "Rp 12.000"),
                CulinaryMenuItem("Es Teh Tawar / Manis", "Rp 3.500")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Soto Ayam Barokah Asli Lamongan",
            category = "Soto Lamongan",
            priceRange = "Rp 13k - 24k",
            description = "Warung soto ayam khas Lamongan dengan taburan koya gurih di kawasan Keputih Tegal, pilihan hangat untuk sarapan maupun makan malam.",
            address = "Jl. Keputih Tegal No. 4, Keputih, Sukolilo, Surabaya",
            latitude = -7.297114,
            longitude = 112.800587,
            menuList = listOf(
                CulinaryMenuItem("Nasi Soto Ayam Koya", "Rp 15.000"),
                CulinaryMenuItem("Nasi Soto Ayam + Telur Muda", "Rp 19.000"),
                CulinaryMenuItem("Soto Jeroan Ayam", "Rp 17.000"),
                CulinaryMenuItem("Es Jeruk / Teh Hangat", "Rp 5.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Wizzmie Mulyosari",
            category = "Mie Pedas & Nongkrong",
            priceRange = "Rp 10k - 26k",
            description = "Gerai mie pedas populer di Jl. Raya Mulyosari dengan area duduk luas, aneka dimsum, sushi roll, dan harga ramah mahasiswa.",
            address = "Jl. Raya Mulyosari, Kalisari, Mulyorejo, Surabaya",
            latitude = -7.274164,
            longitude = 112.797762,
            menuList = listOf(
                CulinaryMenuItem("Mie Goyang / Mie Disko", "Rp 11.500"),
                CulinaryMenuItem("Dimsum Udang Rambutan", "Rp 11.000"),
                CulinaryMenuItem("Chicken Teriyaki Sushi Roll", "Rp 13.000"),
                CulinaryMenuItem("Es Genderuwo / Es Teh", "Rp 9.500")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Warung Sasak Mulyosari",
            category = "Masakan Nusantara",
            priceRange = "Rp 18k - 35k",
            description = "Rumah makan khas Lombok di koridor Mulyosari Tengah yang terkenal dengan olahan ayam suwir pedas dan bumbu rempah kuat.",
            address = "Jl. Raya Mulyosari No. 142, Kalisari, Mulyorejo, Surabaya",
            latitude = -7.265200,
            longitude = 112.801000,
            menuList = listOf(
                CulinaryMenuItem("Nasi Balap Puyung Ayam Suwir", "Rp 22.000"),
                CulinaryMenuItem("Ayam Bakar Taliwang", "Rp 28.000"),
                CulinaryMenuItem("Plecing Kangkung", "Rp 12.000"),
                CulinaryMenuItem("Es Jeruk Nipis", "Rp 7.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            name = "Laoban Mulyosari (by Uncle Osh)",
            category = "Kopitiam & Kafe",
            priceRange = "Rp 15k - 38k",
            description = "Kopitiam bernuansa klasik di Mulyosari yang cocok untuk sarapan, nongkrong, maupun mengerjakan tugas dengan sajian roti bakar kaya dan kopi tarik.",
            address = "Jl. Raya Mulyosari No. 166, Kalisari, Mulyorejo, Surabaya",
            latitude = -7.264041,
            longitude = 112.801534,
            menuList = listOf(
                CulinaryMenuItem("Kaya Butter Toast", "Rp 18.000"),
                CulinaryMenuItem("Mie Singapore", "Rp 26.000"),
                CulinaryMenuItem("Dimsum Ayam Kukus", "Rp 19.000"),
                CulinaryMenuItem("Kopi Tarik / Kopi O", "Rp 16.000")
            ),
            isRealtimeOsm = false
        )
    )
}
