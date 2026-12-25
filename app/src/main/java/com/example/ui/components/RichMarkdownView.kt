package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle
import java.io.File

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Bullet(val text: String, val checked: Boolean? = null) : MdBlock
    data class Numbered(val number: String, val text: String) : MdBlock
    data class Blockquote(val text: String) : MdBlock
    data class ImageEmbed(val fileName: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

@Composable
fun RichMarkdownView(
    markdown: String,
    modifier: Modifier = Modifier,
    chartFileProvider: ((String) -> File)? = null,
    onImageClick: ((Any) -> Unit)? = null,
    maxBlocks: Int? = null,
    emptyText: String? = null
) {
    val palette = LocalGlassPalette.current
    val cleaned = remember(markdown) { stripYamlFrontmatter(markdown).trim() }

    if (cleaned.isEmpty()) {
        if (!emptyText.isNullOrBlank()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted,
                modifier = modifier
            )
        }
        return
    }

    val allBlocks = remember(cleaned) { parseMarkdownBlocks(cleaned) }
    val blocks = remember(allBlocks, maxBlocks) {
        if (maxBlocks != null && allBlocks.size > maxBlocks) allBlocks.take(maxBlocks) else allBlocks
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (maxBlocks != null) 6.dp else 10.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> HeadingBlock(block)
                is MdBlock.Paragraph -> Text(
                    text = formatInlineMarkdown(
                        text = block.text,
                        baseColor = palette.textSecondary,
                        strongColor = palette.textPrimary,
                        accentColor = Color.White,
                        codeBg = Color.White.copy(alpha = 0.09f)
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp
                    )
                )
                is MdBlock.Bullet -> BulletBlock(block)
                is MdBlock.Numbered -> NumberedBlock(block)
                is MdBlock.Blockquote -> BlockquoteBlock(block)
                is MdBlock.ImageEmbed -> ImageEmbedBlock(
                    fileName = block.fileName,
                    chartFileProvider = chartFileProvider,
                    onImageClick = onImageClick
                )
                is MdBlock.Table -> TableBlock(block)
                MdBlock.Divider -> HorizontalDivider(
                    color = Color.White.copy(alpha = 0.09f),
                    thickness = 0.8.dp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun HeadingBlock(block: MdBlock.Heading) {
    val palette = LocalGlassPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val style = when (block.level) {
            1 -> MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp
            )
            2 -> MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp
            )
            else -> MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = formatInlineMarkdown(
                text = block.text,
                baseColor = palette.textPrimary,
                strongColor = Color.White,
                accentColor = Color.White,
                codeBg = Color.White.copy(alpha = 0.1f)
            ),
            style = style,
            modifier = Modifier.padding(top = if (block.level == 1) 2.dp else 4.dp)
        )
        if (block.level == 1) {
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.12f),
                thickness = 0.8.dp
            )
        }
    }
}

@Composable
private fun BulletBlock(block: MdBlock.Bullet) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (block.checked != null) {
            Icon(
                imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                contentDescription = if (block.checked) "Completed" else "Pending",
                tint = if (block.checked) SemanticColors.Win else palette.textMuted,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.6f))
            )
        }
        Text(
            text = formatInlineMarkdown(
                text = block.text,
                baseColor = if (block.checked == true) palette.textMuted else palette.textSecondary,
                strongColor = palette.textPrimary,
                accentColor = Color.White,
                codeBg = Color.White.copy(alpha = 0.09f)
            ),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                lineHeight = 19.sp
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NumberedBlock(block: MdBlock.Numbered) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = block.number,
                style = TabularMonoStyle.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.textPrimary
            )
        }
        Text(
            text = formatInlineMarkdown(
                text = block.text,
                baseColor = palette.textSecondary,
                strongColor = palette.textPrimary,
                accentColor = Color.White,
                codeBg = Color.White.copy(alpha = 0.09f)
            ),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                lineHeight = 19.sp
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BlockquoteBlock(block: MdBlock.Blockquote) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .heightIn(min = 18.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.45f))
        )
        Text(
            text = formatInlineMarkdown(
                text = block.text,
                baseColor = palette.textSecondary,
                strongColor = palette.textPrimary,
                accentColor = Color.White,
                codeBg = Color.White.copy(alpha = 0.09f)
            ),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                fontStyle = FontStyle.Italic
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ImageEmbedBlock(
    fileName: String,
    chartFileProvider: ((String) -> File)?,
    onImageClick: ((Any) -> Unit)?
) {
    val palette = LocalGlassPalette.current
    val localFile = remember(fileName, chartFileProvider) {
        chartFileProvider?.invoke(fileName)?.takeIf(File::exists)
    }
    if (localFile != null) {
        AsyncImage(
            model = localFile,
            contentDescription = "Reference chart $fileName",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                .let { mod ->
                    if (onImageClick != null) mod.clickable { onImageClick(localFile) } else mod
                }
        )
    } else {
        val displayLabel = remember(fileName) {
            fileName
                .substringBeforeLast('.')
                .replace('-', ' ')
                .replace('_', ' ')
                .replaceFirstChar { it.uppercaseChar() }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = "Chart reference",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Reference chart • sync vault to preview",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TableBlock(block: MdBlock.Table) {
    val palette = LocalGlassPalette.current
    val scrollState = rememberScrollState()
    val colCount = block.headers.size.coerceAtLeast(1)
    val colWidths = remember(block) {
        List(colCount) { idx ->
            val maxLen = maxOf(
                block.headers.getOrNull(idx)?.length ?: 0,
                block.rows.maxOfOrNull { it.getOrNull(idx)?.length ?: 0 } ?: 0
            )
            when {
                maxLen <= 7 -> 68.dp
                maxLen <= 12 -> 94.dp
                maxLen <= 18 -> 122.dp
                else -> 168.dp
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .horizontalScroll(scrollState)
    ) {
        Column {
            // Header row
            Row(
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                block.headers.forEachIndexed { idx, header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = palette.textPrimary,
                        modifier = Modifier.width(colWidths[idx])
                    )
                }
            }
            block.rows.forEachIndexed { rIdx, row ->
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.07f),
                    thickness = 0.6.dp
                )
                Row(
                    modifier = Modifier
                        .background(if (rIdx % 2 == 1) Color.White.copy(alpha = 0.02f) else Color.Transparent)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(colCount) { idx ->
                        val cellText = row.getOrNull(idx).orEmpty()
                        val cellColor = when {
                            cellText.startsWith("+") && cellText.endsWith("R") -> SemanticColors.Win
                            cellText.startsWith("-") && cellText.endsWith("R") -> SemanticColors.Loss
                            else -> palette.textSecondary
                        }
                        Text(
                            text = formatInlineMarkdown(
                                text = cellText,
                                baseColor = cellColor,
                                strongColor = palette.textPrimary,
                                accentColor = Color.White,
                                codeBg = Color.White.copy(alpha = 0.09f)
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            modifier = Modifier.width(colWidths[idx])
                        )
                    }
                }
            }
        }
    }
}

private fun stripYamlFrontmatter(raw: String): String {
    val trimmed = raw.trimStart()
    if (!trimmed.startsWith("---")) return raw
    val lines = trimmed.lines()
    if (lines.first().trim() != "---") return raw
    val closingIdx = lines.drop(1).indexOfFirst { it.trim() == "---" }
    return if (closingIdx >= 0) {
        lines.drop(closingIdx + 2).joinToString("\n")
    } else {
        raw
    }
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.lines()
    val blocks = mutableListOf<MdBlock>()
    val headingRegex = Regex("^(#{1,6})\\s+(.*)$")
    val numberedRegex = Regex("^(\\d+)[.)]\\s+(.*)$")
    val checkboxRegex = Regex("^[-*+]\\s+\\[([ xX])]\\s+(.*)$")
    val bulletRegex = Regex("^[-*+]\\s+(.*)$")
    val embedOnlyRegex = Regex("^!\\[\\[([^\\]]+)]]$")
    val separatorRowRegex = Regex("^\\|?[\\s:\\-|]+\\|?$")

    var i = 0
    while (i < lines.size) {
        val line = lines[i].trim()
        if (line.isEmpty()) {
            i++
            continue
        }

        // Horizontal rule
        if (line == "---" || line == "***" || line == "___") {
            blocks += MdBlock.Divider
            i++
            continue
        }

        // Standalone image embed
        embedOnlyRegex.matchEntire(line)?.let { m ->
            blocks += MdBlock.ImageEmbed(m.groupValues[1].substringBefore('|').trim())
            i++
            continue
        }

        // Headings
        headingRegex.matchEntire(line)?.let { m ->
            blocks += MdBlock.Heading(m.groupValues[1].length.coerceAtMost(3), m.groupValues[2].trim())
            i++
            continue
        }

        // Markdown table
        if (line.contains("|") && i + 1 < lines.size && separatorRowRegex.matches(lines[i + 1].trim())) {
            val headers = splitTableRow(line)
            val rows = mutableListOf<List<String>>()
            i += 2
            while (i < lines.size) {
                val r = lines[i].trim()
                if (r.isEmpty() || !r.contains("|")) break
                rows += splitTableRow(r)
                i++
            }
            blocks += MdBlock.Table(headers, rows)
            continue
        }

        // Checkbox bullet
        checkboxRegex.matchEntire(line)?.let { m ->
            val checked = m.groupValues[1].equals("x", ignoreCase = true)
            val content = m.groupValues[2].trim()
            embedOnlyRegex.matchEntire(content)?.let { em ->
                blocks += MdBlock.ImageEmbed(em.groupValues[1].substringBefore('|').trim())
            } ?: run {
                blocks += MdBlock.Bullet(content, checked = checked)
            }
            i++
            continue
        }

        // Standard bullet (handles "- ![[image.webp]]" natively!)
        bulletRegex.matchEntire(line)?.let { m ->
            val content = m.groupValues[1].trim()
            embedOnlyRegex.matchEntire(content)?.let { em ->
                blocks += MdBlock.ImageEmbed(em.groupValues[1].substringBefore('|').trim())
            } ?: run {
                blocks += MdBlock.Bullet(content)
            }
            i++
            continue
        }

        // Numbered list
        numberedRegex.matchEntire(line)?.let { m ->
            blocks += MdBlock.Numbered(m.groupValues[1], m.groupValues[2].trim())
            i++
            continue
        }

        // Blockquote
        if (line.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines += lines[i].trim().removePrefix(">").trim()
                i++
            }
            blocks += MdBlock.Blockquote(quoteLines.joinToString(" "))
            continue
        }

        // Paragraph (group consecutive plain lines)
        val para = mutableListOf(line)
        i++
        while (i < lines.size) {
            val next = lines[i].trim()
            if (next.isEmpty() ||
                headingRegex.matches(next) ||
                bulletRegex.matches(next) ||
                numberedRegex.matches(next) ||
                embedOnlyRegex.matches(next) ||
                next.startsWith(">") ||
                next == "---" || next == "***" ||
                (next.contains("|") && i + 1 < lines.size && separatorRowRegex.matches(lines[i + 1].trim()))
            ) break
            para += next
            i++
        }
        blocks += MdBlock.Paragraph(para.joinToString(" "))
    }
    return blocks
}

private fun splitTableRow(line: String): List<String> =
    line.trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split("|")
        .map { it.trim() }

private fun formatInlineMarkdown(
    text: String,
    baseColor: Color,
    strongColor: Color,
    accentColor: Color,
    codeBg: Color
): AnnotatedString = buildAnnotatedString {
    val inlinePattern = Regex(
        """(\*\*(.+?)\*\*|__(.+?)__|`([^`]+)`|!\[\[([^\]]+)\]\]|\[\[([^\]]+)\]\]|\[([^\]]+)\]\(([^)]+)\)|(?<!\*)\*([^*]+)\*(?!\*))"""
    )
    var lastEnd = 0
    for (match in inlinePattern.findAll(text)) {
        if (match.range.first > lastEnd) {
            pushStyle(SpanStyle(color = baseColor))
            append(text.substring(lastEnd, match.range.first))
            pop()
        }
        when {
            match.groups[2] != null -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = strongColor))
                append(match.groupValues[2])
                pop()
            }
            match.groups[3] != null -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = strongColor))
                append(match.groupValues[3])
                pop()
            }
            match.groups[4] != null -> {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        background = codeBg,
                        color = strongColor
                    )
                )
                append(" ${match.groupValues[4]} ")
                pop()
            }
            match.groups[5] != null -> {
                val img = match.groupValues[5].substringBefore('|').trim()
                pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Medium))
                append(img.substringBeforeLast('.').replace('-', ' '))
                pop()
            }
            match.groups[6] != null -> {
                val inner = match.groupValues[6]
                val label = if (inner.contains('|')) inner.substringAfter('|') else inner.substringAfterLast('/')
                pushStyle(
                    SpanStyle(
                        color = accentColor,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline
                    )
                )
                append(label.trim())
                pop()
            }
            match.groups[7] != null -> {
                pushStyle(
                    SpanStyle(
                        color = accentColor,
                        textDecoration = TextDecoration.Underline
                    )
                )
                append(match.groupValues[7])
                pop()
            }
            match.groups[9] != null -> {
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor))
                append(match.groupValues[9])
                pop()
            }
        }
        lastEnd = match.range.last + 1
    }
    if (lastEnd < text.length) {
        pushStyle(SpanStyle(color = baseColor))
        append(text.substring(lastEnd))
        pop()
    }
}
