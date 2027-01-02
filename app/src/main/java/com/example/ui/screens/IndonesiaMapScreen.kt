package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccountStatus
import com.example.model.UserAccount
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

private const val SEBARAN_TARGET_TOTAL = 479

// 9 provinces excluded from dummy data so dummy distribution covers exactly 26 provinces (no Papua dummy data).
private val DUMMY_EXCLUDED_PROVINCE_IDS: Set<String> = setOf(
    "papbar", "papua", "papsel",
    "malut", "maluku", "kaltara",
    "babel", "bengkulu", "sulbar"
)

data class RegencySeed(
    val name: String,
    val weight: Int,
    val keywords: List<String> = emptyList()
)

data class IndonesiaProvinceNode(
    val id: String,
    val name: String,
    val zone: String, // "WIB", "WITA", "WIT"
    val nx: Float,    // normalized 0..1 x position across map canvas
    val ny: Float,    // normalized 0..1 y position across map canvas
    val keywords: List<String>,
    val regencies: List<RegencySeed>
)

data class RegencyCountItem(
    val name: String,
    val count: Int,
    val hasRealUser: Boolean = false
)

data class ProvinceDistributionItem(
    val node: IndonesiaProvinceNode,
    val totalCount: Int,
    val regencies: List<RegencyCountItem>,
    val jenjangCounts: Map<String, Int>,
    val hasRealUser: Boolean = false
)

private val INDONESIA_PROVINCE_NODES: List<IndonesiaProvinceNode> = listOf(
    IndonesiaProvinceNode(
        "aceh", "Aceh", "WIB", 0.055f, 0.24f,
        listOf("aceh", "banda aceh", "lhokseumawe", "langsa", "sabang", "pidie", "bireuen", "meulaboh"),
        listOf(
            RegencySeed("Kota Banda Aceh", 5, listOf("banda aceh", "sabang")),
            RegencySeed("Kab. Aceh Besar", 4, listOf("aceh besar", "pidie", "bireuen", "meulaboh", "lhokseumawe", "langsa"))
        )
    ),
    IndonesiaProvinceNode(
        "sumut", "Sumatera Utara", "WIB", 0.105f, 0.34f,
        listOf("medan", "sumut", "sumatera utara", "binjai", "pematang", "deli serdang", "siantar", "tebing tinggi", "asahan", "nias"),
        listOf(
            RegencySeed("Kota Medan", 12, listOf("medan", "binjai", "tebing tinggi")),
            RegencySeed("Kab. Deli Serdang", 7, listOf("deli serdang", "pematang", "siantar", "asahan", "nias"))
        )
    ),
    IndonesiaProvinceNode(
        "sumbar", "Sumatera Barat", "WIB", 0.132f, 0.50f,
        listOf("padang", "sumbar", "sumatera barat", "bukittinggi", "payakumbuh", "solok", "agam", "pariaman"),
        listOf(
            RegencySeed("Kota Padang", 8, listOf("padang", "pariaman", "solok")),
            RegencySeed("Kota Bukittinggi", 5, listOf("bukittinggi", "payakumbuh", "agam"))
        )
    ),
    IndonesiaProvinceNode(
        "riau", "Riau", "WIB", 0.165f, 0.43f,
        listOf("pekanbaru", "riau", "dumai", "kampar", "bengkalis", "rokan", "siak", "indragiri"),
        listOf(
            RegencySeed("Kota Pekanbaru", 8, listOf("pekanbaru", "dumai")),
            RegencySeed("Kab. Kampar", 5, listOf("kampar", "bengkalis", "rokan", "siak", "indragiri"))
        )
    ),
    IndonesiaProvinceNode(
        "kepri", "Kepulauan Riau", "WIB", 0.220f, 0.36f,
        listOf("batam", "tanjungpinang", "kepri", "kepulauan riau", "bintan", "karimun", "natuna"),
        listOf(
            RegencySeed("Kota Batam", 6, listOf("batam", "karimun")),
            RegencySeed("Kota Tanjungpinang", 3, listOf("tanjungpinang", "bintan", "natuna"))
        )
    ),
    IndonesiaProvinceNode(
        "jambi", "Jambi", "WIB", 0.188f, 0.55f,
        listOf("jambi", "sungai penuh", "kerinci", "bungo", "tebo", "merangin", "sarolangun"),
        listOf(
            RegencySeed("Kota Jambi", 5, listOf("jambi")),
            RegencySeed("Kab. Muaro Jambi", 4, listOf("muaro", "sungai penuh", "kerinci", "bungo", "tebo", "merangin", "sarolangun"))
        )
    ),
    IndonesiaProvinceNode(
        "bengkulu", "Bengkulu", "WIB", 0.174f, 0.65f,
        listOf("bengkulu", "rejang", "curup", "mukomuko", "kepahiang"),
        listOf(
            RegencySeed("Kota Bengkulu", 4, listOf("bengkulu")),
            RegencySeed("Kab. Rejang Lebong", 3, listOf("rejang", "curup", "mukomuko", "kepahiang"))
        )
    ),
    IndonesiaProvinceNode(
        "sumsel", "Sumatera Selatan", "WIB", 0.222f, 0.64f,
        listOf("palembang", "sumsel", "sumatera selatan", "lubuklinggau", "prabumulih", "pagar alam", "banyuasin", "ogan", "muara enim", "lahat"),
        listOf(
            RegencySeed("Kota Palembang", 10, listOf("palembang", "prabumulih", "ogan")),
            RegencySeed("Kab. Banyuasin", 5, listOf("banyuasin", "lubuklinggau", "pagar alam", "muara enim", "lahat"))
        )
    ),
    IndonesiaProvinceNode(
        "babel", "Bangka Belitung", "WIB", 0.260f, 0.57f,
        listOf("bangka", "belitung", "pangkalpinang", "babel"),
        listOf(
            RegencySeed("Kota Pangkalpinang", 4, listOf("pangkalpinang")),
            RegencySeed("Kab. Bangka", 3, listOf("bangka", "belitung"))
        )
    ),
    IndonesiaProvinceNode(
        "lampung", "Lampung", "WIB", 0.246f, 0.75f,
        listOf("lampung", "bandar lampung", "metro", "pringsewu", "tanggamus", "pesawaran"),
        listOf(
            RegencySeed("Kota Bandar Lampung", 9, listOf("bandar lampung", "metro")),
            RegencySeed("Kab. Lampung Tengah", 5, listOf("lampung tengah", "pringsewu", "tanggamus", "pesawaran"))
        )
    ),
    IndonesiaProvinceNode(
        "banten", "Banten", "WIB", 0.264f, 0.80f,
        listOf("banten", "serang", "cilegon", "tangerang", "tangsel", "pandeglang", "lebak"),
        listOf(
            RegencySeed("Kota Tangerang Selatan", 8, listOf("tangerang", "tangsel")),
            RegencySeed("Kab. Serang", 5, listOf("serang", "cilegon", "pandeglang", "lebak"))
        )
    ),
    IndonesiaProvinceNode(
        "dki", "DKI Jakarta", "WIB", 0.285f, 0.79f,
        listOf("jakarta", "dki", "menteng", "kebayoran", "cilandak", "senayan"),
        listOf(
            RegencySeed("Kota Jakarta Selatan", 10, listOf("jakarta selatan", "kebayoran", "cilandak", "senayan")),
            RegencySeed("Kota Jakarta Timur", 8, listOf("jakarta timur", "jakarta pusat", "menteng", "jakarta barat", "jakarta utara"))
        )
    ),
    IndonesiaProvinceNode(
        "jabar", "Jawa Barat", "WIB", 0.312f, 0.83f,
        listOf("bandung", "jabar", "jawa barat", "bogor", "depok", "bekasi", "cimahi", "cirebon", "sukabumi", "tasik", "garut", "karawang", "purwakarta", "indramayu", "sumedang", "subang"),
        listOf(
            RegencySeed("Kota Bandung", 16, listOf("bandung", "cimahi", "sumedang")),
            RegencySeed("Kab. Bogor", 12, listOf("bogor", "depok", "sukabumi")),
            RegencySeed("Kota Bekasi", 10, listOf("bekasi", "karawang", "purwakarta", "subang")),
            RegencySeed("Kab. Garut", 7, listOf("garut", "tasik", "cirebon", "indramayu"))
        )
    ),
    IndonesiaProvinceNode(
        "jateng", "Jawa Tengah", "WIB", 0.365f, 0.83f,
        listOf("semarang", "jateng", "jawa tengah", "solo", "surakarta", "magelang", "tegal", "pekalongan", "purwokerto", "banyumas", "klaten", "boyolali", "kudus", "pati", "cilacap", "kebumen"),
        listOf(
            RegencySeed("Kota Semarang", 12, listOf("semarang", "kudus", "pati", "pekalongan")),
            RegencySeed("Kab. Banyumas", 8, listOf("banyumas", "purwokerto", "cilacap", "kebumen", "tegal")),
            RegencySeed("Kota Surakarta", 7, listOf("solo", "surakarta", "boyolali")),
            RegencySeed("Kab. Klaten", 6, listOf("klaten", "magelang"))
        )
    ),
    IndonesiaProvinceNode(
        "diy", "DI Yogyakarta", "WIB", 0.376f, 0.865f,
        listOf("yogyakarta", "jogja", "diy", "sleman", "bantul", "kulon progo", "gunungkidul"),
        listOf(
            RegencySeed("Kota Yogyakarta", 7, listOf("yogyakarta", "jogja")),
            RegencySeed("Kab. Sleman", 7, listOf("sleman", "bantul", "kulon progo", "gunungkidul"))
        )
    ),
    IndonesiaProvinceNode(
        "jatim", "Jawa Timur", "WIB", 0.425f, 0.84f,
        listOf("surabaya", "jatim", "jawa timur", "malang", "sidoarjo", "gresik", "kediri", "jember", "banyuwangi", "blitar", "madiun", "mojokerto", "pasuruan", "probolinggo", "lamongan", "tuban", "bojonegoro"),
        listOf(
            RegencySeed("Kota Surabaya", 14, listOf("surabaya", "gresik", "lamongan", "tuban")),
            RegencySeed("Kab. Malang", 10, listOf("malang", "blitar", "kediri", "madiun")),
            RegencySeed("Kab. Sidoarjo", 8, listOf("sidoarjo", "mojokerto", "pasuruan", "bojonegoro")),
            RegencySeed("Kab. Jember", 6, listOf("jember", "banyuwangi", "probolinggo"))
        )
    ),
    IndonesiaProvinceNode(
        "kalbar", "Kalimantan Barat", "WIB", 0.352f, 0.45f,
        listOf("pontianak", "kalbar", "kalimantan barat", "singkawang", "ketapang", "sambas", "sintang", "mempawah"),
        listOf(
            RegencySeed("Kota Pontianak", 7, listOf("pontianak", "mempawah", "ketapang")),
            RegencySeed("Kab. Sambas", 4, listOf("sambas", "singkawang", "sintang"))
        )
    ),
    IndonesiaProvinceNode(
        "kalteng", "Kalimantan Tengah", "WIB", 0.418f, 0.54f,
        listOf("palangka", "palangkaraya", "kalteng", "kalimantan tengah", "sampit", "kotawaringin", "kapuas", "barito"),
        listOf(
            RegencySeed("Kota Palangka Raya", 5, listOf("palangka", "kapuas")),
            RegencySeed("Kab. Kotawaringin Timur", 4, listOf("kotawaringin", "sampit", "barito"))
        )
    ),
    IndonesiaProvinceNode(
        "kalsel", "Kalimantan Selatan", "WITA", 0.460f, 0.62f,
        listOf("banjarmasin", "banjarbaru", "kalsel", "kalimantan selatan", "martapura", "tabalong", "tanah laut", "hulu sungai"),
        listOf(
            RegencySeed("Kota Banjarmasin", 8, listOf("banjarmasin", "banjarbaru")),
            RegencySeed("Kab. Banjar", 4, listOf("banjar", "martapura", "tabalong", "tanah laut", "hulu sungai"))
        )
    ),
    IndonesiaProvinceNode(
        "kaltim", "Kalimantan Timur", "WITA", 0.486f, 0.46f,
        listOf("samarinda", "balikpapan", "bontang", "kaltim", "kalimantan timur", "kutai", "berau", "paser"),
        listOf(
            RegencySeed("Kota Samarinda", 8, listOf("samarinda", "bontang", "kutai")),
            RegencySeed("Kota Balikpapan", 7, listOf("balikpapan", "berau", "paser"))
        )
    ),
    IndonesiaProvinceNode(
        "kaltara", "Kalimantan Utara", "WITA", 0.492f, 0.31f,
        listOf("tarakan", "tanjung selor", "kaltara", "kalimantan utara", "bulungan", "nunukan", "malinau"),
        listOf(
            RegencySeed("Kota Tarakan", 4, listOf("tarakan", "nunukan")),
            RegencySeed("Kab. Bulungan", 3, listOf("bulungan", "tanjung selor", "malinau"))
        )
    ),
    IndonesiaProvinceNode(
        "bali", "Bali", "WITA", 0.478f, 0.87f,
        listOf("bali", "denpasar", "badung", "gianyar", "tabanan", "buleleng", "singaraja", "klungkung", "karangasem", "jembrana"),
        listOf(
            RegencySeed("Kota Denpasar", 7, listOf("denpasar", "gianyar", "klungkung", "karangasem")),
            RegencySeed("Kab. Badung", 5, listOf("badung", "tabanan", "buleleng", "singaraja", "jembrana"))
        )
    ),
    IndonesiaProvinceNode(
        "ntb", "Nusa Tenggara Barat", "WITA", 0.526f, 0.875f,
        listOf("mataram", "lombok", "ntb", "sumbawa", "bima", "dompu", "nusa tenggara barat"),
        listOf(
            RegencySeed("Kota Mataram", 7, listOf("mataram", "sumbawa", "bima", "dompu")),
            RegencySeed("Kab. Lombok Tengah", 5, listOf("lombok"))
        )
    ),
    IndonesiaProvinceNode(
        "ntt", "Nusa Tenggara Timur", "WITA", 0.598f, 0.89f,
        listOf("kupang", "flores", "ntt", "ende", "maumere", "sumba", "timor", "labuan bajo", "alor", "manggarai", "sikka"),
        listOf(
            RegencySeed("Kota Kupang", 6, listOf("kupang", "timor", "alor", "sumba")),
            RegencySeed("Kab. Manggarai", 4, listOf("manggarai", "labuan bajo", "flores", "ende", "maumere", "sikka"))
        )
    ),
    IndonesiaProvinceNode(
        "sulteng", "Sulawesi Tengah", "WITA", 0.578f, 0.50f,
        listOf("biau", "buol", "palu", "sulteng", "sulawesi tengah", "poso", "luwuk", "banggai", "tolitoli", "toli-toli", "donggala", "parigi", "sigi", "morowali", "ampana", "touna"),
        listOf(
            RegencySeed("Kab. Buol", 8, listOf("biau", "buol")),
            RegencySeed("Kota Palu", 7, listOf("palu", "donggala", "sigi", "parigi")),
            RegencySeed("Kab. Banggai", 5, listOf("luwuk", "banggai", "morowali", "poso", "ampana", "touna")),
            RegencySeed("Kab. Tolitoli", 4, listOf("tolitoli", "toli-toli"))
        )
    ),
    IndonesiaProvinceNode(
        "sulut", "Sulawesi Utara", "WITA", 0.640f, 0.37f,
        listOf("manado", "sulut", "sulawesi utara", "bitung", "tomohon", "minahasa", "kotamobagu", "sangihe", "talaud", "bolaang"),
        listOf(
            RegencySeed("Kota Manado", 7, listOf("manado", "bitung", "tomohon")),
            RegencySeed("Kab. Minahasa", 4, listOf("minahasa", "kotamobagu", "sangihe", "talaud", "bolaang"))
        )
    ),
    IndonesiaProvinceNode(
        "gorontalo", "Gorontalo", "WITA", 0.608f, 0.41f,
        listOf("gorontalo", "limboto", "boalemo", "pohuwato", "bone bolango"),
        listOf(
            RegencySeed("Kota Gorontalo", 6, listOf("kota gorontalo", "bone bolango")),
            RegencySeed("Kab. Gorontalo", 4, listOf("limboto", "boalemo", "pohuwato", "gorontalo"))
        )
    ),
    IndonesiaProvinceNode(
        "sulbar", "Sulawesi Barat", "WITA", 0.548f, 0.58f,
        listOf("mamuju", "sulbar", "sulawesi barat", "majene", "polewali", "polman", "mamasa"),
        listOf(
            RegencySeed("Kab. Mamuju", 4, listOf("mamuju", "mamasa")),
            RegencySeed("Kab. Polewali Mandar", 3, listOf("polewali", "polman", "majene"))
        )
    ),
    IndonesiaProvinceNode(
        "sulsel", "Sulawesi Selatan", "WITA", 0.562f, 0.68f,
        listOf("makassar", "sulsel", "sulawesi selatan", "parepare", "palopo", "gowa", "maros", "bone", "bulukumba", "toraja", "wajo", "pinrang", "sidrap", "sinjai"),
        listOf(
            RegencySeed("Kota Makassar", 10, listOf("makassar", "maros", "parepare")),
            RegencySeed("Kab. Gowa", 5, listOf("gowa", "bulukumba", "sinjai")),
            RegencySeed("Kab. Bone", 5, listOf("bone", "palopo", "toraja", "wajo", "pinrang", "sidrap"))
        )
    ),
    IndonesiaProvinceNode(
        "sultra", "Sulawesi Tenggara", "WITA", 0.618f, 0.66f,
        listOf("kendari", "sultra", "sulawesi tenggara", "baubau", "kolaka", "konawe", "muna", "wakatobi", "buton"),
        listOf(
            RegencySeed("Kota Kendari", 6, listOf("kendari", "baubau", "buton")),
            RegencySeed("Kab. Konawe", 4, listOf("konawe", "kolaka", "muna", "wakatobi"))
        )
    ),
    IndonesiaProvinceNode(
        "malut", "Maluku Utara", "WIT", 0.715f, 0.40f,
        listOf("ternate", "tidore", "malut", "maluku utara", "halmahera", "morotai", "sofifi"),
        listOf(
            RegencySeed("Kota Ternate", 4, listOf("ternate", "morotai")),
            RegencySeed("Kota Tidore Kepulauan", 2, listOf("tidore", "halmahera", "sofifi"))
        )
    ),
    IndonesiaProvinceNode(
        "maluku", "Maluku", "WIT", 0.728f, 0.61f,
        listOf("ambon", "maluku", "seram", "tual", "buru", "masohi", "banda"),
        listOf(
            RegencySeed("Kota Ambon", 5, listOf("ambon", "tual", "banda")),
            RegencySeed("Kab. Maluku Tengah", 3, listOf("maluku tengah", "masohi", "seram", "buru"))
        )
    ),
    IndonesiaProvinceNode(
        "papbar", "Papua Barat", "WIT", 0.808f, 0.50f,
        listOf("sorong", "manokwari", "papua barat", "fakfak", "raja ampat", "kaimana", "bintuni"),
        listOf(
            RegencySeed("Kota Sorong", 4, listOf("sorong", "raja ampat", "fakfak")),
            RegencySeed("Kab. Manokwari", 3, listOf("manokwari", "kaimana", "bintuni"))
        )
    ),
    IndonesiaProvinceNode(
        "papua", "Papua", "WIT", 0.905f, 0.58f,
        listOf("jayapura", "papua", "biak", "timika", "mimika", "nabire", "wamena", "jayawijaya", "sentani"),
        listOf(
            RegencySeed("Kota Jayapura", 5, listOf("jayapura", "sentani", "biak")),
            RegencySeed("Kab. Mimika", 4, listOf("timika", "mimika", "nabire", "wamena", "jayawijaya"))
        )
    ),
    IndonesiaProvinceNode(
        "papsel", "Papua Selatan", "WIT", 0.922f, 0.74f,
        listOf("merauke", "papua selatan", "boven digoel", "mappi", "asmat"),
        listOf(
            RegencySeed("Kab. Merauke", 3, listOf("merauke", "boven digoel", "mappi", "asmat"))
        )
    )
)

private val FALLBACK_INDONESIA_NODE = IndonesiaProvinceNode(
    id = "sulteng",
    name = "Sulawesi Tengah",
    zone = "WITA",
    nx = 0.578f,
    ny = 0.50f,
    keywords = emptyList(),
    regencies = listOf(RegencySeed("Kab. Buol", 1))
)

private fun resolveProvinceAndRegency(user: UserAccount): Pair<IndonesiaProvinceNode, String> {
    val haystack = "${user.schoolName} ${user.email}".lowercase()
    val node = INDONESIA_PROVINCE_NODES.firstOrNull { p ->
        p.keywords.any { kw -> haystack.contains(kw) }
    } ?: FALLBACK_INDONESIA_NODE
    val regency = node.regencies.firstOrNull { r ->
        r.keywords.any { kw -> haystack.contains(kw) }
    }?.name ?: node.regencies.first().name
    return node to regency
}

private data class DummySlot(
    val node: IndonesiaProvinceNode,
    val regencyName: String,
    val weight: Int
)

private fun buildDistributionWithDummyTotal(
    realUsers: List<UserAccount>,
    targetTotal: Int = SEBARAN_TARGET_TOTAL
): List<ProvinceDistributionItem> {
    val regencyMapByProv = mutableMapOf<String, MutableMap<String, Int>>()
    val realRegenciesByProv = mutableMapOf<String, MutableSet<String>>()
    val realProvIds = mutableSetOf<String>()
    val jenjangMapByProv = mutableMapOf<String, MutableMap<String, Int>>()
    val nodeById = INDONESIA_PROVINCE_NODES.associateBy { it.id }

    // 1. Seed real registered accounts mapped strictly to Province + Kabupaten/Kota (NO school names)
    realUsers.forEach { user ->
        val (node, regencyName) = resolveProvinceAndRegency(user)
        realProvIds.add(node.id)
        realRegenciesByProv.getOrPut(node.id) { mutableSetOf() }.add(regencyName)
        val rMap = regencyMapByProv.getOrPut(node.id) { mutableMapOf() }
        rMap[regencyName] = (rMap[regencyName] ?: 0) + 1
        val jMap = jenjangMapByProv.getOrPut(node.id) { mutableMapOf() }
        val jCode = user.jenjang.code
        jMap[jCode] = (jMap[jCode] ?: 0) + 1
    }

    // 2. Allocate in-memory dummy distribution across exactly 26 provinces (no Papua) so total == 479
    val remaining = max(0, targetTotal - realUsers.size)
    if (remaining > 0) {
        val dummyNodes = INDONESIA_PROVINCE_NODES.filter { it.id !in DUMMY_EXCLUDED_PROVINCE_IDS }
        val slots = dummyNodes.flatMap { node ->
            node.regencies.map { r -> DummySlot(node, r.name, r.weight) }
        }
        val totalWeight = slots.sumOf { it.weight }.coerceAtLeast(1)
        val allocations = slots.mapIndexed { idx, slot ->
            val exact = remaining.toDouble() * slot.weight.toDouble() / totalWeight.toDouble()
            val base = floor(exact).toInt()
            Triple(idx, base, exact - base)
        }.toMutableList()
        val leftover = remaining - allocations.sumOf { it.second }
        if (leftover > 0) {
            allocations
                .sortedByDescending { it.third }
                .take(leftover)
                .forEach { top ->
                    allocations[top.first] = Triple(top.first, top.second + 1, top.third)
                }
        }
        allocations.forEach { (idx, addCount, _) ->
            if (addCount <= 0) return@forEach
            val slot = slots[idx]
            val rMap = regencyMapByProv.getOrPut(slot.node.id) { mutableMapOf() }
            rMap[slot.regencyName] = (rMap[slot.regencyName] ?: 0) + addCount
            // Realistic aggregate SD/SMP/SMA/SMK split for display
            val jMap = jenjangMapByProv.getOrPut(slot.node.id) { mutableMapOf() }
            val sd = (addCount * 42) / 100
            val smp = (addCount * 30) / 100
            val sma = (addCount * 18) / 100
            val smk = addCount - sd - smp - sma
            if (sd > 0) jMap["SD"] = (jMap["SD"] ?: 0) + sd
            if (smp > 0) jMap["SMP"] = (jMap["SMP"] ?: 0) + smp
            if (sma > 0) jMap["SMA"] = (jMap["SMA"] ?: 0) + sma
            if (smk > 0) jMap["SMK"] = (jMap["SMK"] ?: 0) + smk
        }
    }

    return regencyMapByProv.mapNotNull { (provId, rMap) ->
        val node = nodeById[provId] ?: return@mapNotNull null
        val realRegSet = realRegenciesByProv[provId].orEmpty()
        val regencies = rMap.entries
            .map { RegencyCountItem(it.key, it.value, hasRealUser = it.key in realRegSet) }
            .sortedWith(compareByDescending<RegencyCountItem> { it.hasRealUser }.thenByDescending { it.count })
        val totalCount = regencies.sumOf { it.count }
        if (totalCount <= 0) return@mapNotNull null
        ProvinceDistributionItem(
            node = node,
            totalCount = totalCount,
            regencies = regencies,
            jenjangCounts = jenjangMapByProv[provId]?.toMap().orEmpty(),
            hasRealUser = provId in realProvIds
        )
    }.sortedWith(compareByDescending<ProvinceDistributionItem> { it.hasRealUser }.thenByDescending { it.totalCount })
}

@Composable
fun IndonesiaMapScreen(
    currentUser: UserAccount,
    allUsers: List<UserAccount>,
    @Suppress("UNUSED_PARAMETER") isAdmin: Boolean,
    isSyncing: Boolean,
    onRefresh: () -> Unit,
    quickActionsMenu: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val realUsers = remember(currentUser, allUsers) {
        val merged = (allUsers + currentUser)
            .distinctBy { it.id }
            .filter { it.status == AccountStatus.APPROVED || it.id == currentUser.id }
        merged.ifEmpty { listOf(currentUser) }
    }

    val distribution = remember(realUsers) {
        buildDistributionWithDummyTotal(realUsers, SEBARAN_TARGET_TOTAL)
    }

    val totalUsersCount = remember(distribution) { distribution.sumOf { it.totalCount } }
    val totalProvincesCount = distribution.size
    val totalRegenciesCount = remember(distribution) { distribution.sumOf { it.regencies.size } }

    // Start unselected so the province detail card appears ONLY after tapping a pin on the map
    var selectedProvinceId by remember { mutableStateOf<String?>(null) }
    val selectedItem = distribution.firstOrNull { it.node.id == selectedProvinceId }

    // Expanding shockwave animation triggered on every pin tap
    val shockwave = remember { Animatable(1f) }
    LaunchedEffect(selectedProvinceId) {
        if (selectedProvinceId != null) {
            shockwave.snapTo(0f)
            shockwave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "indonesia_map_anim")
    val radarT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep"
    )
    val pulseT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pin_pulse"
    )
    val cometT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arc_comet"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("indonesia_map_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header — wraps cleanly so the title never clips on narrow screens
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(VioletBright, VioletPrimary, VioletDeep))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = "Sebaran Pengguna Indonesia",
                        tint = GoldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Peta Sebaran Indonesia",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.5.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2
                    )
                    Text(
                        text = "Sebaran kab./kota & provinsi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.4.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    SoftIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Muat Ulang Data Peta",
                        onClick = onRefresh,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("indonesia_map_refresh_button")
                    )
                }
                quickActionsMenu?.invoke()
            }
        }

        // Animated Indonesia Archipelago Map Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0F082A),
                                Color(0xFF241059),
                                Color(0xFF141E54)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                GoldAccent.copy(alpha = 0.70f),
                                VioletBright.copy(alpha = 0.50f),
                                Color(0xFF38BDF8).copy(alpha = 0.55f)
                            )
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .padding(12.dp)
                    .testTag("indonesia_map_canvas_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Top badge row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E))
                                )
                                Text(
                                    text = "Sebaran • $totalUsersCount Pengguna",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                        Text(
                            text = "WIB • WITA • WIT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = GoldAccent.copy(alpha = 0.92f)
                        )
                    }

                    // Interactive Animated Map Canvas + floating callout overlay
                    val activeMapItems = distribution
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.92f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0A0620).copy(alpha = 0.45f))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeMapItems) {
                                    detectTapGestures { tapOffset ->
                                        val w = size.width.toFloat()
                                        val h = size.height.toFloat()
                                        var closest: ProvinceDistributionItem? = null
                                        var bestDist = 46.dp.toPx()
                                        for (item in activeMapItems) {
                                            val px = item.node.nx * w
                                            val py = item.node.ny * h
                                            val d = hypot(tapOffset.x - px, tapOffset.y - py)
                                            if (d < bestDist) {
                                                bestDist = d
                                                closest = item
                                            }
                                        }
                                        selectedProvinceId = closest?.node?.id
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height

                            // Ocean graticule grid
                            for (i in 1..5) {
                                val gx = w * (i / 6f)
                                drawLine(
                                    color = Color.White.copy(alpha = 0.06f),
                                    start = Offset(gx, 0f),
                                    end = Offset(gx, h),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                                )
                            }
                            for (j in 1..3) {
                                val gy = h * (j / 4f)
                                drawLine(
                                    color = Color.White.copy(alpha = 0.06f),
                                    start = Offset(0f, gy),
                                    end = Offset(w, gy),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                                )
                            }

                            // Subtle WIB / WITA / WIT timezone meridian dividers
                            listOf(0.445f, 0.680f).forEach { mx ->
                                drawLine(
                                    color = Color(0xFF38BDF8).copy(alpha = 0.24f),
                                    start = Offset(mx * w, 0f),
                                    end = Offset(mx * w, h),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
                                )
                            }

                            // Twinkling deep-space ocean particles
                            MAP_STAR_POINTS.forEachIndexed { i, (sx, sy) ->
                                val twinkle = 0.22f + 0.58f * ((sin((radarT * 2f + i * 0.41f) * 2f * PI.toFloat()) + 1f) / 2f)
                                drawCircle(
                                    color = (if (i % 3 == 0) GoldAccent else Color(0xFF7DD3FC)).copy(alpha = twinkle),
                                    radius = if (i % 4 == 0) 1.8.dp.toPx() else 1.2.dp.toPx(),
                                    center = Offset(sx * w, sy * h)
                                )
                            }

                            // Dual sweeping aurora radar beam + crisp laser leading edge
                            val sweepX = (-0.18f + radarT * 1.36f) * w
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFF38BDF8).copy(alpha = 0.10f),
                                        VioletBright.copy(alpha = 0.15f),
                                        GoldAccent.copy(alpha = 0.16f),
                                        Color.Transparent
                                    ),
                                    startX = sweepX - w * 0.16f,
                                    endX = sweepX + w * 0.04f
                                ),
                                topLeft = Offset.Zero,
                                size = Size(w, h)
                            )
                            drawLine(
                                color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                                start = Offset(sweepX, 0f),
                                end = Offset(sweepX, h),
                                strokeWidth = 1.2.dp.toPx()
                            )

                            // Indonesia Archipelago islands with subtle breathing aura
                            drawIndonesiaIslands(w, h)

                            // Dynamic constellation arcs + travelling comet orbs from selected pin (or top hub)
                            val hub = selectedItem ?: activeMapItems.firstOrNull()
                            if (hub != null && activeMapItems.size >= 2) {
                                val start = Offset(hub.node.nx * w, hub.node.ny * h)
                                val arcTargets = activeMapItems
                                    .filter { it.node.id != hub.node.id }
                                    .take(10)
                                arcTargets.forEachIndexed { idx, dest ->
                                    val end = Offset(dest.node.nx * w, dest.node.ny * h)
                                    val ctrl = Offset(
                                        (start.x + end.x) / 2f,
                                        minOf(start.y, end.y) - (16.dp.toPx() + (idx % 3) * 8.dp.toPx())
                                    )
                                    val arcPath = Path().apply {
                                        moveTo(start.x, start.y)
                                        quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
                                    }
                                    val arcColor = if (hub.hasRealUser) Color(0xFF4ADE80) else GoldAccent
                                    drawPath(
                                        path = arcPath,
                                        color = arcColor.copy(alpha = 0.42f),
                                        style = Stroke(
                                            width = 1.3.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            pathEffect = PathEffect.dashPathEffect(
                                                floatArrayOf(9f, 8f),
                                                -(radarT * 130f)
                                            )
                                        )
                                    )

                                    // Glowing comet orb riding along the quadratic Bezier curve
                                    val ct = (cometT + idx * 0.19f) % 1f
                                    val inv = 1f - ct
                                    val cx = inv * inv * start.x + 2f * inv * ct * ctrl.x + ct * ct * end.x
                                    val cy = inv * inv * start.y + 2f * inv * ct * ctrl.y + ct * ct * end.y
                                    val orbCenter = Offset(cx, cy)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color.White, arcColor.copy(alpha = 0.7f), Color.Transparent),
                                            center = orbCenter,
                                            radius = 6.dp.toPx()
                                        ),
                                        radius = 6.dp.toPx(),
                                        center = orbCenter
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 1.9.dp.toPx(),
                                        center = orbCenter
                                    )
                                }
                            }

                            // Expanding shockwave ring on tap
                            if (selectedItem != null && shockwave.value < 1f) {
                                val sc = Offset(selectedItem.node.nx * w, selectedItem.node.ny * h)
                                val swColor = if (selectedItem.hasRealUser) Color(0xFF22C55E) else GoldAccent
                                val swR = 6.dp.toPx() + shockwave.value * 44.dp.toPx()
                                drawCircle(
                                    color = swColor.copy(alpha = (1f - shockwave.value) * 0.85f),
                                    radius = swR,
                                    center = sc,
                                    style = Stroke(width = (1f - shockwave.value) * 3.dp.toPx() + 0.8.dp.toPx())
                                )
                            }

                            // Glowing animated beacon pins: GREEN for real active accounts, Sky/Violet for others
                            activeMapItems.forEachIndexed { idx, item ->
                                val c = Offset(item.node.nx * w, item.node.ny * h)
                                val isSelected = item.node.id == selectedItem?.node?.id
                                val isReal = item.hasRealUser
                                val realGreen = Color(0xFF22C55E)
                                val dummySky = Color(0xFF60A5FA)
                                val beaconColor = if (isReal) realGreen else if (isSelected) GoldAccent else dummySky
                                val phase = (pulseT + idx * 0.17f) % 1f
                                val ringRadius = (if (isSelected || isReal) 9.dp.toPx() else 5.5.dp.toPx()) + phase * (if (isSelected || isReal) 16.dp.toPx() else 10.dp.toPx())
                                val ringAlpha = (1f - phase) * (if (isSelected || isReal) 0.88f else 0.45f)

                                if (isSelected || isReal || idx < 12) {
                                    drawCircle(
                                        color = beaconColor.copy(alpha = ringAlpha),
                                        radius = ringRadius,
                                        center = c,
                                        style = Stroke(width = if (isSelected || isReal) 2.2.dp.toPx() else 1.25.dp.toPx())
                                    )
                                }
                                val glowR = if (isSelected || isReal) 17.dp.toPx() else 9.5.dp.toPx()
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            beaconColor.copy(alpha = if (isSelected || isReal) 0.78f else 0.46f),
                                            Color.Transparent
                                        ),
                                        center = c,
                                        radius = glowR
                                    ),
                                    radius = glowR,
                                    center = c
                                )
                                if (isSelected) {
                                    drawCircle(
                                        color = GoldAccent,
                                        radius = 7.8.dp.toPx(),
                                        center = c,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                                drawCircle(
                                    color = Color.White,
                                    radius = if (isSelected || isReal) 5.8.dp.toPx() else 3.9.dp.toPx(),
                                    center = c
                                )
                                drawCircle(
                                    color = if (isReal) realGreen else if (isSelected) GoldAccent else VioletBright,
                                    radius = if (isSelected || isReal) 3.8.dp.toPx() else 2.5.dp.toPx(),
                                    center = c
                                )
                            }
                        }

                        // Subtle floating pill callout inside map when a pin is tapped
                        androidx.compose.animation.AnimatedVisibility(
                            visible = selectedItem != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            selectedItem?.let { sel ->
                                Surface(
                                    color = Color(0xFF140B33).copy(alpha = 0.86f),
                                    shape = RoundedCornerShape(50),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (sel.hasRealUser) Color(0xFF22C55E).copy(alpha = 0.75f) else GoldAccent.copy(alpha = 0.7f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (sel.hasRealUser) Color(0xFF22C55E) else GoldAccent)
                                        )
                                        Text(
                                            text = "${sel.node.name} • ${sel.totalCount} pengguna",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E))
                                )
                                Text(
                                    text = "Akun Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF60A5FA))
                                )
                                Text(
                                    text = "Sebaran Provinsi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Text(
                            text = "Ketuk titik",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldAccent
                        )
                    }
                }
            }
        }

        // Summary Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MapStatPillCard(
                    icon = Icons.Rounded.Groups,
                    value = "$totalUsersCount",
                    label = "Pengguna",
                    accent = VioletPrimary,
                    modifier = Modifier.weight(1f)
                )
                MapStatPillCard(
                    icon = Icons.Rounded.LocationOn,
                    value = "$totalProvincesCount",
                    label = "Provinsi",
                    accent = StatusSuccessFg,
                    modifier = Modifier.weight(1f)
                )
                MapStatPillCard(
                    icon = Icons.Rounded.LocationCity,
                    value = "$totalRegenciesCount",
                    label = "Kab./Kota",
                    accent = GoldAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Tap-to-reveal prompt OR selected province detail card (chips, list & footer note removed)
        item {
            AnimatedVisibility(
                visible = selectedItem == null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SoftCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_tap_hint_card"),
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Ketuk titik lokasi bercahaya di peta untuk melihat daftar kabupaten/kota dan provinsi.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedItem != null,
                enter = fadeIn(tween(240)) + expandVertically(tween(280)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(220))
            ) {
                selectedItem?.let { sel ->
                    SoftCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("selected_province_detail_card"),
                        contentPadding = 16.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (sel.hasRealUser) {
                                                Brush.linearGradient(listOf(Color(0xFF16A34A), Color(0xFF22C55E)))
                                            } else {
                                                Brush.linearGradient(listOf(VioletPrimary, GoldAccent))
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apartment,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Provinsi ${sel.node.name}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Zona ${sel.node.zone} • ${sel.totalCount} pengguna • ${sel.regencies.size} kab./kota",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { selectedProvinceId = null },
                                    modifier = Modifier.testTag("close_province_detail_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Tutup detail provinsi",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (sel.jenjangCounts.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    sel.jenjangCounts.forEach { (jenjang, count) ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = "$jenjang: $count",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Sebaran Kabupaten / Kota",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                sel.regencies.forEach { reg ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationCity,
                                                contentDescription = null,
                                                tint = if (reg.hasRealUser) Color(0xFF22C55E) else GoldAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = reg.name,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (reg.hasRealUser) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF22C55E))
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${reg.count} pengguna",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private val MAP_STAR_POINTS: List<Pair<Float, Float>> = listOf(
    0.06f to 0.10f, 0.14f to 0.16f, 0.28f to 0.12f, 0.37f to 0.18f,
    0.53f to 0.11f, 0.61f to 0.14f, 0.74f to 0.13f, 0.87f to 0.15f,
    0.94f to 0.22f, 0.08f to 0.72f, 0.15f to 0.84f, 0.31f to 0.64f,
    0.66f to 0.78f, 0.79f to 0.82f, 0.88f to 0.86f, 0.50f to 0.76f,
    0.22f to 0.22f, 0.72f to 0.26f, 0.44f to 0.09f, 0.82f to 0.09f
)

@Composable
private fun MapStatPillCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    SoftCard(
        modifier = modifier,
        contentPadding = 12.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun DrawScope.drawIndonesiaIslands(w: Float, h: Float) {
    val islandFill = Brush.linearGradient(
        colors = listOf(
            Color(0xFF4F46E5).copy(alpha = 0.56f),
            Color(0xFF7C3AED).copy(alpha = 0.52f),
            Color(0xFF0EA5E9).copy(alpha = 0.45f)
        )
    )
    val islandStroke = Color(0xFFA5B4FC).copy(alpha = 0.65f)
    val stroke = Stroke(width = 1.3.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)

    fun drawPoly(points: List<Pair<Float, Float>>) {
        val path = Path().apply {
            moveTo(points.first().first * w, points.first().second * h)
            for (i in 1 until points.size) {
                lineTo(points[i].first * w, points[i].second * h)
            }
            close()
        }
        drawPath(path = path, brush = islandFill)
        drawPath(path = path, color = islandStroke, style = stroke)
    }

    // Sumatra
    drawPoly(
        listOf(
            0.03f to 0.21f, 0.08f to 0.24f, 0.14f to 0.35f, 0.20f to 0.47f,
            0.25f to 0.60f, 0.27f to 0.74f, 0.24f to 0.77f, 0.19f to 0.68f,
            0.13f to 0.55f, 0.07f to 0.38f, 0.02f to 0.25f
        )
    )
    // Bangka Belitung
    drawPoly(listOf(0.245f to 0.54f, 0.275f to 0.55f, 0.28f to 0.60f, 0.25f to 0.59f))
    // Java & Madura
    drawPoly(
        listOf(
            0.255f to 0.79f, 0.31f to 0.78f, 0.38f to 0.80f, 0.45f to 0.82f,
            0.46f to 0.86f, 0.40f to 0.87f, 0.33f to 0.86f, 0.26f to 0.83f
        )
    )
    // Bali
    drawPoly(listOf(0.468f to 0.845f, 0.494f to 0.855f, 0.492f to 0.885f, 0.468f to 0.88f))
    // NTB (Lombok & Sumbawa)
    drawPoly(listOf(0.502f to 0.855f, 0.548f to 0.86f, 0.552f to 0.89f, 0.504f to 0.885f))
    // NTT (Flores, Sumba, Timor)
    drawPoly(listOf(0.562f to 0.865f, 0.625f to 0.875f, 0.635f to 0.905f, 0.566f to 0.90f))
    drawPoly(listOf(0.602f to 0.91f, 0.638f to 0.91f, 0.642f to 0.935f, 0.605f to 0.93f))
    // Kalimantan
    drawPoly(
        listOf(
            0.34f to 0.43f, 0.39f to 0.36f, 0.46f to 0.26f, 0.51f to 0.30f,
            0.52f to 0.40f, 0.50f to 0.52f, 0.47f to 0.64f, 0.41f to 0.62f,
            0.36f to 0.58f, 0.33f to 0.49f
        )
    )
    // Sulawesi (iconic K-shape)
    drawPoly(
        listOf(
            0.56f to 0.45f, 0.61f to 0.40f, 0.66f to 0.35f, 0.67f to 0.39f,
            0.61f to 0.45f, 0.58f to 0.50f, 0.63f to 0.53f, 0.61f to 0.57f,
            0.58f to 0.56f, 0.60f to 0.62f, 0.64f to 0.67f, 0.61f to 0.70f,
            0.57f to 0.62f, 0.56f to 0.70f, 0.53f to 0.68f, 0.54f to 0.56f,
            0.55f to 0.48f
        )
    )
    // Maluku Utara (Halmahera)
    drawPoly(listOf(0.70f to 0.34f, 0.735f to 0.36f, 0.735f to 0.45f, 0.705f to 0.43f))
    // Maluku (Seram / Buru)
    drawPoly(listOf(0.69f to 0.57f, 0.755f to 0.58f, 0.76f to 0.64f, 0.695f to 0.63f))
    // Papua (Kepala Burung + Main body)
    drawPoly(
        listOf(
            0.78f to 0.46f, 0.83f to 0.44f, 0.86f to 0.49f, 0.90f to 0.49f,
            0.96f to 0.53f, 0.965f to 0.76f, 0.92f to 0.78f, 0.88f to 0.68f,
            0.84f to 0.60f, 0.80f to 0.56f, 0.775f to 0.52f
        )
    )
}
