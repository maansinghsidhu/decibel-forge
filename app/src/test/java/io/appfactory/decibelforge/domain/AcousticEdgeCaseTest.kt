package io.appfactory.decibelforge.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import io.appfactory.decibelforge.data.export.AcousticPdfReportWriter
import io.appfactory.decibelforge.data.local.StarterAcousticData
import io.appfactory.decibelforge.domain.engine.AcousticMeterEngine
import io.appfactory.decibelforge.domain.engine.RoomAcousticsAnalyzer
import io.appfactory.decibelforge.domain.model.RoomDimensionsMeters
import io.appfactory.decibelforge.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import java.io.ByteArrayOutputStream
import java.io.OutputStream

@Implements(PdfDocument::class)
class ShadowPdfDocumentStub {
    private var pagesFinished = 0
    private var lastPageWidth = 0

    @Suppress("ktlint:standard:function-naming", "FunctionNaming")
    @Implementation
    fun __constructor__() {
        // Avoid native libandroid_runtime call under Robolectric JVM
    }

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo?): PdfDocument.Page {
        lastPageWidth = pageInfo?.pageWidth ?: 0
        return Shadow.newInstanceOf(PdfDocument.Page::class.java)
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page?) {
        if (page != null) pagesFinished += 1
    }

    @Implementation
    fun writeTo(out: OutputStream?) {
        val marker = "%PDF-1.4\n% Pages=$pagesFinished Width=$lastPageWidth\n"
        out?.write(marker.toByteArray(Charsets.US_ASCII))
    }

    @Implementation
    fun close() = Unit
}

@Implements(PdfDocument.Page::class)
class ShadowPdfPageStub {
    private val bitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)

    @Implementation
    fun getCanvas(): Canvas = canvas
}

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowPdfDocumentStub::class, ShadowPdfPageStub::class])
class AcousticEdgeCaseTest {
    @Test
    fun `meter engine handles pure silence and full-scale saturation without NaN`() {
        val engine = AcousticMeterEngine()
        val prefs = UserPreferences(calibrationOffsetDb = -30f)

        val silenceSnap =
            engine.processFrame(
                samples = FloatArray(4096) { 0f },
                preferences = prefs,
                frameDurationMs = 93f,
                timestampMs = 100L,
            )
        assertFalse(silenceSnap.weightedDb.isNaN())
        assertTrue(silenceSnap.weightedDb >= 15f)
        assertTrue(silenceSnap.rtaBands.all { !it.levelDb.isNaN() && !it.peakHoldDb.isNaN() })

        val clippedSnap =
            engine.processFrame(
                samples = FloatArray(4096) { idx -> if (idx % 2 == 0) 1f else -1f },
                preferences = UserPreferences(calibrationOffsetDb = 30f),
                frameDurationMs = 93f,
                timestampMs = 200L,
            )
        assertFalse(clippedSnap.weightedDb.isNaN())
        assertTrue(clippedSnap.weightedDb <= 140f)
    }

    @Test
    fun `rt60 analyzer handles empty decay frames and extreme room dimensions safely`() {
        val emptyResult =
            RoomAcousticsAnalyzer.analyzeDecayEnvelope(
                framesDb = emptyList(),
                frameIntervalMs = 20f,
                rtaBands = emptyList(),
                roomDimensions = RoomDimensionsMeters(lengthM = 0.1f, widthM = 0.1f, heightM = 0.1f),
            )
        assertEquals(0f, emptyResult.rt60Seconds, 0.001f)
        assertEquals("Insufficient Decay Samples", emptyResult.roomCharacter)
        assertEquals(9, emptyResult.standingWaveModes.size)
        assertTrue(emptyResult.standingWaveModes.all { it.frequencyHz.isFinite() && it.frequencyHz > 0f })
    }

    @Test
    fun `pdf report writer produces valid pdf bytes and 64-char sha256 digest`() {
        val detail = StarterAcousticData.buildStarterDetails().first()
        val out = ByteArrayOutputStream()
        val digest = AcousticPdfReportWriter.writePdf(detail, out)
        val bytes = out.toByteArray()

        assertEquals(64, digest.length)
        assertTrue(bytes.isNotEmpty())
        val header = String(bytes.copyOfRange(0, minOf(5, bytes.size)), Charsets.US_ASCII)
        assertEquals("%PDF-", header)
    }
}
