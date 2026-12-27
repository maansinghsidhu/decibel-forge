package io.appfactory.decibelforge.data.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import io.appfactory.decibelforge.domain.engine.FftProcessor
import io.appfactory.decibelforge.domain.engine.SimulatedAcousticEngine
import io.appfactory.decibelforge.domain.model.SignalSourceMode
import io.appfactory.decibelforge.domain.model.SimulationProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

data class AudioFrame(
    val samples: FloatArray,
    val actualSourceMode: SignalSourceMode,
    val frameDurationMs: Float,
    val timestampMs: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioFrame) return false
        return samples.contentEquals(other.samples) &&
            actualSourceMode == other.actualSourceMode &&
            frameDurationMs == other.frameDurationMs &&
            timestampMs == other.timestampMs
    }

    override fun hashCode(): Int {
        var result = samples.contentHashCode()
        result = 31 * result + actualSourceMode.hashCode()
        result = 31 * result + frameDurationMs.hashCode()
        result = 31 * result + timestampMs.hashCode()
        return result
    }
}

interface AudioCaptureSource {
    fun hasMicrophonePermission(): Boolean

    fun observeFrames(requestedMode: SignalSourceMode, simulationProfile: SimulationProfile): Flow<AudioFrame>
}

/**
 * Streams 44.1 kHz 16-bit mono PCM frames from Android's AudioRecord hardware,
 * gracefully falling back to [SimulatedAcousticEngine] when permission is absent,
 * hardware initialization fails (e.g. headless CI/emulator), or Lab Signal Gen is active.
 */
class AndroidAudioRecordSource(
    private val context: Context,
    private val simulator: SimulatedAcousticEngine = SimulatedAcousticEngine(),
) : AudioCaptureSource {
    override fun hasMicrophonePermission(): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    override fun observeFrames(
        requestedMode: SignalSourceMode,
        simulationProfile: SimulationProfile,
    ): Flow<AudioFrame> = flow {
        if (requestedMode == SignalSourceMode.SIMULATED || !hasMicrophonePermission()) {
            emitSimulatedStream(simulationProfile)
            return@flow
        }

        val audioRecord = createAudioRecord()
        if (audioRecord == null) {
            emitSimulatedStream(simulationProfile)
            return@flow
        }

        val hardwareFailed = streamMicrophoneFrames(audioRecord)
        if (hardwareFailed && currentCoroutineContext().isActive) {
            emitSimulatedStream(simulationProfile)
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun kotlinx.coroutines.flow.FlowCollector<AudioFrame>.streamMicrophoneFrames(
        audioRecord: AudioRecord,
    ): Boolean {
        val pcmBuffer = ShortArray(FRAME_SIZE)
        var hardwareFailed = false
        try {
            runCatching {
                audioRecord.startRecording()
                if (audioRecord.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    hardwareFailed = true
                } else {
                    while (currentCoroutineContext().isActive) {
                        val readCount = audioRecord.read(pcmBuffer, 0, FRAME_SIZE)
                        if (readCount > 0) {
                            val normalized =
                                FloatArray(FRAME_SIZE) { i ->
                                    if (i < readCount) pcmBuffer[i] / 32768.0f else 0f
                                }
                            emit(
                                AudioFrame(
                                    samples = normalized,
                                    actualSourceMode = SignalSourceMode.MICROPHONE,
                                    frameDurationMs = (readCount * 1000f) / SAMPLE_RATE_HZ,
                                    timestampMs = System.currentTimeMillis(),
                                ),
                            )
                        } else if (
                            readCount == AudioRecord.ERROR_DEAD_OBJECT ||
                            readCount == AudioRecord.ERROR_INVALID_OPERATION
                        ) {
                            hardwareFailed = true
                            break
                        } else {
                            delay(SIMULATED_FRAME_DELAY_MS)
                        }
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                hardwareFailed = true
            }
        } finally {
            runCatching {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
                audioRecord.release()
            }
        }
        return hardwareFailed
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<AudioFrame>.emitSimulatedStream(
        profile: SimulationProfile,
    ) {
        var frameIdx = 0
        while (currentCoroutineContext().isActive) {
            val samples = simulator.generateFrame(profile, frameIdx, FRAME_SIZE)
            emit(
                AudioFrame(
                    samples = samples,
                    actualSourceMode = SignalSourceMode.SIMULATED,
                    frameDurationMs = SIMULATED_FRAME_DELAY_MS.toFloat(),
                    timestampMs = System.currentTimeMillis(),
                ),
            )
            frameIdx += 1
            delay(SIMULATED_FRAME_DELAY_MS)
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(): AudioRecord? = runCatching {
        val minBuf =
            AudioRecord.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        if (minBuf <= 0) return null
        val bufferBytes = maxOf(minBuf * 2, FRAME_SIZE * 2 * 2)
        val source = MediaRecorder.AudioSource.UNPROCESSED
        val candidate =
            AudioRecord(
                source,
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferBytes,
            )
        if (candidate.state == AudioRecord.STATE_INITIALIZED) {
            candidate
        } else {
            candidate.release()
            val micFallback =
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes,
                )
            if (micFallback.state == AudioRecord.STATE_INITIALIZED) {
                micFallback
            } else {
                micFallback.release()
                null
            }
        }
    }.getOrNull()

    companion object {
        private const val SAMPLE_RATE_HZ = FftProcessor.DEFAULT_SAMPLE_RATE_HZ
        private const val FRAME_SIZE = FftProcessor.DEFAULT_FFT_SIZE
        private const val SIMULATED_FRAME_DELAY_MS = 93L
    }
}
