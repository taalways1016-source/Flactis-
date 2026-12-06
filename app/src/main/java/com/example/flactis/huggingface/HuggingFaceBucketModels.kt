package com.example.flactis.huggingface

data class BucketFileEntry(
    val path: String,
    val sizeBytes: Long,
    val xetHash: String,
    val isDownloaded: Boolean = false,
    val localBytes: Long = 0L,
    val verified: Boolean = false
)

data class DeviceHardwareStatus(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val freeStorageMb: Long,
    val primaryAbi: String,
    val storageSufficientForFullCheckpoint: Boolean
)

data class BucketInspectionReport(
    val bucketId: String = "tahaahmad4667/personal-speech-to-text-model-bucket",
    val isLiveSynced: Boolean = false,
    val totalSizeBytes: Long = 1_262_059_269L,
    val architecture: String = "Wav2Vec2ForCTC (wav2vec2-large-robust-ft-swbd-300h)",
    val dtype: String = "float32 (pytorch_model.bin, 1.26 GB)",
    val samplingRateHz: Int = 16000,
    val vocabTokens: List<String> = defaultVocabTokens(),
    val supportsUrduScript: Boolean = false,
    val canRunNativelyOnAndroid: Boolean = false,
    val compatibilitySummary: String = defaultCompatibilitySummary(),
    val files: List<BucketFileEntry> = defaultBucketFiles(),
    val readmeNote: String = "Fine-tuned from facebook/wav2vec2-large-robust-ft-swbd-300h (~1000 personal accent recordings).",
    val lastError: String? = null
) {
    companion object {
        fun defaultVocabTokens(): List<String> = listOf(
            "<pad>", "<s>", "</s>", "<unk>", "|",
            "E", "T", "O", "A", "I", "N", "H", "S", "R", "L", "D", "U", "Y", "W",
            "M", "C", "G", "F", "P", "B", "K", "'", "V", "J", "X", "Q", "Z"
        )

        fun defaultCompatibilitySummary(): String =
            "Inspected Bucket Report: Wav2Vec2ForCTC (24 layers, 1024 hidden dim, FP32 pytorch_model.bin = 1.26 GB, 16 kHz). " +
                "1) Direct Android Execution: Incompatible as raw PyTorch .bin (not GGML/TFLite/ONNX; Whisper.cpp cannot load Wav2Vec2). " +
                "2) Language Limit: vocab.json contains only 32 English CTC tokens (A–Z, '), so it cannot output Urdu script (اردو). " +
                "3) Recommended Integration: Run backend/hf_stt_server.py as a Secure Inference Proxy for your Hugging Face English accent model, with Android SpeechRecognizer handling Urdu script & offline fallback."

        fun defaultBucketFiles(): List<BucketFileEntry> = listOf(
            BucketFileEntry("README.md", 246L, "5ec62178"),
            BucketFileEntry("config.json", 1892L, "eadd3228"),
            BucketFileEntry("preprocessor_config.json", 212L, "aa5b9072"),
            BucketFileEntry("pytorch_model.bin", 1_262_054_897L, "fa9949fd"),
            BucketFileEntry("special_tokens_map.json", 85L, "3994994e"),
            BucketFileEntry("tokenizer_config.json", 471L, "87787ecc"),
            BucketFileEntry("vocab.json", 291L, "12a67b6b"),
            BucketFileEntry(".gitattributes", 1175L, "92f0f183")
        )
    }
}

enum class ModelDownloadPhase {
    IDLE, DOWNLOADING, PAUSED, VERIFIED, ERROR
}

data class ModelDownloadState(
    val activeFile: String = "",
    val phase: ModelDownloadPhase = ModelDownloadPhase.IDLE,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val message: String = "Ready to inspect or cache bucket files"
) {
    val progress: Float
        get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}
