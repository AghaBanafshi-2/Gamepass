package com.aghabanafshi.gamepass

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Typeface
import java.io.File
import java.security.MessageDigest

class MainActivity : Activity() {
    private lateinit var output: TextView
    private val pickApk = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 30, 24, 24)
            setBackgroundColor(0xFF111019.toInt())
        }
        root.addView(TextView(this).apply {
            text = "GAMEPASS"
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFB99BFF.toInt())
        })
        root.addView(TextView(this).apply {
            text = "APK Inspector • بررسی واقعی فایل"
            textSize = 14f
            setTextColor(0xFFCAC5D8.toInt())
            setPadding(0, 8, 0, 18)
        })
        val choose = Button(this).apply {
            text = "انتخاب فایل APK"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/vnd.android.package-archive"
                }
                startActivityForResult(intent, pickApk)
            }
        }
        root.addView(choose)
        output = TextView(this).apply {
            text = "یک فایل APK انتخاب کن تا اطلاعات واقعی بسته، نسخه، مجوزها و امضای آن بررسی شود."
            textSize = 14f
            setTextColor(0xFFECEAF2.toInt())
            setPadding(0, 20, 0, 12)
        }
        val scroll = ScrollView(this)
        scroll.addView(output)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    @Deprecated("Deprecated in Android, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickApk || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        output.text = "در حال بررسی فایل..."
        Thread {
            val report = try { inspectApk(uri) } catch (e: Exception) {
                "بررسی ناموفق بود: ${e.javaClass.simpleName}: ${e.message ?: "خطای ناشناخته"}"
            }
            runOnUiThread { output.text = report }
        }.start()
    }

    private fun inspectApk(uri: Uri): String {
        val temp = File(cacheDir, "inspect-${System.currentTimeMillis()}.apk")
        contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "امکان خواندن فایل وجود ندارد" }
            temp.outputStream().use { output -> input.copyTo(output) }
        }
        try {
            val flags = PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or
                PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
            val info: PackageInfo = if (Build.VERSION.SDK_INT >= 33) {
                packageManager.getPackageArchiveInfo(temp.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageArchiveInfo(temp.absolutePath, flags)
            } ?: error("این فایل به‌عنوان APK معتبر شناسایی نشد")

            val app = info.applicationInfo
            val label = app?.loadLabel(packageManager)?.toString() ?: "(نامشخص)"
            val permissions = info.requestedPermissions?.toList().orEmpty()
            val activities = info.activities?.size ?: 0
            val services = info.services?.size ?: 0
            val receivers = info.receivers?.size ?: 0
            val providers = info.providers?.size ?: 0
            val digest = MessageDigest.getInstance("SHA-256").digest(temp.readBytes())
                .joinToString("") { "%02x".format(it) }

            val signerText = if (Build.VERSION.SDK_INT >= 28) {
                val signers = info.signingInfo?.apkContentsSigners
                if (signers.isNullOrEmpty()) "اطلاعات امضا در دسترس نیست"
                else signers.joinToString("\n") { sig ->
                    MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                        .joinToString("") { "%02X".format(it) }
                }
            } else "بررسی جزئیات امضا در این نسخه اندروید پشتیبانی نمی‌شود"

            return buildString {
                appendLine("گزارش واقعی تحلیل APK")
                appendLine("━━━━━━━━━━━━━━━━━━━━")
                appendLine("نام برنامه: $label")
                appendLine("شناسه بسته: ${info.packageName}")
                appendLine("نسخه: ${info.versionName ?: "نامشخص"}")
                appendLine("کد نسخه: ${info.longVersionCode}")
                appendLine("حداقل SDK: ${app?.minSdkVersion ?: "نامشخص"}")
                appendLine("Target SDK: ${app?.targetSdkVersion ?: "نامشخص"}")
                appendLine()
                appendLine("اجزای برنامه")
                appendLine("Activity: $activities")
                appendLine("Service: $services")
                appendLine("Receiver: $receivers")
                appendLine("Provider: $providers")
                appendLine()
                appendLine("مجوزهای درخواستی (${permissions.size})")
                if (permissions.isEmpty()) appendLine("موردی ثبت نشده")
                permissions.forEach { appendLine("• $it") }
                appendLine()
                appendLine("SHA-256 فایل:")
                appendLine(digest)
                appendLine()
                appendLine("اثر انگشت گواهی امضا:")
                appendLine(signerText)
                appendLine()
                appendLine("نتیجه: این نسخه فقط فراداده و ساختار قابل‌خواندن APK را بررسی می‌کند.")
                appendLine("وضعیت پرداخت درون‌برنامه‌ای را نمی‌توان از این اطلاعات به‌تنهایی تأیید یا جایگزین کرد.")
            }
        } finally {
            temp.delete()
        }
    }
}
