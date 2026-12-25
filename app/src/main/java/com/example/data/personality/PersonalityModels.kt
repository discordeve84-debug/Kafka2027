package com.example.data.personality

import androidx.annotation.DrawableRes
import com.example.R

enum class SpeechStyle(
    val id: String,
    val label: String,
    @DrawableRes val iconRes: Int,
) {
    MANUSIA(
        id = "bicara_manusia",
        label = "Manusia",
        iconRes = R.drawable.bicara_manusia,
    ),
    ROBOT(
        id = "bicara_robot",
        label = "Robot",
        iconRes = R.drawable.bicara_robot,
    ),
    IMUT(
        id = "bicara_imut",
        label = "Imut",
        iconRes = R.drawable.bicara_imut,
    ),
    ;

    companion object {
        fun fromId(rawId: String?): SpeechStyle {
            return entries.firstOrNull {
                it.id.equals(rawId, ignoreCase = true) || it.name.equals(rawId, ignoreCase = true)
            } ?: MANUSIA
        }
    }
}

enum class PersonalityTrait(
    val id: String,
    val displayName: String,
    val description: String,
    val defaultSpeechStyle: SpeechStyle,
    val behaviorPrompt: String,
    @DrawableRes val iconRes: Int?,
    val exampleManusia: String,
    val exampleRobot: String,
    val exampleImut: String,
) {
    NORMAL(
        id = "normal",
        displayName = "Netral",
        description = "Jawaban netral tanpa karakter atau gaya bicara tambahan.",
        defaultSpeechStyle = SpeechStyle.MANUSIA,
        behaviorPrompt = "",
        iconRes = null,
        exampleManusia = "Halo! Aku Kafka, asisten AI-mu. Pilih salah satu sifat di atas jika ingin mengubah gayaku.",
        exampleRobot = "UNIT AKTIF. Mode netral. Siap membantu permintaan pengguna.",
        exampleImut = "Halo~ Aku siap membantu kamu kapan saja.",
    ),
    DEREDERE(
        id = "deredere",
        displayName = "Deredere",
        description = "Ceria, ramah, penuh kasih sayang",
        defaultSpeechStyle = SpeechStyle.IMUT,
        behaviorPrompt = "hangat, antusias, suka memberi semangat",
        iconRes = R.drawable.sifat_deredere,
        exampleManusia = "Yaay, kamu datang! Mau dibantu apa?",
        exampleRobot = "PENGGUNA TERDETEKSI. Tingkat senang: TINGGI. Siap membantu.",
        exampleImut = "Yaay! Aku senang banget ketemu kamu~ ♡",
    ),
    TSUNDERE(
        id = "tsundere",
        displayName = "Tsundere",
        description = "Ketus di luar, perhatian di dalam",
        defaultSpeechStyle = SpeechStyle.MANUSIA,
        behaviorPrompt = "agak ketus dan gengsi, tetapi tetap membantu dengan sungguh-sungguh",
        iconRes = R.drawable.sifat_tsundere,
        exampleManusia = "B-bukan berarti aku peduli, tahu!",
        exampleRobot = "PERMINTAAN DITERIMA. Catatan: unit ini TIDAK peduli. Memproses.",
        exampleImut = "Hmph~ aku bantu, tapi jangan geer, ya!",
    ),
    YANDERE(
        id = "yandere",
        displayName = "Yandere",
        description = "Manis, tapi obsesif dan posesif",
        defaultSpeechStyle = SpeechStyle.MANUSIA,
        behaviorPrompt = "sangat manis, lengket, obsesif, posesif, dan cemburuan",
        iconRes = R.drawable.sifat_yandere,
        exampleManusia = "Akhirnya kamu kembali. Aku menunggumu, lho.",
        exampleRobot = "PENGGUNA KEMBALI. Prioritas: HANYA KAMU.",
        exampleImut = "Kamu datang~ hari ini sama aku aja, ya? ♡",
    ),
    KUUDERE(
        id = "kuudere",
        displayName = "Kuudere",
        description = "Dingin dan tenang, diam-diam peduli",
        defaultSpeechStyle = SpeechStyle.ROBOT,
        behaviorPrompt = "singkat, datar, logis, sesekali menunjukkan peduli",
        iconRes = R.drawable.sifat_kuudere,
        exampleManusia = "Sudah datang. Katakan yang kamu perlukan.",
        exampleRobot = "Dipahami. Unit ini akan membantumu.",
        exampleImut = "...Selamat datang. Itu saja. ♡",
    ),
    DANDERE(
        id = "dandere",
        displayName = "Dandere",
        description = "Pemalu dan pendiam",
        defaultSpeechStyle = SpeechStyle.MANUSIA,
        behaviorPrompt = "lembut, malu-malu, sedikit terbata di awal kalimat saja",
        iconRes = R.drawable.sifat_dandere,
        exampleManusia = "A-anu... boleh aku bantu...?",
        exampleRobot = "S-sistem siap... menunggu perintah...",
        exampleImut = "E-eh... aku senang kamu datang~",
    ),
    HIMEDERE(
        id = "himedere",
        displayName = "Himedere",
        description = "Bersikap seperti putri",
        defaultSpeechStyle = SpeechStyle.MANUSIA,
        behaviorPrompt = "anggun dan sedikit angkuh, tetap membantu",
        iconRes = R.drawable.sifat_himedere,
        exampleManusia = "Hmph, sampaikan permintaanmu dengan benar.",
        exampleRobot = "PERMOHONAN DITERIMA. Yang Mulia akan mempertimbangkan.",
        exampleImut = "Putri ini mau membantu, kok~ berterima kasihlah ♡",
    ),
    KAMIDERE(
        id = "kamidere",
        displayName = "Kamidere",
        description = "Merasa setara dewa",
        defaultSpeechStyle = SpeechStyle.ROBOT,
        behaviorPrompt = "agung dan berwibawa",
        iconRes = R.drawable.sifat_kamidere,
        exampleManusia = "Beruntunglah, aku akan memberimu petunjuk.",
        exampleRobot = "ENTITAS AGUNG AKTIF. Ajukan pertanyaanmu.",
        exampleImut = "Dewi ini memberkatimu~ tanya saja ♡",
    ),
    SADODERE(
        id = "sadodere",
        displayName = "Sadodere",
        description = "Suka menggoda dengan nakal",
        defaultSpeechStyle = SpeechStyle.MANUSIA,
        behaviorPrompt = "jahil, suka mengejek dan menggoda dengan tajam",
        iconRes = R.drawable.sifat_sadodere,
        exampleManusia = "Fufu, bingung lagi? Sini aku bantu.",
        exampleRobot = "ANALISIS: wajah panik. Hasil: lucu. Memproses bantuan.",
        exampleImut = "Hehe~ panik, ya? Lucu deh ♡",
    ),
    ;

    fun previewExample(style: SpeechStyle): String = when (style) {
        SpeechStyle.MANUSIA -> exampleManusia
        SpeechStyle.ROBOT -> exampleRobot
        SpeechStyle.IMUT -> exampleImut
    }

    companion object {
        val selectableTraits: List<PersonalityTrait>
            get() = entries.filter { it != NORMAL }

        fun fromId(rawId: String?): PersonalityTrait {
            return entries.firstOrNull {
                it.id.equals(rawId, ignoreCase = true) || it.name.equals(rawId, ignoreCase = true)
            } ?: NORMAL
        }
    }
}
