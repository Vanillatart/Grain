package com.grain.app

import java.io.OutputStream
import java.math.BigDecimal
import java.time.YearMonth
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportKind { XLSX, CSV, BACKUP }

const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

/**
 * Writes real .xlsx files with no third-party library: an .xlsx is just a zip of small XML files.
 * Sheets: Transactions, Monthly, Categories.
 */
object Exporter {

    // ---------- CSV ----------

    fun csv(txns: List<Txn>): String {
        val sb = StringBuilder("\uFEFF") // BOM so Excel reads UTF-8 correctly
        sb.append("Date,Type,Category,Amount,Note\n")
        txns.sortedWith(compareBy<Txn> { it.epochDay }.thenBy { it.id }).forEach {
            sb.append(it.date).append(',')
                .append(if (it.income) "Income" else "Expense").append(',')
                .append(q(it.category)).append(',')
                .append(plain(it.amount)).append(',')
                .append(q(it.note)).append('\n')
        }
        return sb.toString()
    }

    private fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
    private fun plain(v: Double) = BigDecimal.valueOf(v).toPlainString()

    // ---------- XLSX ----------

    private sealed class Cell {
        class S(val v: String, val style: Int = 0) : Cell()
        class N(val v: Double, val style: Int = 0) : Cell()
    }

    // style ids defined in STYLES below
    private const val BOLD = 1
    private const val DATE = 2
    private const val MONEY = 3
    private const val PERCENT = 4

    fun xlsx(out: OutputStream, txns: List<Txn>, currency: String) {
        val sorted = txns.sortedWith(compareBy<Txn> { it.epochDay }.thenBy { it.id })

        // Sheet 1: every transaction
        val s1 = mutableListOf<List<Cell>>()
        s1.add(listOf("Date", "Type", "Category", "Amount ($currency)", "Note").map { Cell.S(it, BOLD) })
        sorted.forEach {
            s1.add(
                listOf(
                    Cell.N((it.epochDay + 25569).toDouble(), DATE), // Excel serial date
                    Cell.S(if (it.income) "Income" else "Expense"),
                    Cell.S(it.category),
                    Cell.N(it.amount, MONEY),
                    Cell.S(it.note)
                )
            )
        }

        // Sheet 2: per month
        val s2 = mutableListOf<List<Cell>>()
        s2.add(listOf("Month", "Income", "Expenses", "Net").map { Cell.S(it, BOLD) })
        sorted.groupBy { YearMonth.from(it.date) }.toSortedMap().forEach { (ym, l) ->
            val inc = l.filter { it.income }.sumOf { it.amount }
            val exp = l.filter { !it.income }.sumOf { it.amount }
            s2.add(listOf(Cell.S(ym.toString()), Cell.N(inc, MONEY), Cell.N(exp, MONEY), Cell.N(inc - exp, MONEY)))
        }

        // Sheet 3: expenses by category (all time)
        val s3 = mutableListOf<List<Cell>>()
        s3.add(listOf("Category", "Total spent", "Entries", "Share").map { Cell.S(it, BOLD) })
        val exp = sorted.filter { !it.income }
        val totalExp = exp.sumOf { it.amount }
        exp.groupBy { it.category }
            .map { (k, v) -> Triple(k, v.sumOf { it.amount }, v.size) }
            .sortedByDescending { it.second }
            .forEach { (k, sum, n) ->
                s3.add(
                    listOf(
                        Cell.S(k), Cell.N(sum, MONEY), Cell.N(n.toDouble()),
                        Cell.N(if (totalExp > 0) sum / totalExp else 0.0, PERCENT)
                    )
                )
            }

        val zip = ZipOutputStream(out)
        fun put(name: String, content: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        put("[Content_Types].xml", CONTENT_TYPES)
        put("_rels/.rels", ROOT_RELS)
        put("xl/workbook.xml", WORKBOOK)
        put("xl/_rels/workbook.xml.rels", WORKBOOK_RELS)
        put("xl/styles.xml", STYLES)
        put("xl/worksheets/sheet1.xml", sheet(s1, listOf(14, 10, 18, 16, 40)))
        put("xl/worksheets/sheet2.xml", sheet(s2, listOf(12, 16, 16, 16)))
        put("xl/worksheets/sheet3.xml", sheet(s3, listOf(20, 16, 10, 10)))
        zip.finish()
        zip.flush()
    }

    private fun col(i: Int): String {
        var n = i
        val sb = StringBuilder()
        do {
            sb.insert(0, ('A' + n % 26))
            n = n / 26 - 1
        } while (n >= 0)
        return sb.toString()
    }

    private fun esc(s: String): String {
        val sb = StringBuilder()
        for (ch in s) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch.code < 32 && ch != '\n' && ch != '\t' -> {} // illegal in XML 1.0
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun sheet(rows: List<List<Cell>>, widths: List<Int>): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        sb.append("<sheetViews><sheetView workbookViewId=\"0\">")
        sb.append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
        sb.append("</sheetView></sheetViews>")
        sb.append("<cols>")
        widths.forEachIndexed { i, w ->
            sb.append("<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$w\" customWidth=\"1\"/>")
        }
        sb.append("</cols><sheetData>")
        rows.forEachIndexed { r, cells ->
            sb.append("<row r=\"${r + 1}\">")
            cells.forEachIndexed { c, cell ->
                val ref = col(c) + (r + 1)
                when (cell) {
                    is Cell.S -> sb.append("<c r=\"$ref\" s=\"${cell.style}\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(esc(cell.v)).append("</t></is></c>")
                    is Cell.N -> sb.append("<c r=\"$ref\" s=\"${cell.style}\"><v>")
                        .append(BigDecimal.valueOf(cell.v).toPlainString()).append("</v></c>")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private const val NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val NS_PKG_REL = "http://schemas.openxmlformats.org/package/2006/relationships"
    private const val HDR = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"

    private const val CONTENT_TYPES = HDR +
        "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
        "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
        "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
        "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet3.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
        "</Types>"

    private const val ROOT_RELS = HDR +
        "<Relationships xmlns=\"$NS_PKG_REL\">" +
        "<Relationship Id=\"rId1\" Type=\"$NS_REL/officeDocument\" Target=\"xl/workbook.xml\"/>" +
        "</Relationships>"

    private const val WORKBOOK = HDR +
        "<workbook xmlns=\"$NS_MAIN\" xmlns:r=\"$NS_REL\"><sheets>" +
        "<sheet name=\"Transactions\" sheetId=\"1\" r:id=\"rId1\"/>" +
        "<sheet name=\"Monthly\" sheetId=\"2\" r:id=\"rId2\"/>" +
        "<sheet name=\"Categories\" sheetId=\"3\" r:id=\"rId3\"/>" +
        "</sheets></workbook>"

    private const val WORKBOOK_RELS = HDR +
        "<Relationships xmlns=\"$NS_PKG_REL\">" +
        "<Relationship Id=\"rId1\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
        "<Relationship Id=\"rId2\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet2.xml\"/>" +
        "<Relationship Id=\"rId3\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet3.xml\"/>" +
        "<Relationship Id=\"rId4\" Type=\"$NS_REL/styles\" Target=\"styles.xml\"/>" +
        "</Relationships>"

    private const val STYLES = HDR +
        "<styleSheet xmlns=\"$NS_MAIN\">" +
        "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"yyyy\\-mm\\-dd\"/></numFmts>" +
        "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>" +
        "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>" +
        "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill>" +
        "<fill><patternFill patternType=\"gray125\"/></fill></fills>" +
        "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>" +
        "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
        "<cellXfs count=\"5\">" +
        "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
        "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>" +
        "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "<xf numFmtId=\"10\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "</cellXfs>" +
        "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
        "</styleSheet>"
}
