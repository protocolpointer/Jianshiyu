package com.fatloss.diary.data

import org.w3c.dom.Element
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * 最小化的 xlsx 读取：只取第一个工作表，返回二维字符串。
 *
 * xlsx 本质是 zip 包里的 XML，用 JDK 自带的 zip + DOM 就能读，
 * 不必引入 Apache POI —— 那个库给 Android 用要十几 MB，还会撑爆方法数。
 * 已知限制：只读第一张表、不处理公式（读缓存值）、不处理合并单元格。
 */
object XlsxReader {

    private const val SHARED_STRINGS = "xl/sharedStrings.xml"
    private const val SHEET_PREFIX = "xl/worksheets/sheet"

    fun readFirstSheet(input: InputStream): List<List<String>> {
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                val wanted = name == SHARED_STRINGS ||
                    (name.startsWith(SHEET_PREFIX) && name.endsWith(".xml"))
                if (wanted && !entry.isDirectory) {
                    entries[name] = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val shared = entries[SHARED_STRINGS]?.let { parseSharedStrings(it) } ?: emptyList()
        val sheetPath = entries.keys
            .filter { it.startsWith(SHEET_PREFIX) }
            .minByOrNull { it }
            ?: return emptyList()

        return parseSheet(entries.getValue(sheetPath), shared)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val doc = parse(bytes)
        val nodes = doc.getElementsByTagName("si")
        val result = ArrayList<String>(nodes.length)
        for (i in 0 until nodes.length) {
            val si = nodes.item(i) as? Element ?: continue
            val texts = si.getElementsByTagName("t")
            val builder = StringBuilder()
            for (j in 0 until texts.length) {
                builder.append(texts.item(j).textContent.orEmpty())
            }
            result.add(builder.toString())
        }
        return result
    }

    private fun parseSheet(bytes: ByteArray, shared: List<String>): List<List<String>> {
        val doc = parse(bytes)
        val rowNodes = doc.getElementsByTagName("row")
        val rows = ArrayList<List<String>>()

        for (i in 0 until rowNodes.length) {
            val rowElement = rowNodes.item(i) as? Element ?: continue
            val cellNodes = rowElement.getElementsByTagName("c")
            val cells = HashMap<Int, String>()

            for (j in 0 until cellNodes.length) {
                val cell = cellNodes.item(j) as? Element ?: continue
                val ref = cell.getAttribute("r")
                val columnIndex = columnIndex(ref)
                if (columnIndex < 0) continue

                val type = cell.getAttribute("t")
                val value = when (type) {
                    "s" -> {
                        // 共享字符串：<v> 里是索引
                        val index = cell.getElementsByTagName("v")
                            .item(0)?.textContent?.trim()?.toIntOrNull()
                        if (index != null && index in shared.indices) shared[index] else ""
                    }
                    "inlineStr" -> {
                        val texts = cell.getElementsByTagName("t")
                        buildString {
                            for (k in 0 until texts.length) append(texts.item(k).textContent.orEmpty())
                        }
                    }
                    "str" -> cell.getElementsByTagName("v").item(0)?.textContent.orEmpty()
                    else -> cell.getElementsByTagName("v").item(0)?.textContent.orEmpty()
                }
                if (value.isNotBlank()) cells[columnIndex] = value.trim()
            }

            if (cells.isEmpty()) continue
            val width = (cells.keys.maxOrNull() ?: 0) + 1
            rows.add((0 until width).map { cells[it].orEmpty() })
        }
        return rows
    }

    /** "B12" -> 1；解析失败返回 -1。 */
    internal fun columnIndex(ref: String): Int {
        if (ref.isEmpty()) return -1
        var index = 0
        var seenLetter = false
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                index = index * 26 + (ch - 'A' + 1)
                seenLetter = true
            } else if (ch in 'a'..'z') {
                index = index * 26 + (ch - 'a' + 1)
                seenLetter = true
            } else {
                break
            }
        }
        return if (seenLetter) index - 1 else -1
    }

    private fun parse(bytes: ByteArray): org.w3c.dom.Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
            // 关掉外部实体，防止恶意表格做 XXE。
            // 不同厂商的解析器支持的特性集不一样，设不上不能影响正常解析。
            runCatching {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
            runCatching {
                setFeature("http://xml.org/sax/features/external-general-entities", false)
            }
            runCatching {
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            }
        }
        return factory.newDocumentBuilder().parse(bytes.inputStream())
    }
}
