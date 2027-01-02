import { esc } from "./helpers.js";

/* ==========================================================================
   PETA SEBARAN INDONESIA — Kabupaten/Kota & Provinsi Only (No School Names)
   - Animated SVG archipelago map with sweeping aurora radar & pulsing beacons
   - Includes in-memory simulation distribution so total displayed = 479 users
     strictly within this map view (other screens & database remain 100% real).
   ========================================================================== */

const SEBARAN_TARGET_TOTAL = 479;

// 9 provinces excluded from dummy data so dummy distribution covers exactly 26 provinces (no Papua dummy data).
const DUMMY_EXCLUDED_PROVINCE_IDS = new Set([
  "papbar", "papua", "papsel",
  "malut", "maluku", "kaltara",
  "babel", "bengkulu", "sulbar"
]);

const INDONESIA_PROVINCE_NODES = [
  {
    id: "aceh", name: "Aceh", zone: "WIB", x: 55, y: 120,
    kw: ["aceh", "banda aceh", "lhokseumawe", "langsa", "sabang", "pidie", "bireuen", "meulaboh"],
    regencies: [
      { name: "Kota Banda Aceh", weight: 5, kw: ["banda aceh", "sabang"] },
      { name: "Kab. Aceh Besar", weight: 4, kw: ["aceh besar", "pidie", "bireuen", "meulaboh", "lhokseumawe", "langsa"] }
    ]
  },
  {
    id: "sumut", name: "Sumatera Utara", zone: "WIB", x: 105, y: 170,
    kw: ["medan", "sumut", "sumatera utara", "binjai", "pematang", "deli serdang", "siantar", "tebing tinggi", "asahan", "nias"],
    regencies: [
      { name: "Kota Medan", weight: 12, kw: ["medan", "binjai", "tebing tinggi"] },
      { name: "Kab. Deli Serdang", weight: 7, kw: ["deli serdang", "pematang", "siantar", "asahan", "nias"] }
    ]
  },
  {
    id: "sumbar", name: "Sumatera Barat", zone: "WIB", x: 132, y: 250,
    kw: ["padang", "sumbar", "sumatera barat", "bukittinggi", "payakumbuh", "solok", "agam", "pariaman"],
    regencies: [
      { name: "Kota Padang", weight: 8, kw: ["padang", "pariaman", "solok"] },
      { name: "Kota Bukittinggi", weight: 5, kw: ["bukittinggi", "payakumbuh", "agam"] }
    ]
  },
  {
    id: "riau", name: "Riau", zone: "WIB", x: 165, y: 215,
    kw: ["pekanbaru", "riau", "dumai", "kampar", "bengkalis", "rokan", "siak", "indragiri"],
    regencies: [
      { name: "Kota Pekanbaru", weight: 8, kw: ["pekanbaru", "dumai"] },
      { name: "Kab. Kampar", weight: 5, kw: ["kampar", "bengkalis", "rokan", "siak", "indragiri"] }
    ]
  },
  {
    id: "kepri", name: "Kepulauan Riau", zone: "WIB", x: 220, y: 180,
    kw: ["batam", "tanjungpinang", "kepri", "kepulauan riau", "bintan", "karimun", "natuna"],
    regencies: [
      { name: "Kota Batam", weight: 6, kw: ["batam", "karimun"] },
      { name: "Kota Tanjungpinang", weight: 3, kw: ["tanjungpinang", "bintan", "natuna"] }
    ]
  },
  {
    id: "jambi", name: "Jambi", zone: "WIB", x: 188, y: 275,
    kw: ["jambi", "sungai penuh", "kerinci", "bungo", "tebo", "merangin", "sarolangun"],
    regencies: [
      { name: "Kota Jambi", weight: 5, kw: ["jambi"] },
      { name: "Kab. Muaro Jambi", weight: 4, kw: ["muaro", "sungai penuh", "kerinci", "bungo", "tebo", "merangin", "sarolangun"] }
    ]
  },
  {
    id: "bengkulu", name: "Bengkulu", zone: "WIB", x: 174, y: 325,
    kw: ["bengkulu", "rejang", "curup", "mukomuko", "kepahiang"],
    regencies: [
      { name: "Kota Bengkulu", weight: 4, kw: ["bengkulu"] },
      { name: "Kab. Rejang Lebong", weight: 3, kw: ["rejang", "curup", "mukomuko", "kepahiang"] }
    ]
  },
  {
    id: "sumsel", name: "Sumatera Selatan", zone: "WIB", x: 222, y: 320,
    kw: ["palembang", "sumsel", "sumatera selatan", "lubuklinggau", "prabumulih", "pagar alam", "banyuasin", "ogan", "muara enim", "lahat"],
    regencies: [
      { name: "Kota Palembang", weight: 10, kw: ["palembang", "prabumulih", "ogan"] },
      { name: "Kab. Banyuasin", weight: 5, kw: ["banyuasin", "lubuklinggau", "pagar alam", "muara enim", "lahat"] }
    ]
  },
  {
    id: "babel", name: "Bangka Belitung", zone: "WIB", x: 260, y: 285,
    kw: ["bangka", "belitung", "pangkalpinang", "babel"],
    regencies: [
      { name: "Kota Pangkalpinang", weight: 4, kw: ["pangkalpinang"] },
      { name: "Kab. Bangka", weight: 3, kw: ["bangka", "belitung"] }
    ]
  },
  {
    id: "lampung", name: "Lampung", zone: "WIB", x: 246, y: 375,
    kw: ["lampung", "bandar lampung", "metro", "pringsewu", "tanggamus", "pesawaran"],
    regencies: [
      { name: "Kota Bandar Lampung", weight: 9, kw: ["bandar lampung", "metro"] },
      { name: "Kab. Lampung Tengah", weight: 5, kw: ["lampung tengah", "pringsewu", "tanggamus", "pesawaran"] }
    ]
  },
  {
    id: "banten", name: "Banten", zone: "WIB", x: 264, y: 400,
    kw: ["banten", "serang", "cilegon", "tangerang", "tangsel", "pandeglang", "lebak"],
    regencies: [
      { name: "Kota Tangerang Selatan", weight: 8, kw: ["tangerang", "tangsel"] },
      { name: "Kab. Serang", weight: 5, kw: ["serang", "cilegon", "pandeglang", "lebak"] }
    ]
  },
  {
    id: "dki", name: "DKI Jakarta", zone: "WIB", x: 285, y: 395,
    kw: ["jakarta", "dki", "menteng", "kebayoran", "cilandak", "senayan"],
    regencies: [
      { name: "Kota Jakarta Selatan", weight: 10, kw: ["jakarta selatan", "kebayoran", "cilandak", "senayan"] },
      { name: "Kota Jakarta Timur", weight: 8, kw: ["jakarta timur", "jakarta pusat", "menteng", "jakarta barat", "jakarta utara"] }
    ]
  },
  {
    id: "jabar", name: "Jawa Barat", zone: "WIB", x: 312, y: 415,
    kw: ["bandung", "jabar", "jawa barat", "bogor", "depok", "bekasi", "cimahi", "cirebon", "sukabumi", "tasik", "garut", "karawang", "purwakarta", "indramayu", "sumedang", "subang"],
    regencies: [
      { name: "Kota Bandung", weight: 16, kw: ["bandung", "cimahi", "sumedang"] },
      { name: "Kab. Bogor", weight: 12, kw: ["bogor", "depok", "sukabumi"] },
      { name: "Kota Bekasi", weight: 10, kw: ["bekasi", "karawang", "purwakarta", "subang"] },
      { name: "Kab. Garut", weight: 7, kw: ["garut", "tasik", "cirebon", "indramayu"] }
    ]
  },
  {
    id: "jateng", name: "Jawa Tengah", zone: "WIB", x: 365, y: 415,
    kw: ["semarang", "jateng", "jawa tengah", "solo", "surakarta", "magelang", "tegal", "pekalongan", "purwokerto", "banyumas", "klaten", "boyolali", "kudus", "pati", "cilacap", "kebumen"],
    regencies: [
      { name: "Kota Semarang", weight: 12, kw: ["semarang", "kudus", "pati", "pekalongan"] },
      { name: "Kab. Banyumas", weight: 8, kw: ["banyumas", "purwokerto", "cilacap", "kebumen", "tegal"] },
      { name: "Kota Surakarta", weight: 7, kw: ["solo", "surakarta", "boyolali"] },
      { name: "Kab. Klaten", weight: 6, kw: ["klaten", "magelang"] }
    ]
  },
  {
    id: "diy", name: "DI Yogyakarta", zone: "WIB", x: 376, y: 432,
    kw: ["yogyakarta", "jogja", "diy", "sleman", "bantul", "kulon progo", "gunungkidul"],
    regencies: [
      { name: "Kota Yogyakarta", weight: 7, kw: ["yogyakarta", "jogja"] },
      { name: "Kab. Sleman", weight: 7, kw: ["sleman", "bantul", "kulon progo", "gunungkidul"] }
    ]
  },
  {
    id: "jatim", name: "Jawa Timur", zone: "WIB", x: 425, y: 420,
    kw: ["surabaya", "jatim", "jawa timur", "malang", "sidoarjo", "gresik", "kediri", "jember", "banyuwangi", "blitar", "madiun", "mojokerto", "pasuruan", "probolinggo", "lamongan", "tuban", "bojonegoro"],
    regencies: [
      { name: "Kota Surabaya", weight: 14, kw: ["surabaya", "gresik", "lamongan", "tuban"] },
      { name: "Kab. Malang", weight: 10, kw: ["malang", "blitar", "kediri", "madiun"] },
      { name: "Kab. Sidoarjo", weight: 8, kw: ["sidoarjo", "mojokerto", "pasuruan", "bojonegoro"] },
      { name: "Kab. Jember", weight: 6, kw: ["jember", "banyuwangi", "probolinggo"] }
    ]
  },
  {
    id: "kalbar", name: "Kalimantan Barat", zone: "WIB", x: 352, y: 225,
    kw: ["pontianak", "kalbar", "kalimantan barat", "singkawang", "ketapang", "sambas", "sintang", "mempawah"],
    regencies: [
      { name: "Kota Pontianak", weight: 7, kw: ["pontianak", "mempawah", "ketapang"] },
      { name: "Kab. Sambas", weight: 4, kw: ["sambas", "singkawang", "sintang"] }
    ]
  },
  {
    id: "kalteng", name: "Kalimantan Tengah", zone: "WIB", x: 418, y: 270,
    kw: ["palangka", "palangkaraya", "kalteng", "kalimantan tengah", "sampit", "kotawaringin", "kapuas", "barito"],
    regencies: [
      { name: "Kota Palangka Raya", weight: 5, kw: ["palangka", "kapuas"] },
      { name: "Kab. Kotawaringin Timur", weight: 4, kw: ["kotawaringin", "sampit", "barito"] }
    ]
  },
  {
    id: "kalsel", name: "Kalimantan Selatan", zone: "WITA", x: 460, y: 310,
    kw: ["banjarmasin", "banjarbaru", "kalsel", "kalimantan selatan", "martapura", "tabalong", "tanah laut", "hulu sungai"],
    regencies: [
      { name: "Kota Banjarmasin", weight: 8, kw: ["banjarmasin", "banjarbaru"] },
      { name: "Kab. Banjar", weight: 4, kw: ["banjar", "martapura", "tabalong", "tanah laut", "hulu sungai"] }
    ]
  },
  {
    id: "kaltim", name: "Kalimantan Timur", zone: "WITA", x: 486, y: 230,
    kw: ["samarinda", "balikpapan", "bontang", "kaltim", "kalimantan timur", "kutai", "berau", "paser"],
    regencies: [
      { name: "Kota Samarinda", weight: 8, kw: ["samarinda", "bontang", "kutai"] },
      { name: "Kota Balikpapan", weight: 7, kw: ["balikpapan", "berau", "paser"] }
    ]
  },
  {
    id: "kaltara", name: "Kalimantan Utara", zone: "WITA", x: 492, y: 155,
    kw: ["tarakan", "tanjung selor", "kaltara", "kalimantan utara", "bulungan", "nunukan", "malinau"],
    regencies: [
      { name: "Kota Tarakan", weight: 4, kw: ["tarakan", "nunukan"] },
      { name: "Kab. Bulungan", weight: 3, kw: ["bulungan", "tanjung selor", "malinau"] }
    ]
  },
  {
    id: "bali", name: "Bali", zone: "WITA", x: 478, y: 435,
    kw: ["bali", "denpasar", "badung", "gianyar", "tabanan", "buleleng", "singaraja", "klungkung", "karangasem", "jembrana"],
    regencies: [
      { name: "Kota Denpasar", weight: 7, kw: ["denpasar", "gianyar", "klungkung", "karangasem"] },
      { name: "Kab. Badung", weight: 5, kw: ["badung", "tabanan", "buleleng", "singaraja", "jembrana"] }
    ]
  },
  {
    id: "ntb", name: "Nusa Tenggara Barat", zone: "WITA", x: 526, y: 438,
    kw: ["mataram", "lombok", "ntb", "sumbawa", "bima", "dompu", "nusa tenggara barat"],
    regencies: [
      { name: "Kota Mataram", weight: 7, kw: ["mataram", "sumbawa", "bima", "dompu"] },
      { name: "Kab. Lombok Tengah", weight: 5, kw: ["lombok"] }
    ]
  },
  {
    id: "ntt", name: "Nusa Tenggara Timur", zone: "WITA", x: 598, y: 445,
    kw: ["kupang", "flores", "ntt", "ende", "maumere", "sumba", "timor", "labuan bajo", "alor", "manggarai", "sikka"],
    regencies: [
      { name: "Kota Kupang", weight: 6, kw: ["kupang", "timor", "alor", "sumba"] },
      { name: "Kab. Manggarai", weight: 4, kw: ["manggarai", "labuan bajo", "flores", "ende", "maumere", "sikka"] }
    ]
  },
  {
    id: "sulteng", name: "Sulawesi Tengah", zone: "WITA", x: 578, y: 250,
    kw: ["biau", "buol", "palu", "sulteng", "sulawesi tengah", "poso", "luwuk", "banggai", "tolitoli", "toli-toli", "donggala", "parigi", "sigi", "morowali", "ampana", "touna"],
    regencies: [
      { name: "Kab. Buol", weight: 8, kw: ["biau", "buol"] },
      { name: "Kota Palu", weight: 7, kw: ["palu", "donggala", "sigi", "parigi"] },
      { name: "Kab. Banggai", weight: 5, kw: ["luwuk", "banggai", "morowali", "poso", "ampana", "touna"] },
      { name: "Kab. Tolitoli", weight: 4, kw: ["tolitoli", "toli-toli"] }
    ]
  },
  {
    id: "sulut", name: "Sulawesi Utara", zone: "WITA", x: 640, y: 185,
    kw: ["manado", "sulut", "sulawesi utara", "bitung", "tomohon", "minahasa", "kotamobagu", "sangihe", "talaud", "bolaang"],
    regencies: [
      { name: "Kota Manado", weight: 7, kw: ["manado", "bitung", "tomohon"] },
      { name: "Kab. Minahasa", weight: 4, kw: ["minahasa", "kotamobagu", "sangihe", "talaud", "bolaang"] }
    ]
  },
  {
    id: "gorontalo", name: "Gorontalo", zone: "WITA", x: 608, y: 205,
    kw: ["gorontalo", "limboto", "boalemo", "pohuwato", "bone bolango"],
    regencies: [
      { name: "Kota Gorontalo", weight: 6, kw: ["kota gorontalo", "bone bolango"] },
      { name: "Kab. Gorontalo", weight: 4, kw: ["limboto", "boalemo", "pohuwato", "gorontalo"] }
    ]
  },
  {
    id: "sulbar", name: "Sulawesi Barat", zone: "WITA", x: 548, y: 290,
    kw: ["mamuju", "sulbar", "sulawesi barat", "majene", "polewali", "polman", "mamasa"],
    regencies: [
      { name: "Kab. Mamuju", weight: 4, kw: ["mamuju", "mamasa"] },
      { name: "Kab. Polewali Mandar", weight: 3, kw: ["polewali", "polman", "majene"] }
    ]
  },
  {
    id: "sulsel", name: "Sulawesi Selatan", zone: "WITA", x: 562, y: 340,
    kw: ["makassar", "sulsel", "sulawesi selatan", "parepare", "palopo", "gowa", "maros", "bone", "bulukumba", "toraja", "wajo", "pinrang", "sidrap", "sinjai"],
    regencies: [
      { name: "Kota Makassar", weight: 10, kw: ["makassar", "maros", "parepare"] },
      { name: "Kab. Gowa", weight: 5, kw: ["gowa", "bulukumba", "sinjai"] },
      { name: "Kab. Bone", weight: 5, kw: ["bone", "palopo", "toraja", "wajo", "pinrang", "sidrap"] }
    ]
  },
  {
    id: "sultra", name: "Sulawesi Tenggara", zone: "WITA", x: 618, y: 330,
    kw: ["kendari", "sultra", "sulawesi tenggara", "baubau", "kolaka", "konawe", "muna", "wakatobi", "buton"],
    regencies: [
      { name: "Kota Kendari", weight: 6, kw: ["kendari", "baubau", "buton"] },
      { name: "Kab. Konawe", weight: 4, kw: ["konawe", "kolaka", "muna", "wakatobi"] }
    ]
  },
  {
    id: "malut", name: "Maluku Utara", zone: "WIT", x: 715, y: 200,
    kw: ["ternate", "tidore", "malut", "maluku utara", "halmahera", "morotai", "sofifi"],
    regencies: [
      { name: "Kota Ternate", weight: 4, kw: ["ternate", "morotai"] },
      { name: "Kota Tidore Kepulauan", weight: 2, kw: ["tidore", "halmahera", "sofifi"] }
    ]
  },
  {
    id: "maluku", name: "Maluku", zone: "WIT", x: 728, y: 305,
    kw: ["ambon", "maluku", "seram", "tual", "buru", "masohi", "banda"],
    regencies: [
      { name: "Kota Ambon", weight: 5, kw: ["ambon", "tual", "banda"] },
      { name: "Kab. Maluku Tengah", weight: 3, kw: ["maluku tengah", "masohi", "seram", "buru"] }
    ]
  },
  {
    id: "papbar", name: "Papua Barat", zone: "WIT", x: 808, y: 250,
    kw: ["sorong", "manokwari", "papua barat", "fakfak", "raja ampat", "kaimana", "bintuni"],
    regencies: [
      { name: "Kota Sorong", weight: 4, kw: ["sorong", "raja ampat", "fakfak"] },
      { name: "Kab. Manokwari", weight: 3, kw: ["manokwari", "kaimana", "bintuni"] }
    ]
  },
  {
    id: "papua", name: "Papua", zone: "WIT", x: 905, y: 290,
    kw: ["jayapura", "papua", "biak", "timika", "mimika", "nabire", "wamena", "jayawijaya", "sentani"],
    regencies: [
      { name: "Kota Jayapura", weight: 5, kw: ["jayapura", "sentani", "biak"] },
      { name: "Kab. Mimika", weight: 4, kw: ["timika", "mimika", "nabire", "wamena", "jayawijaya"] }
    ]
  },
  {
    id: "papsel", name: "Papua Selatan", zone: "WIT", x: 922, y: 370,
    kw: ["merauke", "papua selatan", "boven digoel", "mappi", "asmat"],
    regencies: [
      { name: "Kab. Merauke", weight: 3, kw: ["merauke", "boven digoel", "mappi", "asmat"] }
    ]
  }
];

const FALLBACK_NODE = INDONESIA_PROVINCE_NODES.find((n) => n.id === "sulteng") || INDONESIA_PROVINCE_NODES[0];

function resolveProvinceAndRegency(u) {
  const hay = `${u?.school_name || ""} ${u?.email || ""}`.toLowerCase();
  const node = INDONESIA_PROVINCE_NODES.find((n) => n.kw.some((k) => hay.includes(k))) || FALLBACK_NODE;
  const reg = node.regencies.find((r) => r.kw.some((k) => hay.includes(k))) || node.regencies[0];
  return { node, regencyName: reg.name };
}

function buildDistribution(realUsers) {
  const regMap = new Map(); // provId -> Map<regName, count>
  const realRegMap = new Map(); // provId -> Set<regName>
  const realProvIds = new Set();
  const jenjangMap = new Map(); // provId -> { SD: n, ... }

  const addReg = (provId, regName, n) => {
    if (!regMap.has(provId)) regMap.set(provId, new Map());
    const m = regMap.get(provId);
    m.set(regName, (m.get(regName) || 0) + n);
  };
  const addJenjang = (provId, j, n) => {
    if (n <= 0) return;
    if (!jenjangMap.has(provId)) jenjangMap.set(provId, {});
    const o = jenjangMap.get(provId);
    o[j] = (o[j] || 0) + n;
  };

  realUsers.forEach((u) => {
    const { node, regencyName } = resolveProvinceAndRegency(u);
    realProvIds.add(node.id);
    if (!realRegMap.has(node.id)) realRegMap.set(node.id, new Set());
    realRegMap.get(node.id).add(regencyName);
    addReg(node.id, regencyName, 1);
    addJenjang(node.id, String(u?.jenjang_code || "SD").toUpperCase(), 1);
  });

  const remaining = Math.max(0, SEBARAN_TARGET_TOTAL - realUsers.length);
  if (remaining > 0) {
    const dummyNodes = INDONESIA_PROVINCE_NODES.filter((n) => !DUMMY_EXCLUDED_PROVINCE_IDS.has(n.id));
    const slots = [];
    dummyNodes.forEach((node) => {
      node.regencies.forEach((r) => slots.push({ node, regencyName: r.name, weight: r.weight }));
    });
    const totalWeight = Math.max(1, slots.reduce((acc, s) => acc + s.weight, 0));
    const alloc = slots.map((s, idx) => {
      const exact = (remaining * s.weight) / totalWeight;
      const base = Math.floor(exact);
      return { idx, base, frac: exact - base };
    });
    const leftover = remaining - alloc.reduce((acc, a) => acc + a.base, 0);
    if (leftover > 0) {
      [...alloc]
        .sort((a, b) => b.frac - a.frac)
        .slice(0, leftover)
        .forEach((top) => {
          alloc[top.idx].base += 1;
        });
    }
    alloc.forEach(({ idx, base }) => {
      if (base <= 0) return;
      const slot = slots[idx];
      addReg(slot.node.id, slot.regencyName, base);
      const sd = Math.floor((base * 42) / 100);
      const smp = Math.floor((base * 30) / 100);
      const sma = Math.floor((base * 18) / 100);
      const smk = base - sd - smp - sma;
      addJenjang(slot.node.id, "SD", sd);
      addJenjang(slot.node.id, "SMP", smp);
      addJenjang(slot.node.id, "SMA", sma);
      addJenjang(slot.node.id, "SMK", smk);
    });
  }

  return INDONESIA_PROVINCE_NODES
    .filter((node) => regMap.has(node.id))
    .map((node) => {
      const realSet = realRegMap.get(node.id) || new Set();
      const regencies = Array.from(regMap.get(node.id).entries())
        .map(([name, count]) => ({ name, count, hasRealUser: realSet.has(name) }))
        .sort((a, b) => (Number(b.hasRealUser) - Number(a.hasRealUser)) || (b.count - a.count));
      const totalCount = regencies.reduce((acc, r) => acc + r.count, 0);
      return {
        node,
        totalCount,
        regencies,
        jenjang: jenjangMap.get(node.id) || {},
        hasRealUser: realProvIds.has(node.id)
      };
    })
    .sort((a, b) => (Number(b.hasRealUser) - Number(a.hasRealUser)) || (b.totalCount - a.totalCount));
}

const MAP_STAR_POINTS = [
  [60, 50], [140, 80], [280, 60], [370, 90], [530, 55], [610, 70], [740, 65], [870, 75],
  [940, 110], [80, 360], [150, 420], [310, 320], [660, 390], [790, 410], [880, 430], [500, 380],
  [220, 110], [720, 130], [440, 45], [820, 45]
];

export function renderIndonesiaMapView(state) {
  const isAdmin = state.user?.role_code === "ADMIN";
  const rawList = isAdmin && Array.isArray(state.allUsers) && state.allUsers.length > 0
    ? state.allUsers
    : Array.isArray(state.publicMapUsers) && state.publicMapUsers.length > 0
    ? state.publicMapUsers
    : [state.user];

  const sourceUsers = rawList
    .filter((u) => u && (!u.status_code || u.status_code === "APPROVED" || u.id === state.user?.id));
  const usersFinal = sourceUsers.length > 0 ? sourceUsers : [state.user].filter(Boolean);

  const distribution = buildDistribution(usersFinal);
  const activeIds = new Set(distribution.map((d) => d.node.id));
  // Show detail card ONLY when the user clicks a point on the map
  const selectedId = activeIds.has(state.selectedMapProvinceId) ? state.selectedMapProvinceId : "";
  const selected = selectedId ? distribution.find((d) => d.node.id === selectedId) || null : null;

  const totalUsers = distribution.reduce((acc, d) => acc + d.totalCount, 0);
  const totalProvinces = distribution.length;
  const totalRegencies = distribution.reduce((acc, d) => acc + d.regencies.length, 0);

  // Twinkling starfield particles
  const starsHtml = MAP_STAR_POINTS.map(([sx, sy], i) => {
    const color = i % 3 === 0 ? "#F5B727" : "#7DD3FC";
    const r = i % 4 === 0 ? 2.6 : 1.7;
    const delay = ((i % 7) * 0.38).toFixed(2);
    return `<circle class="indo-star" cx="${sx}" cy="${sy}" r="${r}" fill="${color}" style="animation-delay:${delay}s" />`;
  }).join("");

  // Dynamic constellation arcs + travelling comet orbs from selected pin (or top hub)
  let arcsHtml = "";
  const hubEntry = selected || distribution[0] || null;
  if (hubEntry && distribution.length >= 2) {
    const hub = hubEntry.node;
    const arcColor = hubEntry.hasRealUser ? "#4ADE80" : "#F5B727";
    arcsHtml = distribution
      .filter((d) => d.node.id !== hub.id)
      .slice(0, 10)
      .map((d, idx) => {
        const mx = (hub.x + d.node.x) / 2;
        const my = Math.min(hub.y, d.node.y) - (46 + (idx % 3) * 20);
        const pathD = `M ${hub.x} ${hub.y} Q ${mx} ${my} ${d.node.x} ${d.node.y}`;
        const dur = (2.1 + (idx % 4) * 0.45).toFixed(2);
        const begin = ((idx % 5) * 0.35).toFixed(2);
        return `
          <path class="indo-arc" d="${pathD}" style="stroke:${arcColor};opacity:0.62;" />
          <circle r="3.4" fill="#FFFFFF" filter="url(#indoCometGlow)">
            <animateMotion dur="${dur}s" repeatCount="indefinite" begin="${begin}s" path="${pathD}" />
          </circle>
        `;
      }).join("");
  }

  const activePinsHtml = distribution.map((d, idx) => {
    const isSel = d.node.id === selectedId;
    const isReal = d.hasRealUser;
    const showPulse = isSel || isReal || idx < 12;
    const cls = `indo-pin-group${isSel ? " is-selected" : ""}${isReal ? " is-real" : ""}`;
    return `
      <g class="${cls}" data-map-province="${esc(d.node.id)}" tabindex="0" role="button" aria-label="Provinsi ${esc(d.node.name)} (${d.totalCount} pengguna)">
        ${isSel ? `<circle class="indo-shockwave" cx="${d.node.x}" cy="${d.node.y}" r="8" />` : ""}
        ${showPulse ? `<circle class="indo-pulse-ring" cx="${d.node.x}" cy="${d.node.y}" r="${isSel || isReal ? 11 : 7.5}" style="animation-delay:${((idx % 8) * 0.32).toFixed(2)}s" />` : ""}
        <circle class="indo-pin-glow" cx="${d.node.x}" cy="${d.node.y}" r="${isSel || isReal ? 17 : 10}" />
        ${isSel ? `<circle class="indo-select-ring" cx="${d.node.x}" cy="${d.node.y}" r="9.2" />` : ""}
        <circle class="indo-pin-outer" cx="${d.node.x}" cy="${d.node.y}" r="${isSel || isReal ? 6.2 : 4.2}" />
        <circle class="indo-pin-core" cx="${d.node.x}" cy="${d.node.y}" r="${isSel || isReal ? 4.0 : 2.6}" />
        <circle class="indo-pin-hit" cx="${d.node.x}" cy="${d.node.y}" r="22" fill="transparent" />
      </g>
    `;
  }).join("");

  return `
    <div class="stack indo-map-page">
      <div class="indo-map-card">
        <div class="indo-map-topbar">
          <div class="indo-live-pill">
            <span class="indo-live-dot"></span>
            <span>Sebaran • ${totalUsers} Pengguna</span>
          </div>
          <div class="indo-zone-label">WIB • WITA • WIT</div>
        </div>

        <div class="indo-svg-wrap" style="position:relative;">
          ${selected ? `
            <div class="indo-map-callout ${selected.hasRealUser ? "is-real" : ""}">
              <i class="callout-dot"></i>
              <span>${esc(selected.node.name)} • ${selected.totalCount} pengguna</span>
            </div>
          ` : ""}
          <svg viewBox="0 0 1000 500" class="indo-map-svg" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="Peta Sebaran Pengguna D'SAKU GURU di Indonesia">
            <defs>
              <linearGradient id="indoIslandGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" stop-color="#4F46E5" stop-opacity="0.65" />
                <stop offset="50%" stop-color="#7C3AED" stop-opacity="0.58" />
                <stop offset="100%" stop-color="#0EA5E9" stop-opacity="0.52" />
              </linearGradient>
              <linearGradient id="indoSweepGrad" x1="0%" y1="0%" x2="100%" y2="0%">
                <stop offset="0%" stop-color="rgba(56,189,248,0)" />
                <stop offset="50%" stop-color="rgba(124,58,237,0.16)" />
                <stop offset="82%" stop-color="rgba(245,183,39,0.18)" />
                <stop offset="100%" stop-color="rgba(56,189,248,0)" />
              </linearGradient>
              <radialGradient id="indoPinGlow" cx="50%" cy="50%" r="50%">
                <stop offset="0%" stop-color="#60A5FA" stop-opacity="0.70" />
                <stop offset="100%" stop-color="#60A5FA" stop-opacity="0" />
              </radialGradient>
              <radialGradient id="indoRealPinGlow" cx="50%" cy="50%" r="50%">
                <stop offset="0%" stop-color="#22C55E" stop-opacity="0.85" />
                <stop offset="100%" stop-color="#22C55E" stop-opacity="0" />
              </radialGradient>
              <filter id="indoCometGlow" x="-80%" y="-80%" width="260%" height="260%">
                <feGaussianBlur stdDeviation="2.6" result="blur" />
                <feMerge>
                  <feMergeNode in="blur" />
                  <feMergeNode in="SourceGraphic" />
                </feMerge>
              </filter>
            </defs>

            <!-- Graticule Grid -->
            <g class="indo-grid">
              <line x1="166" y1="0" x2="166" y2="500" />
              <line x1="333" y1="0" x2="333" y2="500" />
              <line x1="500" y1="0" x2="500" y2="500" />
              <line x1="666" y1="0" x2="666" y2="500" />
              <line x1="833" y1="0" x2="833" y2="500" />
              <line x1="0" y1="125" x2="1000" y2="125" />
              <line x1="0" y1="250" x2="1000" y2="250" />
              <line x1="0" y1="375" x2="1000" y2="375" />
            </g>

            <!-- Timezone Meridian Dividers -->
            <g class="indo-zone-lines">
              <line x1="445" y1="0" x2="445" y2="500" />
              <line x1="680" y1="0" x2="680" y2="500" />
            </g>

            <!-- Twinkling Starfield Particles -->
            ${starsHtml}

            <!-- Sweeping Aurora Radar + Leading Laser -->
            <g class="indo-radar-sweep">
              <rect x="-240" y="0" width="240" height="500" fill="url(#indoSweepGrad)" />
              <line x1="-2" y1="0" x2="-2" y2="500" stroke="rgba(56,189,248,0.42)" stroke-width="2" />
            </g>

            <!-- Stylized Indonesia Archipelago -->
            <g class="indo-islands" fill="url(#indoIslandGrad)" stroke="rgba(165,180,252,0.78)" stroke-width="2" stroke-linejoin="round">
              <polygon points="30,105 80,120 140,175 200,235 250,300 270,370 240,385 190,340 130,275 70,190 20,125" />
              <polygon points="245,270 275,275 280,300 250,295" />
              <polygon points="255,395 310,390 380,400 450,410 460,430 400,435 330,430 260,415" />
              <polygon points="468,422 494,428 492,442 468,440" />
              <polygon points="502,428 548,430 552,445 504,442" />
              <polygon points="562,432 625,438 635,452 566,450" />
              <polygon points="602,455 638,455 642,468 605,465" />
              <polygon points="340,215 390,180 460,130 510,150 520,200 500,260 470,320 410,310 360,290 330,245" />
              <polygon points="560,225 610,200 660,175 670,195 610,225 580,250 630,265 610,285 580,280 600,310 640,335 610,350 570,310 560,350 530,340 540,280 550,240" />
              <polygon points="700,170 735,180 735,225 705,215" />
              <polygon points="690,285 755,290 760,320 695,315" />
              <polygon points="780,230 830,220 860,245 900,245 960,265 965,380 920,390 880,340 840,300 800,280 775,260" />
            </g>

            <!-- Dynamic Constellation Arcs + Travelling Comets -->
            ${arcsHtml}

            <!-- Province Beacons -->
            ${activePinsHtml}
          </svg>
        </div>

        <div class="indo-legend-row">
          <div style="display:flex;align-items:center;gap:14px;flex-wrap:wrap;">
            <span class="indo-legend-item"><i class="dot-real"></i> Akun Aktif</span>
            <span class="indo-legend-item"><i class="dot-dummy"></i> Sebaran Provinsi</span>
          </div>
          <span style="color:#F5B727;font-weight:800;font-size:11.5px;">Klik titik</span>
        </div>
      </div>

      <div class="indo-stats-grid">
        <div class="card indo-stat-card">
          <div class="indo-stat-ico">👥</div>
          <div class="indo-stat-num">${totalUsers}</div>
          <div class="muted">Pengguna</div>
        </div>
        <div class="card indo-stat-card">
          <div class="indo-stat-ico">📍</div>
          <div class="indo-stat-num">${totalProvinces}</div>
          <div class="muted">Provinsi</div>
        </div>
        <div class="card indo-stat-card">
          <div class="indo-stat-ico">🏙️</div>
          <div class="indo-stat-num">${totalRegencies}</div>
          <div class="muted">Kab./Kota</div>
        </div>
      </div>

      ${selected ? `
        <div class="card indo-detail-reveal">
          <div class="row-between" style="gap:10px;align-items:flex-start;margin-bottom:10px;">
            <div>
              <h3 style="margin:0;font-size:17px;font-weight:900;">Provinsi ${esc(selected.node.name)}</h3>
              <div class="muted" style="font-size:12.5px;">Zona ${esc(selected.node.zone)} • ${selected.totalCount} pengguna • ${selected.regencies.length} kab./kota</div>
            </div>
            <button type="button" class="btn btn-sm btn-outline" data-map-close="1" aria-label="Tutup detail provinsi" style="min-width:44px;min-height:44px;padding:0;display:inline-flex;align-items:center;justify-content:center;">✕</button>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;margin-bottom:10px;">
            ${Object.entries(selected.jenjang).map(([j, c]) => `<span class="pill pill-primary">${esc(j)}: ${c}</span>`).join("")}
          </div>
          <div>
            <div style="font-size:12px;font-weight:800;color:var(--primary);margin-bottom:6px;">Sebaran Kabupaten / Kota</div>
            <div class="stack" style="gap:6px;">
              ${selected.regencies.map((r) => `
                <div class="row-between" style="font-size:13px;">
                  <span style="font-weight:600;display:inline-flex;align-items:center;gap:6px;">
                    <span>🏙️ ${esc(r.name)}</span>
                    ${r.hasRealUser ? `<i style="display:inline-block;width:8px;height:8px;border-radius:50%;background:#22C55E;" title="Wilayah akun aktif"></i>` : ""}
                  </span>
                  <span class="muted" style="font-size:12px;font-weight:700;">${r.count} pengguna</span>
                </div>
              `).join("")}
            </div>
          </div>
        </div>
      ` : `
        <div class="card" style="padding:13px 15px;display:flex;align-items:center;gap:10px;">
          <span style="font-size:20px;">👆</span>
          <div class="muted" style="font-size:13px;font-weight:600;">Ketuk titik lokasi bercahaya di peta untuk menampilkan daftar kabupaten/kota dan provinsi.</div>
        </div>
      `}
    </div>
  `;
}

export function bindIndonesiaMapEvents(state, actions) {
  document.querySelectorAll("[data-map-province]").forEach((el) => {
    const select = () => {
      const id = el.dataset.mapProvince;
      state.selectedMapProvinceId = state.selectedMapProvinceId === id ? "" : id;
      actions.render();
    };
    el.addEventListener("click", select);
    el.addEventListener("keydown", (e) => {
      if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        select();
      }
    });
  });
  document.querySelectorAll("[data-map-close]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedMapProvinceId = "";
      actions.render();
    });
  });
}
