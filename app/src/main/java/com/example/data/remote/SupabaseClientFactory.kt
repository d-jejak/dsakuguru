package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object SupabaseClientFactory {

    private const val PLACEHOLDER_URL_MARKER = "your-project-id"
    private const val PLACEHOLDER_KEY_MARKER = "your-supabase-anon-key"

    val rawUrl: String
        get() = BuildConfig.SUPABASE_URL
            .trim()
            .removePrefix("SUPABASE_URL=")
            .trim()
            .trim('"', '\'')
            .trimEnd('/')
            .removeSuffix("/rest/v1")

    val rawAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY
            .trim()
            .removePrefix("SUPABASE_ANON_KEY=")
            .trim()
            .trim('"', '\'')
            .removePrefix("Bearer ")
            .removePrefix("bearer ")
            .trim()

    val isSecretKeyMisconfigured: Boolean
        get() = rawAnonKey.startsWith("sb_secret_", ignoreCase = true)

    private fun isLegacyJwtKey(key: String): Boolean {
        val parts = key.split('.')
        return parts.size == 3 && parts[0].startsWith("eyJ")
    }

    fun keyFormatLabel(): String = when {
        !isConfigured() -> "Belum dikonfigurasi"
        isSecretKeyMisconfigured -> "Secret Key (Salah jenis!)"
        rawAnonKey.startsWith("sb_publishable_", ignoreCase = true) -> "Publishable Key"
        isLegacyJwtKey(rawAnonKey) -> "Legacy Anon JWT"
        else -> "Format Key Tidak Dikenal"
    }

    fun isConfigured(): Boolean {
        if (rawUrl.isBlank() || rawAnonKey.isBlank()) return false
        if (rawUrl.contains(PLACEHOLDER_URL_MARKER, ignoreCase = true)) return false
        if (rawAnonKey.contains(PLACEHOLDER_KEY_MARKER, ignoreCase = true)) return false
        val parsed = rawUrl.toHttpUrlOrNull() ?: return false
        return parsed.isHttps && parsed.host.isNotBlank()
    }

    fun maskedUrlDisplay(): String {
        if (!isConfigured()) return "Belum dikonfigurasi di Secrets AI Studio / GitHub Secrets"
        val parsed = rawUrl.toHttpUrlOrNull() ?: return "URL tidak valid"
        return "https://${parsed.host} • ${keyFormatLabel()}"
    }

    fun createApi(): SupabasePostgrestApi? {
        if (!isConfigured()) return null
        val normalizedBase = if (rawUrl.endsWith("/")) rawUrl else "$rawUrl/"
        val parsedBase = normalizedBase.toHttpUrlOrNull() ?: return null
        if (!parsedBase.isHttps) return null

        val key = rawAnonKey
        val sendBearerHeader = isLegacyJwtKey(key)

        val authInterceptor = Interceptor { chain ->
            val builder = chain.request().newBuilder()
                .addHeader("apikey", key)
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
            // Legacy anon keys (eyJ...) are JWTs and accept Bearer auth.
            // New Supabase publishable keys (sb_publishable_...) are NOT JWTs
            // and MUST only be sent in the apikey header to avoid HTTP 401.
            if (sendBearerHeader) {
                builder.addHeader("Authorization", "Bearer $key")
            }
            chain.proceed(builder.build())
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl(parsedBase)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabasePostgrestApi::class.java)
    }

    val setupSqlSchema: String = """
        -- Jalankan di Supabase SQL Editor untuk membuat & membuka akses tabel perangkat_ajar
        create table if not exists public.perangkat_ajar (
          id text primary key,
          feature_code text not null,
          judul text not null,
          kelas text not null,
          fase text not null,
          mapel text not null,
          semester text not null,
          topik text not null,
          alokasi_waktu text not null,
          konten text not null,
          nama_guru text not null,
          nama_sekolah text not null,
          created_at_ms bigint not null
        );

        create index if not exists idx_perangkat_ajar_created
          on public.perangkat_ajar (created_at_ms desc);

        -- WAJIB: Berikan izin akses Data API untuk role anon & authenticated
        grant usage on schema public to anon, authenticated;
        grant select, insert, update, delete on table public.perangkat_ajar to anon, authenticated;

        alter table public.perangkat_ajar enable row level security;

        -- Kebijakan contoh untuk pengembangan/prototipe (aman dijalankan ulang):
        drop policy if exists "Allow anon read perangkat_ajar" on public.perangkat_ajar;
        create policy "Allow anon read perangkat_ajar"
          on public.perangkat_ajar for select to anon, authenticated using (true);

        drop policy if exists "Allow anon insert perangkat_ajar" on public.perangkat_ajar;
        create policy "Allow anon insert perangkat_ajar"
          on public.perangkat_ajar for insert to anon, authenticated with check (true);

        drop policy if exists "Allow anon update perangkat_ajar" on public.perangkat_ajar;
        create policy "Allow anon update perangkat_ajar"
          on public.perangkat_ajar for update to anon, authenticated using (true) with check (true);

        drop policy if exists "Allow anon delete perangkat_ajar" on public.perangkat_ajar;
        create policy "Allow anon delete perangkat_ajar"
          on public.perangkat_ajar for delete to anon, authenticated using (true);

        notify pgrst, 'reload schema';
    """.trimIndent()
}
