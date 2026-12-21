package com.example.jarvis

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.database.Cursor
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.*
import android.provider.CalendarContract
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private var torchOn = false
    private val cyan = 0xFF55DDF5.toInt()
    private val dark = 0xFF06121F.toInt()
    private val prefs by lazy { getSharedPreferences("jarvis", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        tts = TextToSpeech(this, this)
        createNotificationChannel()
        buildInterface()
        requestNeededPermissions()
    }

    private fun requestNeededPermissions() {
        val needed = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        if (needed.isNotEmpty()) requestPermissions(needed.toTypedArray(), 100)
        else prepareRecognizer()
    }

    private fun buildInterface() {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22, 34, 22, 22)
            setBackgroundColor(dark)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val brand = TextView(this).apply {
            text = "J.A.R.V.I.S."
            textSize = 30f
            letterSpacing = .22f
            setTextColor(cyan)
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "JUST A RATHER VERY INTELLIGENT SYSTEM"
            textSize = 10f
            letterSpacing = .12f
            setTextColor(0xFF8CAFC2.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "SYSTEM INITIALIZING"
            textSize = 13f
            setTextColor(0xFF77F0C0.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 12)
        }
        val orb = TextView(this).apply {
            text = "◉"
            textSize = 100f
            setTextColor(cyan)
            gravity = Gravity.CENTER
            setPadding(0, 6, 0, 6)
        }
        val listen = Button(this).apply {
            text = "TAP TO TALK"
            setOnClickListener { startListening() }
        }
        transcript = TextView(this).apply {
            text = "JARVIS: Ready when you are."
            textSize = 15f
            setTextColor(0xFFE5F4FA.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 18, 8, 18)
        }
        content.addView(brand); content.addView(subtitle); content.addView(status)
        content.addView(orb); content.addView(listen); content.addView(transcript)
        val actions = listOf(
            "Open WhatsApp", "Open YouTube", "Open Chrome", "Open Settings",
            "Call a contact", "Send an SMS", "WhatsApp message",
            "Set an alarm", "Create a reminder", "Play music",
            "Search the web", "Daily briefing", "Turn flashlight on/off",
            "List my calendar", "Help"
        )
        actions.forEach { label ->
            content.addView(Button(this).apply {
                text = label
                isAllCaps = false
                setOnClickListener { handleCommand(label) }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 5 })
        }
        scroll.addView(content)
        outer.addView(scroll)
        setContentView(outer)
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            speak("JARVIS online. All available modules are ready.")
        }
    }

    private fun prepareRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "SPEECH SERVICE UNAVAILABLE"; return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "LISTENING" }
                override fun onBeginningOfSpeech() { status.text = "HEARING YOU" }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "PROCESSING" }
                override fun onError(error: Int) { status.text = "SYSTEM ONLINE"; showReply("I couldn't understand. Please try again.") }
                override fun onResults(results: Bundle?) {
                    val command = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    transcript.text = "YOU: $command"
                    handleCommand(command)
                    status.text = "SYSTEM ONLINE"
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100); return
        }
        if (recognizer == null) prepareRecognizer()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try { recognizer?.startListening(intent) }
        catch (_: Exception) { showReply("Speech recognition is unavailable right now.") }
    }

    private fun handleCommand(raw: String) {
        val c = raw.lowercase(Locale.ROOT).trim()
        when {
            c.contains("help") -> showReply("You can ask me to open apps, call a contact, compose SMS or WhatsApp messages, set alarms and reminders, play music, search the web, check your calendar, or control the flashlight.")
            c.contains("whatsapp") && (c.contains("message") || c.contains("chat") || c.contains("send")) -> whatsappMessageDialog()
            c.contains("whatsapp") -> launchPackage("com.whatsapp", "WhatsApp", "https://www.whatsapp.com")
            c.contains("youtube") -> launchPackage("com.google.android.youtube", "YouTube", "https://www.youtube.com")
            c.contains("chrome") -> launchPackage("com.android.chrome", "Chrome", "https://www.google.com")
            c.contains("setting") -> { showReply("Opening Android settings."); startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
            c.contains("call") -> chooseContactForCall()
            c.contains("sms") || c.contains("text message") -> smsDialog()
            c.contains("alarm") -> alarmDialog()
            c.contains("remind") || c.contains("reminder") -> reminderDialog()
            c.contains("music") || c.contains("play song") -> chooseMusic()
            c.contains("flashlight") || c.contains("torch") -> toggleTorch()
            c.contains("calendar") || c.contains("schedule") || c.contains("daily briefing") || c.contains("today") -> dailyBriefing()
            c.startsWith("search ") -> searchWeb(c.removePrefix("search "))
            c.contains("time") -> showReply("The time is " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()))
            c.contains("battery") -> {
                val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
                showReply("Your battery is at ${bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)} percent.")
            }
            c.contains("hello") || c.contains("hi jarvis") -> showReply("Hello. I am online and ready to assist.")
            c.contains("who are you") || c.contains("your name") -> showReply("I am JARVIS, your Android personal assistant.")
            else -> showReply("I heard: $raw. I can perform supported phone actions. For open-ended AI conversations, connect an AI model in a later upgrade.")
        }
    }

    private fun launchPackage(pkg: String, name: String, fallback: String) {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        showReply("Opening $name.")
        if (launch != null) startActivity(launch)
        else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallback)))
    }

    private fun chooseContactForCall() {
        val pick = Intent(Intent.ACTION_PICK, Uri.parse("content://contacts/people"))
        pick.type = android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
        try { startActivityForResult(pick, 201) }
        catch (_: Exception) { showReply("I couldn't open your contacts.") }
    }

    @Deprecated("Use Activity Result APIs in a production app")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        when (requestCode) {
            201 -> {
                val number = contentResolver.query(data.data!!,
                    arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use { cur ->
                    if (cur.moveToFirst()) cur.getString(0) else null
                }
                if (!number.isNullOrBlank()) AlertDialog.Builder(this)
                    .setTitle("Confirm call")
                    .setMessage("Open the dialer for $number?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Continue") { _, _ ->
                        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                        showReply("Opening the dialer. Press call to place the call.")
                    }.show()
                else showReply("No phone number found.")
            }
            301 -> showReply("Opening selected audio.")
        }
    }

    private fun smsDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 8, 24, 0) }
        val number = EditText(this).apply { hint = "Phone number" }
        val message = EditText(this).apply { hint = "Message"; minLines = 2 }
        box.addView(number); box.addView(message)
        AlertDialog.Builder(this).setTitle("Compose SMS").setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Review") { _, _ ->
                if (number.text.isNotBlank()) {
                    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number.text.toString())}"))
                    i.putExtra("sms_body", message.text.toString())
                    startActivity(i)
                    showReply("Your SMS is ready. Review and tap send in your messaging app.")
                } else showReply("Please enter a phone number.")
            }.show()
    }

    private fun whatsappMessageDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 8, 24, 0) }
        val number = EditText(this).apply { hint = "WhatsApp number with country code, e.g. 919876543210" }
        val message = EditText(this).apply { hint = "Message"; minLines = 2 }
        box.addView(number); box.addView(message)
        AlertDialog.Builder(this).setTitle("Prepare WhatsApp message").setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Open WhatsApp") { _, _ ->
                val n = number.text.toString().filter { it.isDigit() }
                if (n.isNotBlank()) {
                    val url = "https://wa.me/$n?text=${Uri.encode(message.text.toString())}"
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    showReply("Opening the WhatsApp conversation. Review and send your message.")
                } else showReply("Please enter the full phone number.")
            }.show()
    }

    private fun alarmDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 8, 24, 0) }
        val hour = EditText(this).apply { hint = "Hour 0–23"; inputType = 2 }
        val minute = EditText(this).apply { hint = "Minute 0–59"; inputType = 2 }
        val label = EditText(this).apply { hint = "Alarm label (optional)" }
        box.addView(hour); box.addView(minute); box.addView(label)
        AlertDialog.Builder(this).setTitle("Set alarm").setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Open clock") { _, _ ->
                val h = hour.text.toString().toIntOrNull()
                val m = minute.text.toString().toIntOrNull()
                if (h != null && m != null && h in 0..23 && m in 0..59) {
                    val i = Intent(android.provider.AlarmClock.ACTION_SET_ALARM)
                        .putExtra(android.provider.AlarmClock.EXTRA_HOUR, h!!)
                        .putExtra(android.provider.AlarmClock.EXTRA_MINUTES, m!!)
                        .putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label.text.toString())
                    if (i.resolveActivity(packageManager) != null) startActivity(i)
                    showReply("Opening the clock app to confirm your alarm.")
                } else showReply("Please enter a valid hour and minute.")
            }.show()
    }

    private fun reminderDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 8, 24, 0) }
        val title = EditText(this).apply { hint = "What should I remind you about?" }
        val minutes = EditText(this).apply { hint = "Remind me in how many minutes?"; inputType = 2 }
        box.addView(title); box.addView(minutes)
        AlertDialog.Builder(this).setTitle("Create reminder").setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val mins = minutes.text.toString().toLongOrNull()
                if (title.text.isNotBlank() && mins != null && mins > 0) {
                    val intent = Intent(this, ReminderReceiver::class.java).putExtra("title", title.text.toString())
                    val pi = PendingIntent.getBroadcast(this, (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                        intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    val alarm = getSystemService(ALARM_SERVICE) as AlarmManager
                    alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + mins * 60_000, pi)
                    showReply("Reminder saved for $mins minutes from now.")
                } else showReply("Enter a reminder and a positive number of minutes.")
            }.show()
    }

    private fun chooseMusic() {
        val i = Intent(Intent.ACTION_GET_CONTENT).apply { type = "audio/*" }
        try { startActivityForResult(i, 301) }
        catch (_: Exception) { showReply("No audio picker is available.") }
    }

    private fun searchWeb(query: String) {
        if (query.isBlank()) { showReply("Tell me what you want to search for."); return }
        showReply("Searching the web for $query.")
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")))
    }

    private fun toggleTorch() {
        try {
            val manager = getSystemService(CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull { manager.getCameraCharacteristics(it)
                .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            if (cameraId == null) { showReply("This phone has no available flashlight."); return }
            torchOn = !torchOn
            manager.setTorchMode(cameraId, torchOn)
            showReply(if (torchOn) "Flashlight turned on." else "Flashlight turned off.")
        } catch (_: Exception) { showReply("I couldn't control the flashlight. Check camera permission.") }
    }

    private fun dailyBriefing() {
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), 102)
            showReply("Please grant calendar permission, then ask for your daily briefing again.")
            return
        }
        val start = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
        val end = start + 24 * 60 * 60 * 1000
        val builder = StringBuilder()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(start.toString()).appendPath(end.toString()).build()
        val projection = arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN)
        try {
            contentResolver.query(uri, projection, null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { cur ->
                while (cur.moveToNext()) {
                    val title = cur.getString(0) ?: "Untitled event"
                    val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(cur.getLong(1)))
                    builder.append("$time: $title. ")
                }
            }
        } catch (_: SecurityException) { showReply("Calendar access was denied."); return }
        if (builder.isEmpty()) showReply("You have no calendar events today, or no calendar events are available.")
        else showReply("Here is your schedule today. $builder")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("jarvis_reminders", "JARVIS reminders", NotificationManager.IMPORTANCE_HIGH)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun showReply(message: String) {
        transcript.text = "JARVIS: $message"
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) prepareRecognizer()
            else status.text = "MICROPHONE PERMISSION REQUIRED"
        }
        if (requestCode == 102) showReply("Calendar permission response received. Ask for your daily briefing again.")
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
