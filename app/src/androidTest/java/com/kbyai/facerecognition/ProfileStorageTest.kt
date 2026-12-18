package com.kbyai.facerecognition

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.util.UUID

/** Real Android Keystore / SQLite checks, isolated database, no faces or production profile records. */
@RunWith(AndroidJUnit4::class)
class ProfileStorageTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun keystoreRoundTripAndTamperRejection() {
        val plain = byteArrayOf(1,2,3,4,5)
        val cipher = ProfileCrypto.encrypt(plain)
        assertFalse(plain.contentEquals(cipher))
        assertArrayEquals(plain, ProfileCrypto.decrypt(cipher))
        cipher[cipher.lastIndex] = (cipher.last().toInt() xor 1).toByte()
        try { ProfileCrypto.decrypt(cipher); fail("Tampering must fail authentication") }
        catch (expected: IllegalStateException) { /* GCM authentication failure, no silent plaintext fallback. */ }
    }

    @Test fun legacyProfilesMigrateAndValueEqualNameDeletesConsistently() {
        val name = "test-"+UUID.randomUUID()+".db"
        val template = byteArrayOf(7,8,9)
        val bitmap = Bitmap.createBitmap(20,20,Bitmap.Config.ARGB_8888)
        val stream = ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.PNG,100,stream)
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { legacy ->
                legacy.execSQL("CREATE TABLE person(name TEXT,face BLOB,templates BLOB)")
                legacy.insertOrThrow("person",null,ContentValues().apply {
                    put("name","Test alias");put("face",stream.toByteArray());put("templates",template)
                })
                legacy.version=1
            }
            DBManager(context,name).use { manager ->
                manager.loadPerson()
                assertEquals(1,DBManager.snapshot().size)
                assertArrayEquals(template,DBManager.snapshot()[0].templates)
                manager.readableDatabase.rawQuery("SELECT encrypted,templates FROM person",null).use { rows ->
                    assertTrue(rows.moveToFirst());assertEquals(1,rows.getInt(0))
                    assertFalse(template.contentEquals(rows.getBlob(1)))
                }
                val equalButDistinct = String("Test alias".toCharArray())
                assertEquals(1,manager.deletePerson(equalButDistinct))
                assertTrue(DBManager.snapshot().isEmpty())
            }
        } finally { context.deleteDatabase(name); bitmap.recycle() }
    }

    @Test fun duplicateAliasAndCorruptedStorageNeverSilentlyLoseRecords() {
        val name="test-"+UUID.randomUUID()+".db"
        val bitmap=Bitmap.createBitmap(20,20,Bitmap.Config.ARGB_8888)
        try {
            DBManager(context,name).use { manager ->
                manager.insertPerson("A",bitmap,byteArrayOf(1,2,3))
                try { manager.insertPerson("A",bitmap,byteArrayOf(4,5));fail("Duplicate must be rejected") }
                catch (expected: IllegalArgumentException) { }
                manager.writableDatabase.execSQL("UPDATE person SET templates=X'00'")
                try { manager.loadPerson();fail("Corruption must be reported") }
                catch (expected: IllegalStateException) { }
                manager.readableDatabase.rawQuery("SELECT COUNT(*) FROM person",null).use { rows ->
                    rows.moveToFirst();assertEquals(1,rows.getInt(0))
                }
            }
        } finally { context.deleteDatabase(name);bitmap.recycle() }
    }
}
