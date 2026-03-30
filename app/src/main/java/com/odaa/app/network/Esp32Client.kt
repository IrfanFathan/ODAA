package com.odaa.app.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

/**
 * TCP client for communicating with an ESP32 microcontroller.
 * Manages a single reusable TCP socket connection with auto-reconnect on failure.
 */
class Esp32Client {

    companion object {
        private const val TAG = "Esp32Client"
        private const val CONNECT_TIMEOUT_MS = 3000
    }

    /**
     * Represents the current connection state.
     */
    sealed class ConnectionState {
        data object Disconnected : ConnectionState()
        data object Connecting : ConnectionState()
        data object Connected : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private val mutex = Mutex()

    private var currentIp: String? = null
    private var currentPort: Int? = null

    /**
     * Connect to the ESP32 at the given IP and port.
     * If already connected to the same address, does nothing.
     * If connected to a different address, disconnects first.
     */
    suspend fun connect(ip: String, port: Int) = withContext(Dispatchers.IO) {
        mutex.withLock {
            // Already connected to the same address
            if (socket?.isConnected == true && !socket!!.isClosed && currentIp == ip && currentPort == port) {
                return@withContext
            }

            // Disconnect existing connection if any
            disconnectInternal()

            _connectionState.value = ConnectionState.Connecting
            try {
                val newSocket = Socket()
                newSocket.connect(InetSocketAddress(ip, port), CONNECT_TIMEOUT_MS)
                newSocket.tcpNoDelay = true

                socket = newSocket
                writer = BufferedWriter(OutputStreamWriter(newSocket.getOutputStream(), Charsets.UTF_8))
                currentIp = ip
                currentPort = port

                _connectionState.value = ConnectionState.Connected
                Log.d(TAG, "Connected to ESP32 at $ip:$port")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to connect to ESP32 at $ip:$port", e)
                _connectionState.value = ConnectionState.Error("Connection failed: ${e.message}")
                disconnectInternal()
            }
        }
    }

    /**
     * Disconnect from the ESP32.
     */
    suspend fun disconnect() = withContext(Dispatchers.IO) {
        mutex.withLock {
            disconnectInternal()
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    /**
     * Send a JSON string to the ESP32.
     * Appends a newline delimiter so the ESP32 can detect message boundaries.
     * If the send fails, attempts one reconnect and retry.
     */
    suspend fun send(json: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            // Try sending
            if (trySend(json)) return@withContext true

            // Send failed — attempt reconnect if we have address info
            val ip = currentIp
            val port = currentPort
            if (ip == null || port == null) {
                _connectionState.value = ConnectionState.Error("No connection address configured")
                return@withContext false
            }

            Log.d(TAG, "Send failed, attempting reconnect to $ip:$port")
            disconnectInternal()
            _connectionState.value = ConnectionState.Connecting

            try {
                val newSocket = Socket()
                newSocket.connect(InetSocketAddress(ip, port), CONNECT_TIMEOUT_MS)
                newSocket.tcpNoDelay = true

                socket = newSocket
                writer = BufferedWriter(OutputStreamWriter(newSocket.getOutputStream(), Charsets.UTF_8))
                _connectionState.value = ConnectionState.Connected
                Log.d(TAG, "Reconnected to ESP32 at $ip:$port")

                // Retry send after reconnect
                if (trySend(json)) return@withContext true

                _connectionState.value = ConnectionState.Error("Send failed after reconnect")
                return@withContext false
            } catch (e: Exception) {
                Log.e(TAG, "Reconnect failed", e)
                _connectionState.value = ConnectionState.Error("Reconnect failed: ${e.message}")
                disconnectInternal()
                return@withContext false
            }
        }
    }

    /**
     * Attempt to write JSON + newline to the socket.
     * Returns true on success, false on failure.
     */
    private fun trySend(json: String): Boolean {
        return try {
            val w = writer ?: return false
            w.write(json)
            w.write("\n")
            w.flush()
            true
        } catch (e: Exception) {
            Log.e(TAG, "trySend failed", e)
            false
        }
    }

    /**
     * Internal disconnect — closes socket and writer without updating state.
     * Must be called while holding the mutex.
     */
    private fun disconnectInternal() {
        try {
            writer?.close()
        } catch (_: Exception) {}
        try {
            socket?.close()
        } catch (_: Exception) {}
        writer = null
        socket = null
    }

    /**
     * Clean up resources. Call from ViewModel.onCleared().
     */
    fun close() {
        try {
            writer?.close()
        } catch (_: Exception) {}
        try {
            socket?.close()
        } catch (_: Exception) {}
        writer = null
        socket = null
        _connectionState.value = ConnectionState.Disconnected
    }
}
