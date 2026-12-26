package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.util.DocBlock
import com.example.util.MarkdownDocumentParser
import com.example.util.OfficialDocumentFormat

@Composable
fun FormattedDocumentContent(
    content: String,
    modifier: Modifier = Modifier,
    officialFormat: Boolean = false
) {
    val blocks = remember(content) { MarkdownDocumentParser.parse(content) }
    val baseFont = if (officialFormat) FontFamily.Serif else FontFamily.Default

    Column(modifier = modifier.fillMaxWidth()) {
        var inRightSig = false
        var idx = 0
        while (idx < blocks.size) {
            val block = blocks[idx]
            if (officialFormat && block is DocBlock.Paragraph && OfficialDocumentFormat.isLetterMetadataLine(block.text)) {
                inRightSig = false
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    while (idx < blocks.size) {
                        val b = blocks[idx]
                        val pair = if (b is DocBlock.Paragraph) OfficialDocumentFormat.splitLetterMetadata(b.text) else null
                        if (pair != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 1.dp)
                            ) {
                                Text(
                                    text = pair.first,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = baseFont),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(86.dp)
                                )
                                Text(
                                    text = ":",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = baseFont),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(12.dp)
                                )
                                Text(
                                    text = pair.second,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = baseFont,
                                        fontWeight = if (pair.first.equals("Hal", true) || pair.first.equals("Perihal", true)) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            idx++
                        } else {
                            break
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                continue
            }

            when (block) {
                is DocBlock.Divider -> {
                    inRightSig = false
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = if (officialFormat) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                    )
                }

                is DocBlock.Heading1 -> {
                    inRightSig = false
                    if (officialFormat) {
                        val isLampiran = OfficialDocumentFormat.isLampiranHeading(block.text)
                        val isCentered = !isLampiran && OfficialDocumentFormat.isCenteredDecreeHeading(block.text)
                        val needsUnderline = block.text.equals("SURAT TUGAS", true) ||
                            block.text.startsWith("SURAT KETERANGAN", true) ||
                            block.text.equals("SURAT DISPENSASI", true) ||
                            block.text.equals("SURAT KUASA", true) ||
                            block.text.equals("BERITA ACARA", true) ||
                            block.text.equals("MEMUTUSKAN", true) ||
                            block.text.equals("MENUGASKAN", true)
                        if (isLampiran) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = baseFont,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (needsUnderline) TextDecoration.Underline else TextDecoration.None
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                is DocBlock.Heading2 -> {
                    inRightSig = false
                    if (officialFormat) {
                        val isLampiran = OfficialDocumentFormat.isLampiranHeading(block.text)
                        val isCentered = !isLampiran && OfficialDocumentFormat.isCenteredDecreeHeading(block.text)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = baseFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }

                is DocBlock.Heading3 -> {
                    inRightSig = false
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = block.text,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = baseFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                is DocBlock.BulletItem -> {
                    inRightSig = false
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Text(
                            text = if (officialFormat) "-" else "•",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = baseFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (officialFormat) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = parseInlineBold(block.text),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = baseFont),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is DocBlock.NumberedItem -> {
                    inRightSig = false
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Text(
                            text = block.prefix,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = baseFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = parseInlineBold(block.text),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = baseFont),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is DocBlock.Paragraph -> {
                    val clean = block.text.replace("**", "").trim()
                    if (officialFormat && (OfficialDocumentFormat.isSignatureTriggerLine(clean) ||
                            OfficialDocumentFormat.isDatePlaceSignatureLine(clean))
                    ) {
                        inRightSig = true
                    }
                    if (officialFormat && inRightSig) {
                        if (clean.contains("(Tanda Tangan", ignoreCase = true)) {
                            Spacer(modifier = Modifier.height(32.dp))
                        } else {
                            val isNip = clean.startsWith("NIP.", ignoreCase = true) || clean.startsWith("NIP ", ignoreCase = true)
                            val isBoldName = !clean.contains(":") && !clean.startsWith("Kepala ", ignoreCase = true) && !isNip && block.text.contains("**")
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.weight(0.42f))
                                Text(
                                    text = clean,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = baseFont,
                                        fontWeight = if (isBoldName) FontWeight.Bold else FontWeight.Normal,
                                        textDecoration = if (isBoldName) TextDecoration.Underline else TextDecoration.None
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(0.58f)
                                        .padding(vertical = 1.dp)
                                )
                            }
                            if (isNip) {
                                Spacer(modifier = Modifier.height(8.dp))
                                inRightSig = false
                            }
                        }
                    } else {
                        Text(
                            text = parseInlineBold(block.text),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = baseFont),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }

                is DocBlock.Table -> {
                    inRightSig = false
                    Spacer(modifier = Modifier.height(8.dp))
                    MarkdownTablePreview(
                        headers = block.headers,
                        rows = block.rows,
                        officialFormat = officialFormat
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            idx++
        }
    }
}

@Composable
private fun MarkdownTablePreview(
    headers: List<String>,
    rows: List<List<String>>,
    officialFormat: Boolean = false
) {
    val colCount = headers.size.coerceAtLeast(1)
    val colWidth = if (colCount <= 2) 160.dp else 136.dp
    val borderColor = if (officialFormat) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outline
    }
    val headerBg = if (officialFormat) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    }
    val headerFg = if (officialFormat) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val fontFamily = if (officialFormat) FontFamily.Serif else FontFamily.Default
    val cornerRadius = if (officialFormat) 2.dp else 12.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(cornerRadius))
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(cornerRadius))
    ) {
        // Header row
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .background(headerBg)
        ) {
            headers.forEachIndexed { idx, header ->
                Text(
                    text = header.replace("**", ""),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = headerFg,
                    modifier = Modifier
                        .width(colWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
                if (idx < colCount - 1) {
                    Spacer(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(borderColor)
                    )
                }
            }
        }

        // Data rows
        rows.forEach { row ->
            HorizontalDivider(color = borderColor)
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                for (c in 0 until colCount) {
                    val cellText = row.getOrElse(c) { "" }
                    Text(
                        text = parseInlineBold(cellText),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .width(colWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                    if (c < colCount - 1) {
                        Spacer(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(borderColor)
                        )
                    }
                }
            }
        }
    }
}

private fun parseInlineBold(text: String): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            val start = text.indexOf("**", idx)
            if (start == -1) {
                append(text.substring(idx))
                break
            }
            if (start > idx) {
                append(text.substring(idx, start))
            }
            val end = text.indexOf("**", start + 2)
            if (end == -1) {
                append(text.substring(start + 2))
                break
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(text.substring(start + 2, end))
            }
            idx = end + 2
        }
    }
}
