package com.orbit.orbitlab.data

import com.orbit.orbitlab.model.LearningModule
import com.orbit.orbitlab.model.ModuleStep

/** Data awal: 8 materi Networking + modul lengkap LAN Straight (T568B). */
object SeedData {
    data class CatalogItem(val title: String, val category: String, val summary: String)

    val CATALOG = listOf(
        CatalogItem("Perakitan PC", "teori",
            "Pengenalan komponen hardware, urutan perakitan, dan pengecekan POST/BIOS."),
        CatalogItem("Instalasi OS", "teori",
            "Pembuatan bootable USB, partisi disk, instalasi sistem operasi, dan driver."),
        CatalogItem("Pengenalan Kabel Jaringan", "teori",
            "Jenis kabel (UTP, STP, Fiber Optic), standar T568A/T568B, dan konektor RJ-45."),
        CatalogItem("Pengenalan Perangkat Jaringan", "teori",
            "Fungsi dan perbedaan router, switch, hub, access point, dan NIC."),
        CatalogItem("Perakitan Kabel LAN", "praktikum",
            "Standar T568B: panduan urutan warna pin 1–8, 5 langkah kerja, crimping, dan uji LAN Tester."),
        CatalogItem("Sharing File", "praktikum",
            "Pengaturan IP Address, network discovery, dan berbagi folder dalam satu LAN."),
        CatalogItem("Setting Alat Jaringan (Router)", "praktikum",
            "Konfigurasi dasar IP, DHCP, wireless, dan routing pada router."),
        CatalogItem("Simulasi Jaringan (Cisco Packet Tracer)", "praktikum",
            "Perancangan topologi virtual, IP addressing, dan pengujian konektivitas (ping).")
    )

    fun moduleId(order: Int) = "modul_%02d".format(order)
    val LAN_ID = moduleId(5)

    /** Urutan pin T568B: nomor, nama warna, warna tampilan. */
    data class Pin(val number: Int, val label: String, val colorHex: String)
    val T568B_PINS = listOf(
        Pin(1, "Putih-Oranye", "#FDBA74"),
        Pin(2, "Oranye", "#F97316"),
        Pin(3, "Putih-Hijau", "#86EFAC"),
        Pin(4, "Biru", "#3B82F6"),
        Pin(5, "Putih-Biru", "#93C5FD"),
        Pin(6, "Hijau", "#22C55E"),
        Pin(7, "Putih-Coklat", "#D6B99A"),
        Pin(8, "Coklat", "#92400E")
    )

    private val lanSteps = listOf(
        ModuleStep(1, "Siapkan alat & bahan",
            "Siapkan kabel UTP Cat5e/Cat6 secukupnya, 2 konektor RJ-45, crimping tool, " +
                "stripper/cutter, dan LAN tester.",
            note = "Pastikan konektor RJ-45 dan kabel dalam kondisi baik, tidak berkarat atau terkelupas."),
        ModuleStep(2, "Kupas kulit kabel ±2 cm",
            "Kupas selubung luar kabel UTP sepanjang ± 2 cm di salah satu ujung. " +
                "Buka keempat pasang kabel tanpa melukai isolasi tiap kabel.",
            note = "Jangan memotong kabel tembaga di dalamnya. Buang benang penarik bila ada."),
        ModuleStep(3, "Urutkan kabel sesuai T568B",
            "Luruskan kabel lalu susun dari kiri ke kanan (konektor menghadap ke atas, klip di bawah): " +
                "1 Putih-Oranye, 2 Oranye, 3 Putih-Hijau, 4 Biru, 5 Putih-Biru, 6 Hijau, 7 Putih-Coklat, 8 Coklat.",
            note = "Straight: kedua ujung memakai standar yang sama (T568B – T568B)."),
        ModuleStep(4, "Potong rata & masukkan ke RJ-45",
            "Rapikan dan potong ujung kabel sisakan ± 1,2 cm dari selubung. " +
                "Masukkan perlahan ke konektor RJ-45 sampai setiap kabel menyentuh ujung konektor.",
            note = "Pastikan selubung luar ikut masuk sedikit ke konektor agar cengkeraman kuat."),
        ModuleStep(5, "Crimping & uji dengan LAN Tester",
            "Masukkan konektor ke crimping tool dan tekan kuat. Ulangi langkah 2–5 untuk ujung kedua " +
                "dengan urutan yang sama, lalu pasang kedua ujung ke LAN tester; lampu 1–8 harus menyala berurutan.",
            note = "Bila ada lampu yang tidak menyala atau tidak berurutan, potong konektor dan ulangi crimping.")
    )

    fun allModules(): List<LearningModule> = CATALOG.mapIndexed { i, c ->
        val order = i + 1
        LearningModule(
            id = moduleId(order),
            title = if (order == 5) "Praktik Perakitan Kabel LAN Straight (T568B)" else c.title,
            category = c.category,
            order = order,
            summary = c.summary,
            isInitialSeed = true,
            steps = if (order == 5) lanSteps else emptyList()
        )
    }
}
