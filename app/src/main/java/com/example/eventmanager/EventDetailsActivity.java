
package com.example.eventmanager;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class EventDetailsActivity extends AppCompatActivity {

    TextView tvEventDetails, tvSessionCount, tvNoSessions;
    Button btnAddSession, btnEditEvent;
    EditText etSearchSessions;
    ListView lvSessions;

    DatabaseHelper databaseHelper;
    FirebaseHelper firebaseHelper;

    int eventId;

    ArrayList<Session> sessionList;
    ArrayList<String> sessionDisplayList;

    ArrayAdapter<String> sessionAdapter;

    ActivityResultLauncher<Intent> sessionLauncher;
    ActivityResultLauncher<Intent> eventLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        tvEventDetails = findViewById(R.id.tvEventDetails);
        tvSessionCount = findViewById(R.id.tvSessionCount);
        tvNoSessions = findViewById(R.id.tvNoSessions);

        btnAddSession = findViewById(R.id.btnAddSession);
        btnEditEvent = findViewById(R.id.btnEditEvent);
        lvSessions = findViewById(R.id.lvSessions);
        etSearchSessions = findViewById(R.id.etSearchSessions);

        databaseHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper(this);

        Intent intent = getIntent();

        eventId = intent.getIntExtra("eventId", -1);

        if (eventId == -1) {
            finish();
            return;
        }

        displayEventDetails(new Event(
                eventId,
                intent.getStringExtra("eventName"),
                intent.getStringExtra("eventDate"),
                intent.getStringExtra("eventLocation"),
                intent.getStringExtra("eventOrganiser"),
                intent.getStringExtra("eventType"),
                intent.getStringExtra("eventStatus"),
                intent.getStringExtra("eventDescription"),
                intent.getStringExtra("contactEmail"),
                intent.getStringExtra("contactPhone")
        ));

        sessionList = new ArrayList<>();
        sessionDisplayList = new ArrayList<>();

        sessionAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                sessionDisplayList
        );

        lvSessions.setAdapter(sessionAdapter);
        // Automatically search sessions whenever the textbox changes
        etSearchSessions.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                updateSessionList();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        sessionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {

                        Intent data = result.getData();

                        Session session = new Session(
                                data.getIntExtra("sessionId", -1),
                                eventId,
                                data.getStringExtra("sessionName"),
                                data.getStringExtra("sessionTime"),
                                data.getStringExtra("sessionSpeaker"),
                                data.getStringExtra("sessionRoom"),
                                data.getStringExtra("sessionType"),
                                data.getStringExtra("sessionDescription")
                        );

                        if (session.getId() == -1) {

                            long newId = databaseHelper.insertSession(session);

                            if (newId != -1) {
                                syncEventToFirebase();

                                Toast.makeText(
                                        this,
                                        "Session added",
                                        Toast.LENGTH_SHORT
                                ).show();
                            } else {
                                Toast.makeText(
                                        this,
                                        "Could not save session",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }

                        } else {

                            int updated = databaseHelper.updateSession(session);

                            if (updated > 0) {
                                syncEventToFirebase();

                                Toast.makeText(
                                        this,
                                        "Session updated",
                                        Toast.LENGTH_SHORT
                                ).show();
                            } else {
                                Toast.makeText(
                                        this,
                                        "Could not update session",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }

                        updateSessionList();
                    }
                }
        );
        eventLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {

                        Intent data = result.getData();

                        Event updatedEvent = new Event(
                                eventId,
                                data.getStringExtra("eventName"),
                                data.getStringExtra("eventDate"),
                                data.getStringExtra("eventLocation"),
                                data.getStringExtra("eventOrganiser"),
                                data.getStringExtra("eventType"),
                                data.getStringExtra("eventStatus"),
                                data.getStringExtra("eventDescription"),
                                data.getStringExtra("contactEmail"),
                                data.getStringExtra("contactPhone")
                        );

                        int rowsUpdated = databaseHelper.updateEvent(updatedEvent);

                        if (rowsUpdated > 0) {
                            displayEventDetails(updatedEvent);

                            syncEventToFirebase();

                            Toast.makeText(
                                    this,
                                    "Event updated successfully",
                                    Toast.LENGTH_SHORT
                            ).show();
                        } else {
                            Toast.makeText(
                                    this,
                                    "Could not update event",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
                }
        );

        btnAddSession.setOnClickListener(view -> openSessionForm(null));
        btnEditEvent.setOnClickListener(view -> openEventForm());

        lvSessions.setOnItemClickListener(
                (parent, view, position, id) -> {
                    openSessionForm(sessionList.get(position));
                }
        );

        lvSessions.setOnItemLongClickListener(
                (parent, view, position, id) -> {

                    Session session = sessionList.get(position);

                    new AlertDialog.Builder(this)
                            .setTitle("Delete Session")
                            .setMessage(
                                    "Delete " + session.getName() + "?"
                            )
                            .setPositiveButton("Delete", (dialog, which) -> {

                                databaseHelper.deleteSession(session.getId());

// Synchronise the updated event and sessions with Firebase
                                syncEventToFirebase();

                                updateSessionList();

                                Toast.makeText(
                                        this,
                                        "Session deleted",
                                        Toast.LENGTH_SHORT
                                ).show();
                            })
                            .setNegativeButton("Cancel", null)
                            .show();

                    return true;
                }
        );

        updateSessionList();
    }

    private void openSessionForm(Session session) {

        Intent intent = new Intent(
                this,
                AddSessionActivity.class
        );

        intent.putExtra("eventId", eventId);

        if (session != null) {

            intent.putExtra("sessionId", session.getId());
            intent.putExtra("sessionName", session.getName());
            intent.putExtra("sessionTime", session.getTime());
            intent.putExtra("sessionSpeaker", session.getSpeaker());
            intent.putExtra("sessionRoom", session.getRoom());
            intent.putExtra("sessionType", session.getType());
            intent.putExtra(
                    "sessionDescription",
                    session.getDescription()
            );
        }

        sessionLauncher.launch(intent);
    }
    private void openEventForm() {

        Intent intent = getIntent();

        Intent editIntent = new Intent(
                EventDetailsActivity.this,
                AddEvent.class
        );

        editIntent.putExtra("eventId", eventId);
        editIntent.putExtra("eventName", intent.getStringExtra("eventName"));
        editIntent.putExtra("eventDate", intent.getStringExtra("eventDate"));
        editIntent.putExtra("eventLocation", intent.getStringExtra("eventLocation"));
        editIntent.putExtra("eventOrganiser", intent.getStringExtra("eventOrganiser"));
        editIntent.putExtra("eventType", intent.getStringExtra("eventType"));
        editIntent.putExtra("eventStatus", intent.getStringExtra("eventStatus"));
        editIntent.putExtra("eventDescription", intent.getStringExtra("eventDescription"));
        editIntent.putExtra("contactEmail", intent.getStringExtra("contactEmail"));
        editIntent.putExtra("contactPhone", intent.getStringExtra("contactPhone"));

        eventLauncher.launch(editIntent);
    }

    private void displayEventDetails(Event event) {

        tvEventDetails.setText(
                "Event: " + event.getName() +
                        "\nDate: " + event.getDate() +
                        "\nLocation: " + event.getLocation() +
                        "\nOrganiser: " + event.getOrganiser() +
                        "\nType: " + event.getType() +
                        "\nStatus: " + event.getStatus() +
                        "\nDescription: " + event.getDescription() +
                        "\nContact Email: " + event.getContactEmail() +
                        "\nContact Phone: " + event.getContactPhone()
        );
    }

    private void updateSessionList() {

        String keyword = etSearchSessions.getText().toString().trim();

        // Get all sessions or search within this event
        if (keyword.isEmpty()) {
            sessionList = databaseHelper.getSessionsForEvent(eventId);
        } else {
            sessionList = databaseHelper.searchSessionsForEvent(
                    eventId,
                    keyword
            );
        }

        sessionDisplayList.clear();

        for (Session session : sessionList) {

            String display =
                    session.getName() +
                            "\nTime: " + session.getTime() +
                            "\nType: " + session.getType() +
                            "\nSpeaker: " +
                            (session.getSpeaker() == null ||
                                    session.getSpeaker().isEmpty()
                                    ? "Not provided"
                                    : session.getSpeaker());

            sessionDisplayList.add(display);
        }

        sessionAdapter.notifyDataSetChanged();

        // Always show the total number of sessions in this event
        int count = databaseHelper.getSessionCount(eventId);

        tvSessionCount.setText("Total Sessions: " + count);

        // Show an appropriate message
        if (sessionList.isEmpty()) {

            if (keyword.isEmpty()) {
                tvNoSessions.setText(
                        "No sessions have been added yet."
                );
            } else {
                tvNoSessions.setText(
                        "No matching sessions found."
                );
            }

            tvNoSessions.setVisibility(View.VISIBLE);
            lvSessions.setVisibility(View.GONE);

        } else {

            tvNoSessions.setVisibility(View.GONE);
            lvSessions.setVisibility(View.VISIBLE);
        }
    }
    private void syncEventToFirebase() {

        firebaseHelper.syncEvent(eventId,
                new FirebaseHelper.UploadCallback() {

                    @Override
                    public void onSuccess() {
                        Toast.makeText(
                                EventDetailsActivity.this,
                                "Event and sessions synchronised with Firebase",
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(
                                EventDetailsActivity.this,
                                "Firebase sync failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
