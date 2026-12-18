package com.kbyai.facerecognition

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Camera
import android.graphics.Rect
import android.os.Bundle
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.PreferenceManager
import com.kbyai.facesdk.FaceBox
import com.kbyai.facesdk.FaceDetectionParam
import com.kbyai.facesdk.FaceSDK
import java.util.concurrent.Executors
import android.text.InputType
import java.util.UUID

class MainActivity : AppCompatActivity() {

    companion object {
        private val SELECT_PHOTO_REQUEST_CODE = 1
    }

    private lateinit var dbManager: DBManager
    private lateinit var textWarning: TextView
    private lateinit var personAdapter: PersonAdapter
    private val enrollmentExecutor = Executors.newSingleThreadExecutor()
    private var enrollmentBusy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        textWarning = findViewById<TextView>(R.id.textWarning)

        var ret = try { FaceSDK.setActivation(
            "dYSREvlnlNxuMwFlDCngsmkG5rFIck95ymNvkPDeTUXt3Cj7y0sFIoYIuv3rXaeCb6Imf7lbr7r09S" + 
                "sAPPPhL6oD1uCsdRqddQcMjzHThgjLBXjphSMnclb8SM8mzs/brmMZ+Ofu2p7nqKIy7zJASB3iRo2L5gy7e" + 
                "hNvKUy4bSyt7n7xCz8PrGWmBnphupYbQJLGU24RdVN1suybukqjZX5ctUUu2sDSd2CawEDH7ftLyoLuFrG1v" + 
                "YqExNq/FOhgBjzHgSmZ1tiZa+35rrU6kyzUG6O9Nl8A+Wr/lsV2QDjqn7iGgPmzimGL2pr7OLXJRUkOOWldW" + 
                "detUeqohaI9eA=="
        ) } catch (error: LinkageError) { -1 }
        if (ret == FaceSDK.SDK_SUCCESS) {
            ret = try { FaceSDK.init(assets) } catch (error: LinkageError) { -1 }
        }

        if (ret != FaceSDK.SDK_SUCCESS) {
            textWarning.setVisibility(View.VISIBLE)
            if (ret == FaceSDK.SDK_LICENSE_KEY_ERROR) {
                textWarning.setText("Invalid license!")
            } else if (ret == FaceSDK.SDK_LICENSE_APPID_ERROR) {
                textWarning.setText("Invalid error!")
            } else if (ret == FaceSDK.SDK_LICENSE_EXPIRED) {
                textWarning.setText("License expired!")
            } else if (ret == FaceSDK.SDK_NO_ACTIVATED) {
                textWarning.setText("No activated!")
            } else if (ret == FaceSDK.SDK_INIT_ERROR) {
                textWarning.setText("Init error!")
            }
        }

        SdkState.ready = ret == FaceSDK.SDK_SUCCESS
        if (!SdkState.ready) textWarning.text = getString(R.string.sdk_not_ready)
        findViewById<Button>(R.id.buttonEnroll).isEnabled = SdkState.ready
        findViewById<Button>(R.id.buttonIdentify).isEnabled = SdkState.ready
        dbManager = DBManager(this)
        try { dbManager.loadPerson() } catch (error: Exception) {
            textWarning.visibility = View.VISIBLE
            textWarning.text = getString(R.string.storage_error)
            findViewById<Button>(R.id.buttonEnroll).isEnabled = false
            findViewById<Button>(R.id.buttonIdentify).isEnabled = false
        }

        personAdapter = PersonAdapter(this, DBManager.personList)
        val listView: ListView = findViewById<View>(R.id.listPerson) as ListView
        listView.setAdapter(personAdapter)

        findViewById<Button>(R.id.buttonEnroll).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.enrollment_consent_title)
                .setMessage(R.string.enrollment_consent_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.consent_continue) { _, _ ->
                    val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        type = "image/*"
                        addCategory(Intent.CATEGORY_OPENABLE)
                    }
                    startActivityForResult(picker, SELECT_PHOTO_REQUEST_CODE)
                }.show()

        }

        findViewById<Button>(R.id.buttonIdentify).setOnClickListener {
            if (DBManager.snapshot().isEmpty()) {
                Toast.makeText(this, R.string.no_profiles, Toast.LENGTH_LONG).show()
            } else startActivity(Intent(this, CameraActivityKt::class.java))
        }

        findViewById<Button>(R.id.buttonSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<Button>(R.id.buttonAbout).setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()

        personAdapter.notifyDataSetChanged()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (requestCode != SELECT_PHOTO_REQUEST_CODE || resultCode != RESULT_OK || enrollmentBusy || !SdkState.ready) return
        enrollmentBusy = true
        findViewById<Button>(R.id.buttonIdentify).isEnabled = false
        findViewById<Button>(R.id.buttonEnroll).isEnabled = false
        Toast.makeText(this, R.string.enrollment_processing, Toast.LENGTH_SHORT).show()
        enrollmentExecutor.execute {
            try {
                val bitmap = Utils.getCorrectlyOrientedImage(this, uri)
                val params = FaceDetectionParam().apply {
                    check_liveness = true
                    check_liveness_level = SettingsActivity.getLivenessLevel(this@MainActivity)
                }
                val boxes = FaceSDK.faceDetection(bitmap, params)
                if (boxes.isNullOrEmpty() || boxes.size != 1) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) Toast.makeText(this,
                            if (boxes.isNullOrEmpty()) R.string.no_face_detected else R.string.multiple_face_detected,
                            Toast.LENGTH_LONG).show()
                    }
                } else {
                    val crop = Utils.cropFace(bitmap, boxes[0])
                    val face = if (crop === bitmap) bitmap.copy(Bitmap.Config.ARGB_8888, false) else crop
                    val templates = FaceSDK.templateExtraction(bitmap, boxes[0])
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) confirmProfile(face, templates)
                    }
                }
                bitmap.recycle()
            } catch (error: Exception) {
                runOnUiThread { if (!isFinishing && !isDestroyed) Toast.makeText(this, R.string.enrollment_error, Toast.LENGTH_LONG).show() }
            } finally {
                runOnUiThread {
                    enrollmentBusy = false
                    if (!isFinishing && !isDestroyed) {
                        findViewById<Button>(R.id.buttonEnroll).isEnabled = SdkState.ready
                        findViewById<Button>(R.id.buttonIdentify).isEnabled = SdkState.ready
                    }
                }
            }
        }
    }

    private fun confirmProfile(face: Bitmap, templates: ByteArray) {
        val name = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            filters = arrayOf(android.text.InputFilter.LengthFilter(60))
            setText("Profile-" + UUID.randomUUID().toString().take(8))
        }
        val dialog = AlertDialog.Builder(this).setTitle(R.string.profile_alias)
            .setView(name).setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.save_profile, null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val alias = name.text.toString().trim()
                if (alias.isEmpty()) { name.error = getString(R.string.profile_alias); return@setOnClickListener }
                try {
                    dbManager.insertPerson(alias, face, templates)
                    personAdapter.notifyDataSetChanged()
                    Toast.makeText(this, R.string.person_enrolled, Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                } catch (error: IllegalArgumentException) { name.error = getString(R.string.profile_duplicate) }
                catch (error: Exception) { Toast.makeText(this, R.string.storage_error, Toast.LENGTH_LONG).show() }
            }
        }
        dialog.show()
    }

    override fun onDestroy() {
        enrollmentExecutor.shutdownNow()
        dbManager.close()
        super.onDestroy()
    }
}
