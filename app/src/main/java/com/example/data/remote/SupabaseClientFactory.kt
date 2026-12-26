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

    private fun buildRetrofit(): Retrofit? {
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
    }

    fun createApi(): SupabasePostgrestApi? = buildRetrofit()?.create(SupabasePostgrestApi::class.java)

    fun createSuiteApi(): SupabaseSuitePostgrestApi? = buildRetrofit()?.create(SupabaseSuitePostgrestApi::class.java)

    val setupSqlSchema: String = """
        -- =====================================================================
        -- SKRIP SQL LENGKAP D'SAKU GURU (Jalankan di Supabase SQL Editor)
        -- Menyimpan: Perangkat Ajar, Akun Admin & Guru, Kelas, Siswa,
        -- Jadwal, Presensi, Jurnal Mengajar, serta Nilai Formatif & Sumatif.
        -- =====================================================================

        create table if not exists public.perangkat_ajar (
          id text primary key,
          owner_user_id text not null default '',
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
        alter table public.perangkat_ajar add column if not exists owner_user_id text not null default '';
        create index if not exists idx_perangkat_ajar_owner on public.perangkat_ajar (owner_user_id);
        create index if not exists idx_perangkat_ajar_created on public.perangkat_ajar (created_at_ms desc);

        create table if not exists public.dsaku_users (
          id text primary key,
          full_name text not null,
          email text not null unique,
          password_hash text not null,
          nip text not null default '-',
          school_name text not null default '',
          jenjang_code text not null default 'SD',
          role_code text not null default 'GURU',
          status_code text not null default 'PENDING',
          created_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_classrooms (
          id text primary key,
          owner_user_id text not null,
          name text not null,
          jenjang_code text not null,
          grade_level text not null,
          subject_focus text not null,
          academic_year text not null,
          homeroom_teacher text not null,
          wa_group_link text not null default '',
          created_at_ms bigint not null default 0
        );
        alter table public.dsaku_classrooms add column if not exists wa_group_link text not null default '';

        create table if not exists public.dsaku_students (
          id text primary key,
          classroom_id text not null,
          nisn text not null default '-',
          full_name text not null,
          gender text not null default 'L',
          parent_phone text not null default '',
          notes text not null default '',
          created_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_schedules (
          id text primary key,
          owner_user_id text not null,
          classroom_id text not null,
          classroom_name text not null,
          day_order integer not null,
          start_time text not null,
          end_time text not null,
          subject text not null,
          room text not null default '',
          notes text not null default ''
        );

        create table if not exists public.dsaku_attendance (
          id text primary key,
          classroom_id text not null,
          student_id text not null,
          date_iso text not null,
          status_code text not null,
          note text not null default '',
          updated_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_journals (
          id text primary key,
          owner_user_id text not null,
          classroom_id text not null,
          classroom_name text not null,
          date_iso text not null,
          lesson_period text not null,
          subject text not null,
          topic text not null,
          learning_activities text not null default '',
          reflection text not null default '',
          follow_up text not null default '',
          present_count integer not null default 0,
          absent_count integer not null default 0,
          created_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_formative_assessments (
          id text primary key,
          owner_user_id text not null,
          classroom_id text not null,
          classroom_name text not null,
          subject text not null,
          title text not null,
          learning_objective text not null default '-',
          mode_code text not null,
          date_iso text not null,
          created_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_formative_entries (
          id text primary key,
          assessment_id text not null,
          student_id text not null,
          level_code text not null,
          optional_score integer,
          feedback_note text not null default '',
          updated_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_summative_assessments (
          id text primary key,
          owner_user_id text not null,
          classroom_id text not null,
          classroom_name text not null,
          subject text not null,
          title text not null,
          category_code text not null,
          kktp_threshold integer not null default 75,
          weight_percent integer not null default 100,
          date_iso text not null,
          created_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_summative_entries (
          id text primary key,
          assessment_id text not null,
          student_id text not null,
          score integer not null default 0,
          description_note text not null default '',
          updated_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_announcements (
          id text primary key,
          school_name text not null default '',
          author_user_id text not null,
          author_name text not null,
          title text not null,
          message text not null,
          category_code text not null default 'PENGUMUMAN',
          pinned boolean not null default false,
          created_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_activity_logs (
          id text primary key,
          user_id text not null,
          user_name text not null,
          user_email text not null default '',
          school_name text not null default '',
          action_type text not null default 'GENERATE_AI',
          action_title text not null default '',
          detail text not null default '',
          created_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_app_settings (
          key text primary key,
          value text not null,
          updated_by text not null default '',
          updated_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_student_notes (
          id text primary key,
          owner_user_id text not null,
          student_id text not null,
          classroom_id text not null,
          date_iso text not null,
          category_code text not null default 'AKADEMIK',
          title text not null,
          content text not null default '',
          follow_up text not null default '',
          created_at_ms bigint not null default 0
        );

        create table if not exists public.dsaku_calendar_events (
          id text primary key,
          owner_user_id text not null,
          date_iso text not null,
          end_date_iso text not null default '',
          title text not null,
          category_code text not null default 'LIBUR_NASIONAL',
          is_holiday boolean not null default true,
          notes text not null default '',
          created_at_ms bigint not null default 0
        );

        -- Indeks performa untuk ratusan guru & multi-sekolah
        create index if not exists idx_dsaku_users_school on public.dsaku_users (school_name);
        create index if not exists idx_dsaku_classrooms_owner on public.dsaku_classrooms (owner_user_id);
        create index if not exists idx_dsaku_students_class on public.dsaku_students (classroom_id);
        create index if not exists idx_dsaku_schedules_owner on public.dsaku_schedules (owner_user_id);
        create index if not exists idx_dsaku_attendance_class_date on public.dsaku_attendance (classroom_id, date_iso);
        create index if not exists idx_dsaku_journals_owner on public.dsaku_journals (owner_user_id);
        create index if not exists idx_dsaku_formative_owner on public.dsaku_formative_assessments (owner_user_id);
        create index if not exists idx_dsaku_summative_owner on public.dsaku_summative_assessments (owner_user_id);
        create index if not exists idx_dsaku_announcements_school on public.dsaku_announcements (school_name, created_at_ms desc);
        create index if not exists idx_dsaku_activity_logs_created on public.dsaku_activity_logs (created_at_ms desc);
        create index if not exists idx_dsaku_activity_logs_user_type on public.dsaku_activity_logs (user_id, action_type, created_at_ms desc);
        create index if not exists idx_dsaku_student_notes_owner on public.dsaku_student_notes (owner_user_id, student_id);
        create index if not exists idx_dsaku_calendar_events_owner on public.dsaku_calendar_events (owner_user_id, date_iso);

        -- Berikan izin Data API & aktifkan RLS untuk seluruh 16 tabel D'SAKU GURU
        grant usage on schema public to anon, authenticated;
        do ${'$'}${'$'}
        declare
          t text;
          tables text[] := array[
            'perangkat_ajar',
            'dsaku_users',
            'dsaku_classrooms',
            'dsaku_students',
            'dsaku_schedules',
            'dsaku_attendance',
            'dsaku_journals',
            'dsaku_formative_assessments',
            'dsaku_formative_entries',
            'dsaku_summative_assessments',
            'dsaku_summative_entries',
            'dsaku_announcements',
            'dsaku_activity_logs',
            'dsaku_app_settings',
            'dsaku_student_notes',
            'dsaku_calendar_events'
          ];
        begin
          foreach t in array tables loop
            execute format('grant select, insert, update, delete on table public.%I to anon, authenticated', t);
            execute format('alter table public.%I enable row level security', t);
            execute format('drop policy if exists "Allow anon all %s" on public.%I', t, t);
            execute format('create policy "Allow anon all %s" on public.%I for all to anon, authenticated using (true) with check (true)', t, t);
          end loop;
        end ${'$'}${'$'};

        -- =====================================================================
        -- OPSIONAL (SKALA RATUSAN USER / VERSI WEB SUPABASE AUTH):
        -- Setelah migrasi login ke Supabase Auth (JWT authenticated),
        -- hapus policy "Allow anon all ..." lalu aktifkan isolasi per-user:
        --   create policy "owner_only_classrooms" on public.dsaku_classrooms
        --     for all to authenticated
        --     using (owner_user_id = auth.uid()::text)
        --     with check (owner_user_id = auth.uid()::text);
        --   create policy "school_read_announcements" on public.dsaku_announcements
        --     for select to authenticated using (true);
        -- =====================================================================

        notify pgrst, 'reload schema';
    """.trimIndent()
}
