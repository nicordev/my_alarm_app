package dev.melodyclock

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import java.util.Calendar

class MainActivity : Activity() {
    private var id = 100

    private fun schedule(at: Long, label: String) {
        val am = getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(this, id++,
            Intent(this, AlarmReceiver::class.java).putExtra("label", label),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val show = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi) // exact, traverse le mode Doze
    }

    private fun btn(text: String, onClick: () -> Unit) = Button(this).apply { this.text = text; setOnClickListener { onClick() } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 60, 40, 40) }

        val picker = TimePicker(this).apply { setIs24HourView(true) }
        root.addView(TextView(this).apply { text = "Alarme"; textSize = 22f })
        root.addView(picker)
        root.addView(btn("Programmer l'alarme") {
            val c = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, picker.hour); set(Calendar.MINUTE, picker.minute)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }
            schedule(c.timeInMillis, "Alarme")
            Toast.makeText(this, "Alarme à %02d:%02d".format(picker.hour, picker.minute), Toast.LENGTH_SHORT).show()
        })

        val minutes = EditText(this).apply { hint = "Minutes"; inputType = 2; setText("5") }
        root.addView(TextView(this).apply { text = "Minuteur"; textSize = 22f; setPadding(0, 40, 0, 0) })
        root.addView(minutes)
        root.addView(btn("Lancer le minuteur") {
            val m = minutes.text.toString().toLongOrNull() ?: return@btn
            schedule(System.currentTimeMillis() + m * 60_000, "Minuteur")
            Toast.makeText(this, "Minuteur : $m min", Toast.LENGTH_SHORT).show()
        })

        root.addView(TextView(this).apply { text = "Réglages"; textSize = 22f; setPadding(0, 40, 0, 0) })
        root.addView(btn("Tester la mélodie (432 Hz)") { startForegroundService(Intent(this, RingService::class.java)) })
        root.addView(btn("Arrêter la sonnerie") { startService(Intent(this, RingService::class.java).setAction("STOP")) })
        root.addView(btn("Autoriser en arrière-plan (batterie)") {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
