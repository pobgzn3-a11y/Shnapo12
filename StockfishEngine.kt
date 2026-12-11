package com.example.chessai

import android.content.Context
import java.io.File
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.TimeUnit

/**
 * UCI bridge. Put a compatible Stockfish Android executable at:
 * app/src/main/assets/stockfish
 * It must match the device ABI and be executable after copying.
 */
class StockfishEngine(private val context: Context) {
    fun analyze(fen: String, depth: Int): String {
        return try {
            val engine = File(context.filesDir, "stockfish")
            if (!engine.exists()) {
                context.assets.open("stockfish").use { input ->
                    engine.outputStream().use { output -> input.copyTo(output) }
                }
                engine.setExecutable(true)
            }
            val process = ProcessBuilder(engine.absolutePath)
                .redirectErrorStream(true).start()
            val writer = OutputStreamWriter(process.outputStream)
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            fun send(command: String) { writer.write(command + "\n"); writer.flush() }
            send("uci")
            waitFor(reader, "uciok", 5000)
            send("isready")
            waitFor(reader, "readyok", 5000)
            send("position fen $fen")
            send("go depth $depth")
            val lines = mutableListOf<String>()
            val end = System.currentTimeMillis() + 30000
            while (System.currentTimeMillis() < end) {
                val line = reader.readLine() ?: break
                if (line.startsWith("info depth")) lines.add(line)
                if (line.startsWith("bestmove")) {
                    val best = line.substringAfter("bestmove").trim().substringBefore(" ")
                    val info = lines.lastOrNull() ?: ""
                    send("quit")
                    process.waitFor(2, TimeUnit.SECONDS)
                    return "أفضل نقلة: $best\n\nتفاصيل المحرك:\n$info"
                }
            }
            process.destroyForcibly()
            "انتهت مهلة التحليل. تحقق من ملف محرك Stockfish."
        } catch (e: Exception) {
            "تعذر تشغيل Stockfish: ${e.message}\n\nأضف ملف المحرك المناسب لمعمارية هاتفك إلى app/src/main/assets/stockfish."
        }
    }

    private fun waitFor(reader: BufferedReader, token: String, timeoutMs: Long) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            val line = reader.readLine() ?: break
            if (line.contains(token)) return
        }
        throw IllegalStateException("Engine handshake timeout: $token")
    }
}
