package com.kbyai.facerecognition;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;

public class DBManager extends SQLiteOpenHelper {
    public static final ArrayList<Person> personList = new ArrayList<>();
    public DBManager(Context context) { this(context, "mydb"); }
    DBManager(Context context, String name) { super(context.getApplicationContext(), name, null, 2); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE person (name TEXT, face BLOB, templates BLOB, encrypted INTEGER NOT NULL DEFAULT 1)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // SQLiteOpenHelper wraps the upgrade in a transaction. Preserve every original profile.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE person ADD COLUMN encrypted INTEGER NOT NULL DEFAULT 0");
            try (Cursor rows = db.rawQuery("SELECT rowid,face,templates FROM person WHERE encrypted=0", null)) {
                while (rows.moveToNext()) {
                    ContentValues values = new ContentValues();
                    values.put("face", ProfileCrypto.encrypt(rows.getBlob(1)));
                    values.put("templates", ProfileCrypto.encrypt(rows.getBlob(2)));
                    values.put("encrypted", 1);
                    db.update("person", values, "rowid=?", new String[]{Long.toString(rows.getLong(0))});
                }
            }
        }
    }
    public static ArrayList<Person> snapshot() {
        synchronized (personList) { return new ArrayList<>(personList); }
    }
    public void insertPerson(String name, Bitmap face, byte[] templates) {
        if (name == null || name.trim().isEmpty() || name.length() > 60 || templates == null || templates.length == 0)
            throw new IllegalArgumentException("Invalid profile");
        name = name.trim();
        if (face == null || face.isRecycled()) throw new IllegalArgumentException("Invalid image");
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            try (Cursor cursor = db.rawQuery("SELECT 1 FROM person WHERE name=?", new String[]{name})) {
                if (cursor.moveToFirst()) throw new IllegalArgumentException("Duplicate profile name");
            }
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            face.compress(Bitmap.CompressFormat.PNG, 100, stream);
            ContentValues values = new ContentValues();
            values.put("name", name.trim()); values.put("face", ProfileCrypto.encrypt(stream.toByteArray()));
            values.put("templates", ProfileCrypto.encrypt(templates)); values.put("encrypted", 1);
            db.insertOrThrow("person", null, values); db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        loadPerson();
    }
    public Integer deletePerson(String name) {
        int count = getWritableDatabase().delete("person", "name=?", new String[]{name});
        // Value equality, not Java reference equality; refresh only after the database succeeds.
        synchronized (personList) { personList.removeIf(person -> name.equals(person.name)); }
        return count;
    }
    public Integer clearDB() {
        int count = getWritableDatabase().delete("person", null, null);
        synchronized (personList) { personList.clear(); }
        return count;
    }
    public void loadPerson() {
        ArrayList<Person> loaded = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().rawQuery("SELECT name,face,templates FROM person", null)) {
            while (rows.moveToNext()) {
                byte[] image = ProfileCrypto.decrypt(rows.getBlob(1));
                byte[] templates = ProfileCrypto.decrypt(rows.getBlob(2));
                Bitmap face = BitmapFactory.decodeByteArray(image, 0, image.length);
                if (face == null) throw new IllegalStateException("Unreadable profile image");
                loaded.add(new Person(rows.getString(0), face, templates));
            }
        }
        synchronized (personList) { personList.clear(); personList.addAll(loaded); }
    }
}
