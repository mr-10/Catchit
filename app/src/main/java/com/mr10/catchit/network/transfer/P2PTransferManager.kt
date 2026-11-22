package com.mr10.catchit.network.transfer

import android.util.Log
import kotlinx.coroutines.*
import java.io.*
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileChannel
import java.security.MessageDigest

class P2PTransferManager {
    private val TAG = "P2PTransfer"
    private val TCP_PORT = 50000
    private val BUFFER_SIZE = 65536 // 64KB

    private fun calculateMD5(file: File): String {
        val digest = MessageDigest.getInstance("MD5")
        val buffer = ByteArray(8192)
        FileInputStream(file).use { inputStream ->
            var bytesRead: Int
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    // --- SENDER (CLIENT) ---
    suspend fun sendFile(
        file: File,
        ip: String,
        onProgress: (Long, Long) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = Socket()
            socket.tcpNoDelay = true
            socket.sendBufferSize = 128 * 1024
            socket.connect(InetSocketAddress(ip, TCP_PORT), 5000)

            val outputStream = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
            val fileChannel = FileInputStream(file).channel
            val fileSize = file.length()
            val md5 = calculateMD5(file)

            // 1. Handshake
            outputStream.writeUTF(file.name)
            outputStream.writeLong(fileSize)
            outputStream.writeUTF(md5)
            outputStream.flush()

            Log.d(TAG, "Starting zero-copy transfer for ${file.name} ($fileSize bytes)")

            // 2. Zero-Copy Transfer
            val socketChannel = java.nio.channels.Channels.newChannel(outputStream)
            var position = 0L
            while (position < fileSize) {
                val transferred = fileChannel.transferTo(position, fileSize - position, socketChannel)
                position += transferred
                onProgress(position, fileSize)
            }
            outputStream.flush()
            
            // 3. Wait for completion ACK
            val ack = socket.getInputStream().read()
            if (ack == 1) {
                Log.d(TAG, "Transfer completed and verified for ${file.name}")
                true
            } else {
                Log.e(TAG, "Transfer failed verification for ${file.name}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Send error: ${e.message}")
            false
        } finally {
            socket?.close()
        }
    }

    // --- RECEIVER (SERVER) ---
    private var serverJob: Job? = null
    private val serverScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun startServer(saveDir: File, onFileReceived: (File) -> Unit) {
        serverJob = serverScope.launch {
            val serverSocket = ServerSocket(TCP_PORT)
            serverSocket.reuseAddress = true
            Log.d(TAG, "P2P Server started on port $TCP_PORT")

            while (isActive) {
                try {
                    val clientSocket = serverSocket.accept()
                    launch { handleIncomingConnection(clientSocket, saveDir, onFileReceived) }
                } catch (e: Exception) {
                    if (isActive) Log.e(TAG, "Server accept error: ${e.message}")
                }
            }
            serverSocket.close()
        }
    }

    fun stopServer() {
        serverJob?.cancel()
    }

    private suspend fun handleIncomingConnection(
        socket: Socket,
        saveDir: File,
        onFileReceived: (File) -> Unit
    ) = withContext(Dispatchers.IO) {
        try {
            socket.tcpNoDelay = true
            val inputStream = DataInputStream(BufferedInputStream(socket.getInputStream()))
            
            // 1. Handshake
            val fileName = inputStream.readUTF()
            val fileSize = inputStream.readLong()
            val expectedMD5 = inputStream.readUTF()
            
            if (!saveDir.exists()) saveDir.mkdirs()
            val targetFile = File(saveDir, fileName)
            
            Log.d(TAG, "Receiving $fileName ($fileSize bytes)")

            // 2. Optimized Reception
            val fileOutputStream = FileOutputStream(targetFile)
            val buffer = ByteArray(BUFFER_SIZE)
            var totalReceived = 0L
            
            while (totalReceived < fileSize) {
                val bytesRead = inputStream.read(buffer)
                if (bytesRead == -1) break
                fileOutputStream.write(buffer, 0, bytesRead)
                totalReceived += bytesRead
            }
            fileOutputStream.close()
            
            // 3. Verify Checksum
            val actualMD5 = calculateMD5(targetFile)
            if (actualMD5 == expectedMD5) {
                Log.d(TAG, "Checksum verified for $fileName")
                // 4. Send completion ACK (1 for success)
                socket.getOutputStream().write(1)
            } else {
                Log.e(TAG, "Checksum mismatch for $fileName")
                socket.getOutputStream().write(0)
            }
            socket.getOutputStream().flush()

            if (actualMD5 == expectedMD5) {
                onFileReceived(targetFile)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Receive error: ${e.message}")
        } finally {
            socket.close()
        }
    }
}
