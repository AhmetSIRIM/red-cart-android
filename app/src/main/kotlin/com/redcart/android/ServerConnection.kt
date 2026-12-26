package com.redcart.android

import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.random.Random
import org.bloodlang.ui.BloodView

/**
 * Carries what the shop asks to the server at [address], and the answers back.
 *
 * Each request waits on a thread of its own, so nothing waits on the one that draws. What requests and answers say is
 * known only to the shop. A connection outlives an activity that Android recreates: a request goes on meanwhile, and its
 * answer goes to the shop of the new activity.
 */
class ServerConnection(address: String) {
    /** What the shop calls this connection by. Random, because an activity may still know a number from an earlier process. */
    val number = Random.nextInt()

    private val address = address.toByteArray()
    private val threads = Executors.newCachedThreadPool()
    private val running = mutableSetOf<ByteBuffer>()

    /** Answers that hold for the whole visit, so that a new activity has the products at once. */
    private val lasting = mutableMapOf<ByteBuffer, ByteArray>()
    private var shop: BloodView? = null
    private var isClosed = false

    init {
        connections[number] = this
    }

    /** Sends the answers to [shop] from now on. */
    @Synchronized
    fun attach(shop: BloodView) {
        this.shop = shop
    }

    /** Android may attach the view of a new activity before it detaches [shop], which then has nothing to say here. */
    @Synchronized
    fun detach(shop: BloodView) {
        if (this.shop === shop) this.shop = null
    }

    /** Forgets everything. A request that still waits ends on its own, and nobody hears of its answer. */
    @Synchronized
    fun close() {
        isClosed = true
        shop = null
        connections.remove(number)
        threads.shutdown()
    }

    @Synchronized
    private fun ask(request: ByteBuffer) {
        if (isClosed) return
        lasting[request]?.let { answer(it); return }
        // The answer to the first of two equal requests is the answer to both.
        if (!running.add(request)) return
        threads.execute {
            // Without an answer the reader would wait forever. A crash at least says why.
            val answer = checkNotNull(fetch(address, request.array())) { "the shop's library returned no answer" }
            finish(request, answer)
        }
    }

    @Synchronized
    private fun finish(request: ByteBuffer, answer: ByteArray) {
        running -= request
        if (answer[0] == LASTING) lasting[request] = answer
        answer(answer)
    }

    /** An answer that finds no shop is lost. The next shop asks again. */
    private fun answer(answer: ByteArray) {
        shop?.postEvent(ANSWER_EVENT, answer)
    }

    companion object {
        /** This must match the constant of the same name in `entry.blood`. */
        private const val ANSWER_EVENT = -5

        /** The first byte of an answer that holds for the whole visit, as `server.blood` writes it. */
        private const val LASTING: Byte = 1
        private val connections = ConcurrentHashMap<Int, ServerConnection>()

        /** Nothing when it was closed, or when Android has stopped the app since. */
        fun stillOpen(number: Int): ServerConnection? = connections[number]

        /** The library calls this on the thread that draws, where a shop of a closed activity may still have a last wish. */
        @JvmStatic
        fun ask(number: Int, request: ByteArray) {
            connections[number]?.ask(ByteBuffer.wrap(request))
        }

        /** Asks the server at [address] and waits for the answer. Nothing only when the library itself fails. */
        @JvmStatic
        private external fun fetch(address: ByteArray, request: ByteArray): ByteArray?
    }
}
