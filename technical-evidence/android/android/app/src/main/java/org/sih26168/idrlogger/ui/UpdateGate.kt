package org.sih26168.idrlogger.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import org.json.JSONObject
import org.sih26168.idrlogger.BuildConfig
import java.net.HttpURLConnection
import java.net.URL

/** Checks the public release manifest once per launch. No network means no gate. */
internal class UpdateGate(private val activity: Activity) {
    @Volatile private var closed = false
    private var dialog: AlertDialog? = null

    fun check() {
        Thread({
            val release = runCatching {
                val connection = URL("https://navghost-idr.vercel.app/releases/latest.json")
                    .openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = 4_000
                    connection.readTimeout = 4_000
                    connection.setRequestProperty("Accept", "application/json")
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                    val text = connection.inputStream.bufferedReader().use { it.readText() }
                    if (text.length > 65_536) return@runCatching null
                    JSONObject(text)
                } finally {
                    connection.disconnect()
                }
            }.getOrNull() ?: return@Thread

            val latestCode = release.optInt("versionCode", -1)
            val version = release.optString("versionName", "")
            val path = release.optString("downloadUrl", "")
            val hash = release.optString("sha256", "")
            if (!UpdatePolicy.requiresUpdate(BuildConfig.VERSION_CODE, latestCode, release.optBoolean("available"), path, hash)) return@Thread
            activity.runOnUiThread {
                if (closed || activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                val url = UpdatePolicy.downloadUrl(path)
                dialog = AlertDialog.Builder(activity)
                    .setTitle("NavGhost update required")
                    .setMessage("Version $version is ready. Download and install the latest signed APK to continue using NavGhost. Your local trips and settings stay on this phone.")
                    .setCancelable(false)
                    .setPositiveButton("DOWNLOAD LATEST", null)
                    .create().also { prompt ->
                        prompt.setCanceledOnTouchOutside(false)
                        prompt.show()
                        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                            runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                .onFailure { Toast.makeText(activity, "Could not open the download page", Toast.LENGTH_LONG).show() }
                        }
                    }
            }
        }, "NavGhostUpdateCheck").start()
    }

    fun close() {
        closed = true
        dialog?.dismiss()
        dialog = null
    }
}
