package com.example.util

import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.KktpLevel
import com.example.model.Student
import com.example.model.SummativeAssessment
import com.example.model.SummativeEntry

data class StudentRaporNarrative(
    val student: Student,
    val subjectLabel: String,
    val weightedAverage: Double,
    val roundedScore: Int,
    val summativeCount: Int,
    val achievedKktpCount: Int,
    val formativeCount: Int,
    val dominantFormativeLevel: KktpLevel?,
    val predikat: String,
    val highestCompetency: String,
    val guidanceCompetency: String,
    val combinedNarrative: String
)

/**
 * Pure-Kotlin offline Kurikulum Merdeka Rapor Description Generator.
 * Synthesizes natural Indonesian e-Rapor competency descriptions ("Capaian Tertinggi" &
 * "Perlu Bimbingan") directly from each student's actual Summative and Formative records
 * with zero AI quota cost.
 */
object RaporNarrativeGenerator {

    fun generateForClass(
        students: List<Student>,
        formativeAssessments: List<FormativeAssessment>,
        formativeEntries: List<FormativeEntry>,
        summativeAssessments: List<SummativeAssessment>,
        summativeEntries: List<SummativeEntry>,
        subjectFilter: String? = null
    ): List<StudentRaporNarrative> {
        val filteredSummatives = if (subjectFilter.isNullOrBlank()) {
            summativeAssessments
        } else {
            summativeAssessments.filter { it.subject.equals(subjectFilter, ignoreCase = true) }
        }
        val filteredFormatives = if (subjectFilter.isNullOrBlank()) {
            formativeAssessments
        } else {
            formativeAssessments.filter { it.subject.equals(subjectFilter, ignoreCase = true) }
        }

        val sumMetaMap = filteredSummatives.associateBy { it.id }
        val formMetaMap = filteredFormatives.associateBy { it.id }

        val sumEntriesByStudent = summativeEntries
            .filter { it.assessmentId in sumMetaMap }
            .groupBy { it.studentId }
        val formEntriesByStudent = formativeEntries
            .filter { it.assessmentId in formMetaMap }
            .groupBy { it.studentId }

        val resolvedSubjectLabel = subjectFilter?.takeIf { it.isNotBlank() }
            ?: filteredSummatives.firstOrNull()?.subject
            ?: filteredFormatives.firstOrNull()?.subject
            ?: "Semua Mata Pelajaran"

        return students.map { student ->
            val sEntries = sumEntriesByStudent[student.id].orEmpty()
            val fEntries = formEntriesByStudent[student.id].orEmpty()

            var weightedSum = 0.0
            var totalWeight = 0
            var achievedCount = 0
            val scoredTopics = mutableListOf<Triple<String, Int, Int>>() // topic, score, kktp

            for (entry in sEntries) {
                val meta = sumMetaMap[entry.assessmentId] ?: continue
                weightedSum += entry.score * meta.weightPercent
                totalWeight += meta.weightPercent
                if (entry.score >= meta.kktpThreshold) achievedCount++
                val cleanTopic = cleanCompetencyPhrase(meta.title)
                scoredTopics.add(Triple(cleanTopic, entry.score, meta.kktpThreshold))
            }

            val avg = if (totalWeight > 0) weightedSum / totalWeight else 0.0
            val rounded = if (sEntries.isEmpty()) 0 else kotlin.math.round(avg).toInt()

            val dominantFormative = fEntries
                .groupingBy { it.level }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key

            val predikat = when {
                sEntries.isEmpty() && dominantFormative != null -> when (dominantFormative) {
                    KktpLevel.SANGAT_BERKEMBANG -> "Sangat Baik"
                    KktpLevel.BERKEMBANG_HARAPAN -> "Baik"
                    KktpLevel.MULAI_BERKEMBANG -> "Cukup"
                    KktpLevel.BELUM_BERKEMBANG -> "Perlu Bimbingan"
                }
                sEntries.isEmpty() -> "Belum Dinilai"
                rounded >= 90 -> "Sangat Baik"
                rounded >= 80 -> "Baik"
                rounded >= 70 -> "Cukup"
                else -> "Perlu Bimbingan"
            }

            // Collect strongest and developing TP/topics from both Summative & Formative
            val strongFormativeTopics = fEntries
                .filter { it.level == KktpLevel.SANGAT_BERKEMBANG || it.level == KktpLevel.BERKEMBANG_HARAPAN }
                .mapNotNull { formMetaMap[it.assessmentId]?.let { meta -> cleanCompetencyPhrase(meta.learningObjective.ifBlank { meta.title }) } }
                .distinct()

            val needSupportFormativeTopics = fEntries
                .filter { it.level == KktpLevel.BELUM_BERKEMBANG || it.level == KktpLevel.MULAI_BERKEMBANG }
                .mapNotNull { formMetaMap[it.assessmentId]?.let { meta -> cleanCompetencyPhrase(meta.learningObjective.ifBlank { meta.title }) } }
                .distinct()

            val bestSummative = scoredTopics.sortedByDescending { it.second }
            val lowestSummative = scoredTopics.sortedBy { it.second }
            val belowKktp = lowestSummative.filter { it.second < it.third }

            val firstName = student.fullName.trim().substringBefore(' ').ifBlank { student.fullName.trim() }

            val highestText = buildHighestCompetencyText(
                firstName = firstName,
                fullName = student.fullName.trim(),
                rounded = rounded,
                sEntriesCount = sEntries.size,
                bestSummative = bestSummative,
                strongFormativeTopics = strongFormativeTopics,
                dominantFormative = dominantFormative
            )

            val guidanceText = buildGuidanceCompetencyText(
                firstName = firstName,
                rounded = rounded,
                sEntriesCount = sEntries.size,
                belowKktp = belowKktp,
                lowestSummative = lowestSummative,
                bestSummative = bestSummative,
                needSupportFormativeTopics = needSupportFormativeTopics,
                dominantFormative = dominantFormative
            )

            val combined = if (sEntries.isEmpty() && fEntries.isEmpty()) {
                "Belum tersedia data asesmen formatif maupun sumatif untuk ${student.fullName.trim()} pada $resolvedSubjectLabel. Input nilai terlebih dahulu agar deskripsi rapor tersusun otomatis."
            } else {
                "$highestText $guidanceText".trim()
            }

            StudentRaporNarrative(
                student = student,
                subjectLabel = resolvedSubjectLabel,
                weightedAverage = avg,
                roundedScore = rounded,
                summativeCount = sEntries.size,
                achievedKktpCount = achievedCount,
                formativeCount = fEntries.size,
                dominantFormativeLevel = dominantFormative,
                predikat = predikat,
                highestCompetency = highestText,
                guidanceCompetency = guidanceText,
                combinedNarrative = combined
            )
        }
    }

    private fun buildHighestCompetencyText(
        firstName: String,
        fullName: String,
        rounded: Int,
        sEntriesCount: Int,
        bestSummative: List<Triple<String, Int, Int>>,
        strongFormativeTopics: List<String>,
        dominantFormative: KktpLevel?
    ): String {
        if (sEntriesCount == 0 && strongFormativeTopics.isEmpty() && dominantFormative == null) {
            return "Belum ada capaian tercatat."
        }
        val topTopics = buildList {
            bestSummative.take(2).forEach { add(it.first) }
            if (isEmpty()) addAll(strongFormativeTopics.take(2))
        }.distinct()

        val topicPhrase = when (topTopics.size) {
            0 -> "materi pembelajaran yang telah dipelajari"
            1 -> "materi ${topTopics[0]}"
            else -> "materi ${topTopics[0]} serta ${topTopics[1]}"
        }

        return when {
            rounded >= 90 || (sEntriesCount == 0 && dominantFormative == KktpLevel.SANGAT_BERKEMBANG) ->
                "Menunjukkan penguasaan yang sangat baik dan konsisten pada $topicPhrase dengan sikap belajar yang mandiri serta aktif."
            rounded >= 80 || (sEntriesCount == 0 && dominantFormative == KktpLevel.BERKEMBANG_HARAPAN) ->
                "Menunjukkan penguasaan yang baik pada $topicPhrase serta mampu menyelesaikan tugas pembelajaran sesuai tujuan yang ditetapkan."
            rounded >= 70 ->
                "Menunjukkan pemahaman yang cukup baik pada $topicPhrase dan mulai percaya diri saat mengikuti aktivitas kelas."
            else ->
                "$firstName mulai menunjukkan perkembangan pada $topicPhrase dan aktif berusaha mengikuti arahan guru selama pembelajaran."
        }
    }

    private fun buildGuidanceCompetencyText(
        firstName: String,
        rounded: Int,
        sEntriesCount: Int,
        belowKktp: List<Triple<String, Int, Int>>,
        lowestSummative: List<Triple<String, Int, Int>>,
        bestSummative: List<Triple<String, Int, Int>>,
        needSupportFormativeTopics: List<String>,
        dominantFormative: KktpLevel?
    ): String {
        if (sEntriesCount == 0 && needSupportFormativeTopics.isEmpty() && dominantFormative == null) {
            return ""
        }

        val targetTopics = buildList {
            belowKktp.take(2).forEach { add(it.first) }
            if (isEmpty()) addAll(needSupportFormativeTopics.take(2))
            if (isEmpty() && lowestSummative.size > 1) {
                val lowest = lowestSummative.first()
                val highest = bestSummative.firstOrNull()
                if (highest != null && lowest.first != highest.first && lowest.second < 85) {
                    add(lowest.first)
                }
            }
        }.distinct()

        return when {
            belowKktp.isNotEmpty() || needSupportFormativeTopics.isNotEmpty() -> {
                val topicPhrase = when (targetTopics.size) {
                    0 -> "beberapa tujuan pembelajaran inti"
                    1 -> "materi ${targetTopics[0]}"
                    else -> "materi ${targetTopics[0]} dan ${targetTopics[1]}"
                }
                "Perlu bimbingan dan latihan terarah pada $topicPhrase agar ketercapaian kompetensi meningkat secara optimal."
            }
            targetTopics.isNotEmpty() -> {
                "Perlu penguatan latihan secara berkala pada materi ${targetTopics[0]} agar penguasaan semakin merata dan teliti."
            }
            rounded >= 90 -> {
                "Pertahankan semangat belajar $firstName dan kembangkan potensi melalui kegiatan pengayaan serta tantangan pemecahan masalah."
            }
            else -> {
                "Terus tingkatkan ketelitian, kemandirian belajar, dan partisipasi diskusi agar hasil capaian semakin optimal pada semester berikutnya."
            }
        }
    }

    private fun cleanCompetencyPhrase(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("^(SLM|STS|SAS|UH|PH|Tugas|Proyek|Formatif|Sumatif)\\s*[:\\-\\d]*\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
        return cleaned.ifBlank { raw.trim() }
    }
}
