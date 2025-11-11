package com.allcode.s3handler.service.linecounter

import org.apache.poi.openxml4j.opc.OPCPackage
import org.apache.poi.util.IOUtils
import org.apache.poi.xssf.eventusermodel.XSSFReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants

class ExcelLineCounter : LineCounterStrategy {
    override fun countLines(inputStream: InputStream): Int {
        IOUtils.setByteArrayMaxOverride(900_000_000)

        val tempFile = File.createTempFile("excel-line-counter", ".xlsx")
        FileOutputStream(tempFile).use { out -> inputStream.copyTo(out) }

        var totalRowCount = 0
        var pkg: OPCPackage? = null

        try {
            pkg = OPCPackage.open(tempFile)
            val reader = XSSFReader(pkg)
            val sheets = reader.sheetsData
            val factory = XMLInputFactory.newInstance()

            while (sheets.hasNext()) {
                sheets.next().use { sheetStream ->
                    val parser = factory.createXMLStreamReader(sheetStream)

                    var insideRow = false
                    var hasValueInRow = false

                    var insideInlineString = false
                    var insideT = false

                    var headerSkipped = false

                    while (parser.hasNext()) {
                        when (parser.next()) {
                            XMLStreamConstants.START_ELEMENT -> {
                                when (parser.localName) {
                                    "row" -> {
                                        insideRow = true
                                        hasValueInRow = false
                                        insideInlineString = false
                                        insideT = false
                                    }
                                    "v" -> {
                                        if (insideRow) hasValueInRow = true
                                    }
                                    "is" -> {
                                        if (insideRow) insideInlineString = true
                                    }
                                    "t" -> {
                                        if (insideRow && insideInlineString) insideT = true
                                    }
                                }
                            }
                            XMLStreamConstants.CHARACTERS -> {
                                if (insideRow && insideInlineString && insideT) {
                                    if (!parser.isWhiteSpace && parser.text?.trim()?.isNotEmpty() == true) {
                                        hasValueInRow = true
                                    }
                                }
                            }
                            XMLStreamConstants.END_ELEMENT -> {
                                when (parser.localName) {
                                    "t" -> insideT = false
                                    "is" -> {
                                        insideInlineString = false
                                        insideT = false
                                    }
                                    "row" -> {
                                        if (insideRow) {
                                            if (hasValueInRow) {
                                                if (!headerSkipped) {
                                                    headerSkipped = true
                                                } else {
                                                    totalRowCount++
                                                }
                                            }
                                            insideRow = false
                                            hasValueInRow = false
                                            insideInlineString = false
                                            insideT = false
                                        }
                                    }
                                }
                            }
                        }
                    }

                    parser.close()
                }
            }
        } finally {
            try { pkg?.close() } catch (_: Exception) {}
            try { if (!tempFile.delete()) tempFile.deleteOnExit() } catch (_: Exception) {}
        }

        return totalRowCount
    }
}
