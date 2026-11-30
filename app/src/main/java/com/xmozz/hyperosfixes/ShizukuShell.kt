package com.xmozz.hyperosfixes

import android.os.ParcelFileDescriptor
import rikka.shizuku.Shizuku
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService

/** Small wrapper around Shizuku's shell process API. */
object ShizukuShell {
    fun available(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun granted(): Boolean = try {
        Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    /** Starts a shell command and returns the remote process (stdout can be read). */
    fun start(cmd: String): IRemoteProcess? = try {
        val service = IShizukuService.Stub.asInterface(Shizuku.getBinder())
        service.newProcess(arrayOf("sh", "-c", cmd), null, null)
    } catch (_: Throwable) {
        null
    }

    /** Runs a shell command and returns its stdout (blocking). */
    fun run(cmd: String): String {
        val proc = start(cmd) ?: return ""
        return try {
            ParcelFileDescriptor.AutoCloseInputStream(proc.inputStream)
                .bufferedReader().readText()
        } catch (_: Throwable) {
            ""
        } finally {
            try { proc.destroy() } catch (_: Throwable) {}
        }
    }
}
