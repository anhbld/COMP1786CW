
package com.example.eventmanager;

import android.content.Context;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class FirebaseHelper {

    private final FirebaseFirestore firestore;
    private final DatabaseHelper databaseHelper;

    public FirebaseHelper(Context context) {
        firestore = FirebaseFirestore.getInstance();
        databaseHelper = new DatabaseHelper(context);
    }

    // Callback for Firebase operations
    public interface UploadCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    // Synchronise one event and all its sessions
    public void syncEvent(int eventId, UploadCallback callback) {

        ArrayList<Event> events = databaseHelper.getAllEvents();

        Event selectedEvent = null;

        for (Event event : events) {
            if (event.getId() == eventId) {
                selectedEvent = event;
                break;
            }
        }

        // Event no longer exists locally
        if (selectedEvent == null) {
            deleteCloudEvent(eventId, callback);
            return;
        }

        Event event = selectedEvent;

        Map<String, Object> eventData = new HashMap<>();

        eventData.put("localEventId", event.getId());
        eventData.put("name", event.getName());
        eventData.put("date", event.getDate());
        eventData.put("location", event.getLocation());
        eventData.put("organiser", event.getOrganiser());
        eventData.put("type", event.getType());
        eventData.put("status", event.getStatus());
        eventData.put("description", event.getDescription());
        eventData.put("contactEmail", event.getContactEmail());
        eventData.put("contactPhone", event.getContactPhone());

        // Retrieve sessions belonging to this event
        ArrayList<Session> sessions =
                databaseHelper.getSessionsForEvent(eventId);

        ArrayList<Map<String, Object>> sessionDataList =
                new ArrayList<>();

        for (Session session : sessions) {

            Map<String, Object> sessionData = new HashMap<>();

            sessionData.put("localSessionId", session.getId());
            sessionData.put("name", session.getName());
            sessionData.put("time", session.getTime());
            sessionData.put("speaker", session.getSpeaker());
            sessionData.put("room", session.getRoom());
            sessionData.put("type", session.getType());
            sessionData.put("description", session.getDescription());

            sessionDataList.add(sessionData);
        }

        eventData.put("sessions", sessionDataList);

        // Use local event ID as the cloud document ID
        firestore.collection("events")
                .document(String.valueOf(eventId))
                .set(eventData)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    // Delete an event from Firebase
    public void deleteCloudEvent(
            int eventId,
            UploadCallback callback) {

        firestore.collection("events")
                .document(String.valueOf(eventId))
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    // Synchronise every local event
    public void syncAllEvents(UploadCallback callback) {

        ArrayList<Event> events = databaseHelper.getAllEvents();

        if (events.isEmpty()) {
            callback.onSuccess();
            return;
        }

        final int[] completed = {0};
        final boolean[] failed = {false};

        for (Event event : events) {

            syncEvent(event.getId(), new UploadCallback() {

                @Override
                public void onSuccess() {

                    completed[0]++;

                    if (completed[0] == events.size()
                            && !failed[0]) {
                        callback.onSuccess();
                    }
                }

                @Override
                public void onFailure(Exception e) {

                    if (!failed[0]) {
                        failed[0] = true;
                        callback.onFailure(e);
                    }
                }
            });
        }
    }
}
