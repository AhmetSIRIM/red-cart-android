package com.redcart.android.devicetests

import android.util.Log
import java.io.BufferedReader
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Stands in for the product server, on the device itself, and gives the [RecordedAnswers].
 *
 * A stub: it repeats what was recorded, and says that it does not sell anything else. [behave] can make it a bad server.
 */
class StubServer : AutoCloseable {
    enum class Behavior {
        ANSWERS,

        /** Lets the answer drip, so that the app goes on waiting until the server behaves otherwise. */
        STALLS,
        KEEPS_SILENT,
        FAILS,
    }

    @Volatile
    private var behaviorTo: (String) -> Behavior = { Behavior.ANSWERS }

    /** Treats the requests that contain [part] so from now on, those it has kept waiting included, and answers all others. */
    fun behave(behavior: Behavior, part: String = "") {
        behaviorTo = { if (part in it) behavior else Behavior.ANSWERS }
    }

    /** The app of the device tests has this address built in. */
    private val door = ServerSocket().apply {
        // The server of the test before may have left the port only just now.
        reuseAddress = true
        bind(InetSocketAddress("127.0.0.1", PORT))
    }

    init {
        thread(name = "stub-server", isDaemon = true) { receive() }
    }

    private fun receive() {
        while (true) {
            val visitor = try {
                door.accept()
            } catch (_: IOException) {
                return // The door is closed.
            }
            thread(name = "stub-server-answer", isDaemon = true) {
                try {
                    visitor.use(::serve)
                } catch (e: IOException) {
                    // The app may stop at any time, and some tests stop it on purpose.
                    Log.w("StubServer", "a request ended early", e)
                }
            }
        }
    }

    private fun serve(visitor: Socket) {
        val request = visitor.getInputStream().bufferedReader().readRequest() ?: return
        while (behaviorTo(request) == Behavior.KEEPS_SILENT && !door.isClosed) Thread.sleep(POLL)
        val answer = RecordedAnswers.answerTo(request)
        val (status, body) = when {
            behaviorTo(request) == Behavior.FAILS -> "500 Internal Server Error" to ""
            answer == null -> "404 Not Found" to NOT_SOLD
            else -> "200 OK" to answer
        }
        visitor.getOutputStream().run {
            write("HTTP/1.1 $status\r\nContent-Type: application/json\r\nTransfer-Encoding: chunked\r\nConnection: close\r\n\r\n".toByteArray())
            while (behaviorTo(request) == Behavior.STALLS && !door.isClosed) {
                // JSON may begin with any number of spaces.
                writeChunk(" ".toByteArray())
                Thread.sleep(DRIP)
            }
            if (body.isNotEmpty()) writeChunk(body.toByteArray())
            write("0\r\n\r\n".toByteArray())
        }
    }

    private fun OutputStream.writeChunk(bytes: ByteArray) = write("${bytes.size.toString(16)}\r\n".toByteArray() + bytes + "\r\n".toByteArray())

    /** The request as [RecordedAnswers] names it. Nothing when the app hung up before it said anything. */
    private fun BufferedReader.readRequest(): String? {
        val (method, target) = readLine()?.split(' ') ?: return null
        val heads = generateSequence { readLine() }.takeWhile { it.isNotEmpty() }.toList()
        val length = heads.firstOrNull { it.startsWith("content-length:", ignoreCase = true) }?.substringAfter(':')?.trim()?.toInt() ?: return "$method $target"
        val body = CharArray(length)
        // What the app sends is plain ASCII, so every byte is a character.
        var read = 0
        while (read < length) read += read(body, read, length - read).also { if (it < 0) return null }
        return "$method $target ${String(body)}"
    }

    override fun close() = door.close()

    private companion object {
        const val PORT = 8002

        /** As the product server says it. */
        const val NOT_SOLD = """{"code":1404,"message":"not sold"}"""
        const val POLL = 20L
        const val DRIP = 100L
    }
}
