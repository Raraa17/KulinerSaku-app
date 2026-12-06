package com.example.tugasweek12.data

import com.example.tugasweek12.model.CulinaryMenuItem
import com.example.tugasweek12.model.CulinarySpot

object CulinaryRepository {
    val curatedSpots = mutableListOf(
        CulinarySpot(
            "Kantin Pusat ITS (Pujasera)",
            "Budget Mahasiswa",
            "Rp 10k - 25k",
            "Pusat kuliner legendaris di dalam kampus ITS dengan beragam pilihan makanan dan minuman hemat khas mahasiswa.",
            "Komplek Kampus ITS Sukolilo, Surabaya",
            -7.2825,
            112.7943,
            listOf(
                CulinaryMenuItem("Nasi Ayam Penyet", "Rp 15.000"),
                CulinaryMenuItem("Es Teh Manis", "Rp 4.000"),
                CulinaryMenuItem("Mie Goreng Spesial", "Rp 12.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            "Gebang Lor Street Food",
            "Kuliner Malam",
            "Rp 12k - 30k",
            "Kawasan jajanan malam paling ramai di dekat gerbang ITS, mulai dari aneka penyetan, seafood, hingga martabak.",
            "Jl. Gebang Lor, Sukolilo, Surabaya",
            -7.2885,
            112.7850,
            listOf(
                CulinaryMenuItem("Penyetan Lele", "Rp 13.000"),
                CulinaryMenuItem("Nasi Bebek Sambal Hitam", "Rp 22.000"),
                CulinaryMenuItem("Martabak Manis Mini", "Rp 15.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            "Kopi Kenangan Keputih",
            "Kafe Nugas",
            "Rp 15k - 40k",
            "Tempat ngopi dan nugas favorit mahasiswa dengan suasana tenang, AC sejuk, dan stopkontak di setiap meja.",
            "Jl. Keputih Raya No. 45, Surabaya",
            -7.2845,
            112.7960,
            listOf(
                CulinaryMenuItem("Kopi Kenangan Mantan", "Rp 20.000"),
                CulinaryMenuItem("Roti Bakar Cokelat Keju", "Rp 18.000"),
                CulinaryMenuItem("Americano", "Rp 16.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            "Wizzmie Mulyosari",
            "Kafe Nugas",
            "Rp 10k - 25k",
            "Mie pedas hits dengan area luas, fasilitas lengkap, dan harga ramah di kantong mahasiswa untuk nongkrong lama.",
            "Jl. Dr. Ir. H. Soekarno, Mulyosari, Surabaya",
            -7.2750,
            112.7890,
            listOf(
                CulinaryMenuItem("Mie Manis Disko (Level 3)", "Rp 12.000"),
                CulinaryMenuItem("Es Rainbow", "Rp 9.000"),
                CulinaryMenuItem("Dimsum Udang Rambutan", "Rp 11.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            "Penyetan Cak Uban",
            "Kuliner Malam",
            "Rp 12k - 28k",
            "Warung penyetan malam hari dengan sambal pencit segar yang pedas nampol dan pilihan lauk lengkap.",
            "Jl. Raya Keputih No. 12, Surabaya",
            -7.2860,
            112.7990,
            listOf(
                CulinaryMenuItem("Ayam Goreng Sambal Pencit", "Rp 16.000"),
                CulinaryMenuItem("Tahu Tempe Penyet", "Rp 8.000"),
                CulinaryMenuItem("Es Jeruk Segar", "Rp 5.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            "Nasi Bebek Wachid Hasyim",
            "Kuliner Malam",
            "Rp 20k - 35k",
            "Bebek goreng legendaris Surabaya berbalut bumbu hitam gurih khas dengan porsi mengenyangkan.",
            "Jl. Kalijudan / Mulyosari, Surabaya",
            -7.2780,
            112.7885,
            listOf(
                CulinaryMenuItem("Nasi Bebek Bumbu Hitam", "Rp 25.000"),
                CulinaryMenuItem("Es Teh Manis", "Rp 4.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            "The Roots Cafe Workspace",
            "Kafe Nugas",
            "Rp 20k - 50k",
            "Workspace bernuansa asri dengan tanaman hijau di dekat gerbang ITS, sangat nyaman untuk diskusi kelompok.",
            "Jl. Teknik Kimia, Keputih, Surabaya",
            -7.2810,
            112.7930,
            listOf(
                CulinaryMenuItem("Caffe Latte", "Rp 25.000"),
                CulinaryMenuItem("Chicken Katsu Rice Bowl", "Rp 32.000"),
                CulinaryMenuItem("French Fries", "Rp 20.000")
            ),
            isRealtimeOsm = false
        ),
        CulinarySpot(
            "Bundaran ITS",
            "Semua",
            "Gratis",
            "Landmark ikonik kampus ITS yang dikelilingi berbagai spot jajanan dan tempat nongkrong asyik sore hari.",
            "Kawasan Bundaran ITS Sukolilo, Surabaya",
            -7.2815,
            112.7935,
            listOf(
                CulinaryMenuItem("Jajanan Keliling / Cilok", "Rp 5.000"),
                CulinaryMenuItem("Es Dawet / Es Teh", "Rp 5.000")
            ),
            isRealtimeOsm = false
        )
    )
}
