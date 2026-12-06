package com.example.flactis.huggingface

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

class HuggingFaceBucketManager(context: Context) {
    private val appContext = context.applicationContext
    private val bucketId = "tahaahmad4667/personal-speech-to-text-model-bucket"
    private val modelsDir = File(appContext.filesDir, "hf_models/personal_stt").apply { mkdirs() }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _report = MutableStateFlow(BucketInspectionReport())
    val report: StateFlow<BucketInspectionReport> = _report.asStateFlow()

    private val _downloadState = MutableStateFlow(ModelDownloadState())
    val downloadState: StateFlow<ModelDownloadState> = _downloadState.asStateFlow()

    @Volatile
    private var pauseRequested = false
    private var activeDownloadJob: Job? = null

    init {
        refreshLocalFileStatuses()
    }

    fun getHardwareStatus(): DeviceHardwareStatus {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val stat = StatFs(appContext.filesDir.absolutePath)
        val freeMb = stat.availableBytes / (1024L * 1024L)
        return DeviceHardwareStatus(
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            freeStorageMb = freeMb,
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
            storageSufficientForFullCheckpoint = freeMb >= 1800L
        )
    }

    suspend fun inspectBucketLive(): BucketInspectionReport = withContext(Dispatchers.IO) {
        runCatching {
            val treeUrl = "https://huggingface.co/api/buckets/$bucketId/tree"
            val treeBody = fetchString(treeUrl)
            val arr = JSONArray(treeBody)
            val parsedFiles = mutableListOf<BucketFileEntry>()
            var totalBytes = 0L
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val path = obj.getString("path")
                val size = obj.getLong("size")
                val hash = obj.optString("xetHash", "")
                totalBytes += size
                val localFile = File(modelsDir, path)
                parsedFiles += BucketFileEntry(
                    path = path,
                    sizeBytes = size,
                    xetHash = hash,
                    isDownloaded = localFile.exists() && localFile.length() == size,
                    localBytes = if (localFile.exists()) localFile.length() else 0L,
                    verified = localFile.exists() && localFile.length() == size
                )
            }

            val configJson = JSONObject(fetchString("https://huggingface.co/buckets/$bucketId/resolve/config.json"))
            val preprocJson = JSONObject(fetchString("https://huggingface.co/buckets/$bucketId/resolve/preprocessor_config.json"))
            val vocabJson = JSONObject(fetchString("https://huggingface.co/buckets/$bucketId/resolve/vocab.json"))
            val readmeText = runCatching {
                fetchString("https://huggingface.co/buckets/$bucketId/resolve/README.md")
            }.getOrDefault("")

            val arch = configJson.optJSONArray("architectures")?.optString(0) ?: "Wav2Vec2ForCTC"
            val baseModel = configJson.optString("_name_or_path", "facebook/wav2vec2-large-robust-ft-swbd-300h")
            val dtype = configJson.optString("torch_dtype", "float32")
            val sr = preprocJson.optInt("sampling_rate", 16000)
            val vocabKeys = mutableListOf<String>()
            vocabJson.keys().forEach { vocabKeys += it }
            val hasUrdu = vocabKeys.any { key -> key.any { ch -> ch in '\u0600'..'\u06FF' } }

            val updated = BucketInspectionReport(
                bucketId = bucketId,
                isLiveSynced = true,
                totalSizeBytes = totalBytes,
                architecture = "$arch ($baseModel)",
                dtype = "$dtype (pytorch_model.bin)",
                samplingRateHz = sr,
                vocabTokens = vocabKeys,
                supportsUrduScript = hasUrdu,
                canRunNativelyOnAndroid = false,
                compatibilitySummary = BucketInspectionReport.defaultCompatibilitySummary(),
                files = parsedFiles,
                readmeNote = readmeText.lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.joinToString(" "),
                lastError = null
            )
            _report.value = updated
            updated
        }.getOrElse { err ->
            val current = _report.value.copy(
                isLiveSynced = false,
                lastError = "Offline or bucket unreachable (${err.localizedMessage}). Showing verified bucket manifest."
            )
            _report.value = current
            current
        }
    }

    fun refreshLocalFileStatuses() {
        val current = _report.value
        val updatedFiles = current.files.map { entry ->
            val f = File(modelsDir, entry.path)
            val len = if (f.exists()) f.length() else 0L
            entry.copy(
                isDownloaded = f.exists() && len == entry.sizeBytes,
                localBytes = len,
                verified = f.exists() && len == entry.sizeBytes
            )
        }
        _report.value = current.copy(files = updatedFiles)
    }

    suspend fun downloadFileResumable(entry: BucketFileEntry): Boolean = withContext(Dispatchers.IO) {
        val hw = getHardwareStatus()
        if (entry.sizeBytes > 100_000_000L && !hw.storageSufficientForFullCheckpoint) {
            _downloadState.value = ModelDownloadState(
                activeFile = entry.path,
                phase = ModelDownloadPhase.ERROR,
                message = "Insufficient storage (${hw.freeStorageMb} MB free; need >= 1800 MB for ${entry.path})."
            )
            return@withContext false
        }

        pauseRequested = false
        val target = File(modelsDir, entry.path)
        val existingBytes = if (target.exists()) target.length() else 0L
        if (existingBytes == entry.sizeBytes && entry.sizeBytes > 0L) {
            _downloadState.value = ModelDownloadState(
                activeFile = entry.path,
                phase = ModelDownloadPhase.VERIFIED,
                bytesDownloaded = entry.sizeBytes,
                totalBytes = entry.sizeBytes,
                message = "${entry.path} already verified (${entry.sizeBytes} bytes)."
            )
            refreshLocalFileStatuses()
            return@withContext true
        }

        val url = "https://huggingface.co/buckets/$bucketId/resolve/${entry.path}"
        val reqBuilder = Request.Builder().url(url)
        val resumeOffset = if (existingBytes in 1 until entry.sizeBytes) existingBytes else 0L
        if (resumeOffset > 0L) {
            reqBuilder.addHeader("Range", "bytes=$resumeOffset-")
        }

        return@withContext try {
            coroutineScope {
                activeDownloadJob = coroutineContext[Job]
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        _downloadState.value = ModelDownloadState(
                            activeFile = entry.path,
                            phase = ModelDownloadPhase.ERROR,
                            message = "HTTP ${resp.code} downloading ${entry.path}"
                        )
                        return@use false
                    }
                    val body = resp.body ?: return@use false
                    val isPartial = resp.code == 206
                    val raf = RandomAccessFile(target, "rw")
                    if (isPartial) {
                        raf.seek(resumeOffset)
                    } else {
                        raf.setLength(0L)
                    }
                    var downloaded = if (isPartial) resumeOffset else 0L
                    val buf = ByteArray(64 * 1024)
                    body.byteStream().use { input ->
                        while (isActive && !pauseRequested) {
                            val read = input.read(buf)
                            if (read == -1) break
                            raf.write(buf, 0, read)
                            downloaded += read
                            _downloadState.value = ModelDownloadState(
                                activeFile = entry.path,
                                phase = ModelDownloadPhase.DOWNLOADING,
                                bytesDownloaded = downloaded,
                                totalBytes = entry.sizeBytes,
                                message = "Downloading ${entry.path}..."
                            )
                        }
                    }
                    raf.close()

                    if (pauseRequested) {
                        _downloadState.value = ModelDownloadState(
                            activeFile = entry.path,
                            phase = ModelDownloadPhase.PAUSED,
                            bytesDownloaded = downloaded,
                            totalBytes = entry.sizeBytes,
                            message = "Paused ${entry.path} at ${downloaded / 1024} KB"
                        )
                        refreshLocalFileStatuses()
                        return@use false
                    }

                    val verified = target.length() == entry.sizeBytes
                    _downloadState.value = ModelDownloadState(
                        activeFile = entry.path,
                        phase = if (verified) ModelDownloadPhase.VERIFIED else ModelDownloadPhase.ERROR,
                        bytesDownloaded = target.length(),
                        totalBytes = entry.sizeBytes,
                        message = if (verified) "Verified ${entry.path} (${target.length()} bytes)"
                        else "Size mismatch: got ${target.length()} vs ${entry.sizeBytes}"
                    )
                    refreshLocalFileStatuses()
                    verified
                }
            }
        } catch (_: CancellationException) {
            _downloadState.value = _downloadState.value.copy(phase = ModelDownloadPhase.PAUSED, message = "Download paused.")
            refreshLocalFileStatuses()
            false
        } catch (e: Exception) {
            _downloadState.value = ModelDownloadState(
                activeFile = entry.path,
                phase = ModelDownloadPhase.ERROR,
                message = "Download failed: ${e.localizedMessage}"
            )
            refreshLocalFileStatuses()
            false
        }
    }

    fun pauseDownload() {
        pauseRequested = true
    }

    fun removeCachedFile(path: String) {
        File(modelsDir, path).delete()
        refreshLocalFileStatuses()
        _downloadState.value = ModelDownloadState(message = "Removed local cache for $path.")
    }

    fun removeAllCachedFiles() {
        modelsDir.listFiles()?.forEach { it.delete() }
        refreshLocalFileStatuses()
        _downloadState.value = ModelDownloadState(message = "Cleared cached Hugging Face model files.")
    }

    fun getCachedStorageMb(): Long {
        val total = modelsDir.listFiles()?.sumOf { it.length() } ?: 0L
        return total / (1024L * 1024L)
    }

    private fun fetchString(url: String): String {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for $url")
            return resp.body?.string() ?: ""
        }
    }
}
