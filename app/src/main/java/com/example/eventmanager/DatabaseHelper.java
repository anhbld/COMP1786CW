
package com.example.eventmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "EventManager.db";
    private static final int DATABASE_VERSION = 2;

    private static final String TABLE_EVENTS = "events";
    private static final String TABLE_SESSIONS = "sessions";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String createEvents = "CREATE TABLE events (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "date TEXT NOT NULL, " +
                "location TEXT NOT NULL, " +
                "organiser TEXT NOT NULL, " +
                "type TEXT NOT NULL, " +
                "status TEXT NOT NULL, " +
                "description TEXT, " +
                "contact_email TEXT, " +
                "contact_phone TEXT)";

        db.execSQL(createEvents);

        createSessionsTable(db);
    }

    private void createSessionsTable(SQLiteDatabase db) {

        String createSessions = "CREATE TABLE sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "event_id INTEGER NOT NULL, " +
                "name TEXT NOT NULL, " +
                "time TEXT NOT NULL, " +
                "speaker TEXT, " +
                "room TEXT, " +
                "type TEXT NOT NULL, " +
                "description TEXT, " +
                "FOREIGN KEY(event_id) REFERENCES events(id) " +
                "ON DELETE CASCADE)";

        db.execSQL(createSessions);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {

        if (oldVersion < 2) {

            db.execSQL(
                    "ALTER TABLE events ADD COLUMN description TEXT"
            );

            db.execSQL(
                    "ALTER TABLE events ADD COLUMN contact_email TEXT"
            );

            db.execSQL(
                    "ALTER TABLE events ADD COLUMN contact_phone TEXT"
            );

            createSessionsTable(db);
        }
    }

    // INSERT EVENT
    public long insertEvent(Event event) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("name", event.getName());
        values.put("date", event.getDate());
        values.put("location", event.getLocation());
        values.put("organiser", event.getOrganiser());
        values.put("type", event.getType());
        values.put("status", event.getStatus());
        values.put("description", event.getDescription());
        values.put("contact_email", event.getContactEmail());
        values.put("contact_phone", event.getContactPhone());

        return db.insert(TABLE_EVENTS, null, values);
    }

    // READ EVENTS
    public ArrayList<Event> getAllEvents() {

        ArrayList<Event> events = new ArrayList<>();

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM events ORDER BY id DESC",
                null
        );

        if (cursor.moveToFirst()) {

            do {
                events.add(readEvent(cursor));

            } while (cursor.moveToNext());
        }

        cursor.close();

        return events;
    }

    private Event readEvent(Cursor cursor) {

        return new Event(
                cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                cursor.getString(cursor.getColumnIndexOrThrow("date")),
                cursor.getString(cursor.getColumnIndexOrThrow("location")),
                cursor.getString(cursor.getColumnIndexOrThrow("organiser")),
                cursor.getString(cursor.getColumnIndexOrThrow("type")),
                cursor.getString(cursor.getColumnIndexOrThrow("status")),
                cursor.getString(cursor.getColumnIndexOrThrow("description")),
                cursor.getString(cursor.getColumnIndexOrThrow("contact_email")),
                cursor.getString(cursor.getColumnIndexOrThrow("contact_phone"))
        );
    }

    // UPDATE EVENT
    public int updateEvent(Event event) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("name", event.getName());
        values.put("date", event.getDate());
        values.put("location", event.getLocation());
        values.put("organiser", event.getOrganiser());
        values.put("type", event.getType());
        values.put("status", event.getStatus());
        values.put("description", event.getDescription());
        values.put("contact_email", event.getContactEmail());
        values.put("contact_phone", event.getContactPhone());

        return db.update(
                TABLE_EVENTS,
                values,
                "id = ?",
                new String[]{String.valueOf(event.getId())}
        );
    }

    // DELETE EVENT
    public int deleteEvent(int id) {

        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                TABLE_EVENTS,
                "id = ?",
                new String[]{String.valueOf(id)}
        );
    }

    // CHECK DUPLICATE EVENT NAME AND DATE
    public boolean isDuplicateEvent(String name,
                                    String date,
                                    int excludeId) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM events " +
                        "WHERE name = ? COLLATE NOCASE " +
                        "AND date = ? AND id != ?",
                new String[]{
                        name.trim(),
                        date,
                        String.valueOf(excludeId)
                }
        );

        cursor.moveToFirst();

        boolean duplicate = cursor.getInt(0) > 0;

        cursor.close();

        return duplicate;
    }

    // INSERT SESSION
    public long insertSession(Session session) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("event_id", session.getEventId());
        values.put("name", session.getName());
        values.put("time", session.getTime());
        values.put("speaker", session.getSpeaker());
        values.put("room", session.getRoom());
        values.put("type", session.getType());
        values.put("description", session.getDescription());

        return db.insert(TABLE_SESSIONS, null, values);
    }

    // GET SESSIONS FOR ONE EVENT
    public ArrayList<Session> getSessionsForEvent(int eventId) {

        ArrayList<Session> sessions = new ArrayList<>();

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM sessions WHERE event_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(eventId)}
        );

        if (cursor.moveToFirst()) {

            do {
                sessions.add(new Session(
                        cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("event_id")),
                        cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        cursor.getString(cursor.getColumnIndexOrThrow("time")),
                        cursor.getString(cursor.getColumnIndexOrThrow("speaker")),
                        cursor.getString(cursor.getColumnIndexOrThrow("room")),
                        cursor.getString(cursor.getColumnIndexOrThrow("type")),
                        cursor.getString(cursor.getColumnIndexOrThrow("description"))
                ));

            } while (cursor.moveToNext());
        }

        cursor.close();

        return sessions;
    }

    // COUNT SESSIONS FOR ONE EVENT
    public int getSessionCount(int eventId) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM sessions WHERE event_id = ?",
                new String[]{String.valueOf(eventId)}
        );

        cursor.moveToFirst();

        int count = cursor.getInt(0);

        cursor.close();

        return count;
    }

    // UPDATE SESSION
    public int updateSession(Session session) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("name", session.getName());
        values.put("time", session.getTime());
        values.put("speaker", session.getSpeaker());
        values.put("room", session.getRoom());
        values.put("type", session.getType());
        values.put("description", session.getDescription());

        return db.update(
                TABLE_SESSIONS,
                values,
                "id = ? AND event_id = ?",
                new String[]{
                        String.valueOf(session.getId()),
                        String.valueOf(session.getEventId())
                }
        );
    }

    // DELETE SESSION
    public int deleteSession(int sessionId) {

        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                TABLE_SESSIONS,
                "id = ?",
                new String[]{String.valueOf(sessionId)}
        );
    }
    // SEARCH EVENTS BY NAME OR DESCRIPTION
    public ArrayList<Event> searchEvents(String keyword) {

        ArrayList<Event> events = new ArrayList<>();

        if (keyword == null || keyword.trim().isEmpty()) {
            return events;
        }

        SQLiteDatabase db = getReadableDatabase();

        String searchText = keyword.trim();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM events " +
                        "WHERE name LIKE ? COLLATE NOCASE " +
                        "OR COALESCE(description, '') LIKE ? COLLATE NOCASE " +
                        "ORDER BY id DESC",
                new String[]{
                        searchText + "%",
                        "%" + searchText + "%"
                }
        );

        if (cursor.moveToFirst()) {
            do {
                events.add(readEvent(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();

        return events;
    }


    // ADVANCED EVENT SEARCH BY DATE AND ORGANISER
    public ArrayList<Event> advancedSearchEvents(String date, String organiser) {

        ArrayList<Event> events = new ArrayList<>();

        SQLiteDatabase db = getReadableDatabase();

        StringBuilder query = new StringBuilder(
                "SELECT * FROM events WHERE 1=1"
        );

        ArrayList<String> arguments = new ArrayList<>();

        if (date != null && !date.trim().isEmpty()) {
            query.append(" AND date = ?");
            arguments.add(date.trim());
        }

        if (organiser != null && !organiser.trim().isEmpty()) {
            query.append(" AND organiser LIKE ? COLLATE NOCASE");
            arguments.add("%" + organiser.trim() + "%");
        }

        query.append(" ORDER BY id DESC");

        Cursor cursor = db.rawQuery(
                query.toString(),
                arguments.toArray(new String[0])
        );

        if (cursor.moveToFirst()) {
            do {
                events.add(readEvent(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();

        return events;
    }


    // SEARCH SESSIONS BY NAME OR DESCRIPTION WITHIN ONE EVENT
    public ArrayList<Session> searchSessionsForEvent(int eventId, String keyword) {

        ArrayList<Session> sessions = new ArrayList<>();

        if (keyword == null || keyword.trim().isEmpty()) {
            return sessions;
        }

        SQLiteDatabase db = getReadableDatabase();

        String searchText = "%" + keyword.trim() + "%";

        Cursor cursor = db.rawQuery(
                "SELECT * FROM sessions " +
                        "WHERE event_id = ? " +
                        "AND (name LIKE ? COLLATE NOCASE " +
                        "OR COALESCE(description, '') LIKE ? COLLATE NOCASE) " +
                        "ORDER BY id DESC",
                new String[]{
                        String.valueOf(eventId),
                        searchText,
                        searchText
                }
        );

        if (cursor.moveToFirst()) {
            do {
                sessions.add(new Session(
                        cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("event_id")),
                        cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        cursor.getString(cursor.getColumnIndexOrThrow("time")),
                        cursor.getString(cursor.getColumnIndexOrThrow("speaker")),
                        cursor.getString(cursor.getColumnIndexOrThrow("room")),
                        cursor.getString(cursor.getColumnIndexOrThrow("type")),
                        cursor.getString(cursor.getColumnIndexOrThrow("description"))
                ));

            } while (cursor.moveToNext());
        }

        cursor.close();

        return sessions;
    }
}
