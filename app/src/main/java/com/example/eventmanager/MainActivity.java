
package com.example.eventmanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    Button buttonEventAdder;
    Button btnAdvancedSearch, btnClearSearch;

    EditText etSearchKeyword, etSearchDate, etSearchOrganiser;

    ListView listViewEvents;
    TextView textViewEventCount;

    DatabaseHelper databaseHelper;
    FirebaseHelper firebaseHelper;

    ArrayList<Event> eventList;
    ArrayList<String> eventDisplayList;

    ArrayAdapter<String> eventAdapter;

    ActivityResultLauncher<Intent> eventLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Connect XML views
        buttonEventAdder = findViewById(R.id.buttonEventAdder);
        listViewEvents = findViewById(R.id.listViewEvents);
        textViewEventCount = findViewById(R.id.textViewEventCount);

        etSearchKeyword = findViewById(R.id.etSearchKeyword);
        etSearchDate = findViewById(R.id.etSearchDate);
        etSearchOrganiser = findViewById(R.id.etSearchOrganiser);

        btnAdvancedSearch = findViewById(R.id.btnAdvancedSearch);
        btnClearSearch = findViewById(R.id.btnClearSearch);
        // Automatically search events whenever the keyword changes
        etSearchKeyword.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                String keyword = s.toString().trim();

                if (keyword.isEmpty()) {
                    updateEventList();
                } else {
                    ArrayList<Event> results =
                            databaseHelper.searchEvents(keyword);

                    displaySearchResults(results);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        // Create database helper
        databaseHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper(this);

        eventList = new ArrayList<>();
        eventDisplayList = new ArrayList<>();

        // Create ListView adapter
        eventAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                eventDisplayList
        );

        listViewEvents.setAdapter(eventAdapter);

        // Register Activity Result Launcher
        eventLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {

                        Intent data = result.getData();

                        int id = data.getIntExtra("eventId", -1);


                        Event event = new Event(
                                id,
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


                        if (id == -1) {

                            // Insert event into SQLite
                            long insertedId = databaseHelper.insertEvent(event);

                            if (insertedId != -1) {

                                Toast.makeText(this,
                                        "Event saved locally",
                                        Toast.LENGTH_SHORT).show();

                                // Synchronise the newly created event
                                syncEventToFirebase((int) insertedId);

                            } else {

                                Toast.makeText(this,
                                        "Failed to save event",
                                        Toast.LENGTH_SHORT).show();
                            }

                        } else {

                            // Update existing event in SQLite
                            int updatedRows = databaseHelper.updateEvent(event);

                            if (updatedRows > 0) {

                                Toast.makeText(this,
                                        "Event updated locally",
                                        Toast.LENGTH_SHORT).show();

                                // Synchronise the updated event
                                syncEventToFirebase(id);

                            } else {

                                Toast.makeText(this,
                                        "Failed to update event",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }

                        updateEventList();
                    }
                }
        );

        // Add Event button
        buttonEventAdder.setOnClickListener(view -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    AddEvent.class
            );

            eventLauncher.launch(intent);
        });
        // Search events by name or description

        // Advanced search by date and organiser
        btnAdvancedSearch.setOnClickListener(view -> {

            String date = etSearchDate.getText().toString().trim();

            String organiser =
                    etSearchOrganiser.getText().toString().trim();

            if (date.isEmpty() && organiser.isEmpty()) {
                Toast.makeText(this,
                        "Enter a date or organiser",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            ArrayList<Event> results =
                    databaseHelper.advancedSearchEvents(date, organiser);

            displaySearchResults(results);
        });


    // Clear search and restore all events
        btnClearSearch.setOnClickListener(view -> {

            etSearchKeyword.setText("");
            etSearchDate.setText("");
            etSearchOrganiser.setText("");

            updateEventList();
        });

        // Tap an event to edit it

        listViewEvents.setOnItemClickListener(
                (parent, view, position, id) -> {

                    Event selectedEvent = eventList.get(position);

                    Intent intent = new Intent(
                            MainActivity.this,
                            EventDetailsActivity.class
                    );

                    intent.putExtra("eventId", selectedEvent.getId());
                    intent.putExtra("eventName", selectedEvent.getName());
                    intent.putExtra("eventDate", selectedEvent.getDate());
                    intent.putExtra("eventLocation", selectedEvent.getLocation());
                    intent.putExtra("eventOrganiser", selectedEvent.getOrganiser());
                    intent.putExtra("eventType", selectedEvent.getType());
                    intent.putExtra("eventStatus", selectedEvent.getStatus());
                    intent.putExtra("eventDescription", selectedEvent.getDescription());
                    intent.putExtra("contactEmail", selectedEvent.getContactEmail());
                    intent.putExtra("contactPhone", selectedEvent.getContactPhone());

                    startActivity(intent);
                }
        );


        // Long press an event to delete it
        listViewEvents.setOnItemLongClickListener(
                (parent, view, position, id) -> {

                    Event selectedEvent = eventList.get(position);

                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Delete Event")
                            .setMessage(
                                    "Are you sure you want to delete "
                                            + selectedEvent.getName() + "?"
                            )
                            .setPositiveButton("Delete", (dialog, which) -> {

                                int deletedEventId = selectedEvent.getId();

                                // Delete from SQLite
                                databaseHelper.deleteEvent(deletedEventId);

                                // Delete from Firebase
                                firebaseHelper.deleteCloudEvent(
                                        deletedEventId,
                                        new FirebaseHelper.UploadCallback() {

                                            @Override
                                            public void onSuccess() {
                                                Toast.makeText(MainActivity.this,
                                                        "Cloud event deleted",
                                                        Toast.LENGTH_SHORT).show();
                                            }

                                            @Override
                                            public void onFailure(Exception e) {
                                                Toast.makeText(MainActivity.this,
                                                        "Cloud deletion failed: " + e.getMessage(),
                                                        Toast.LENGTH_LONG).show();
                                            }
                                        }
                                );

                                updateEventList();

                                Toast.makeText(
                                        MainActivity.this,
                                        "Event deleted",
                                        Toast.LENGTH_SHORT
                                ).show();
                            })
                            .setNegativeButton("Cancel", null)
                            .show();

                    return true;
                }
        );

// Load saved events when the app opens
        updateEventList();

// Synchronise all existing SQLite events with Firebase
        firebaseHelper.syncAllEvents(
                new FirebaseHelper.UploadCallback() {

                    @Override
                    public void onSuccess() {

                        Toast.makeText(MainActivity.this,
                                "Existing events synchronised with Firebase",
                                Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(MainActivity.this,
                                "Initial synchronisation failed: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
    @Override
    protected void onResume() {
        super.onResume();

        updateEventList();
    }
    private void displaySearchResults(ArrayList<Event> results) {

        eventList.clear();
        eventDisplayList.clear();

        eventList.addAll(results);

        for (Event event : results) {

            String displayText =
                    event.getName()
                            + "\nDate: " + event.getDate()
                            + "\nLocation: " + event.getLocation()
                            + "\nType: " + event.getType()
                            + "\nStatus: " + event.getStatus()
                            + "\nSessions: " +
                            databaseHelper.getSessionCount(event.getId());

            eventDisplayList.add(displayText);
        }

        eventAdapter.notifyDataSetChanged();

        textViewEventCount.setText(
                "Search Results: " + results.size()
        );

        if (results.isEmpty()) {
            textViewEventCount.setText("No matching events found.");
        }
    }
    private void updateEventList() {

        // Get the latest events from SQLite
        eventList = databaseHelper.getAllEvents();

        eventDisplayList.clear();

        for (Event event : eventList) {

            String displayText =
                    event.getName()
                            + "\nDate: " + event.getDate()
                            + "\nLocation: " + event.getLocation()
                            + "\nType: " + event.getType()
                            + "\nStatus: " + event.getStatus()
                            + "\nSessions: " + databaseHelper.getSessionCount(event.getId());


            eventDisplayList.add(displayText);
        }

        eventAdapter.notifyDataSetChanged();

        // Update event count
        textViewEventCount.setText(
                "Total Events: " + eventList.size()
        );

        // Update empty message
        if (eventList.isEmpty()) {
            textViewEventCount.setText(
                    "There is currently no event"
            );
        }
    }
    private boolean isInternetAvailable() {

        ConnectivityManager connectivityManager =
                (ConnectivityManager) getSystemService(
                        Context.CONNECTIVITY_SERVICE
                );

        if (connectivityManager == null) {
            return false;
        }

        Network network = connectivityManager.getActiveNetwork();

        if (network == null) {
            return false;
        }

        NetworkCapabilities capabilities =
                connectivityManager.getNetworkCapabilities(network);

        return capabilities != null
                && capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
    private void syncEventToFirebase(int eventId) {

        if (!isInternetAvailable()) {

            Toast.makeText(this,
                    "Saved locally. Firebase sync pending internet.",
                    Toast.LENGTH_LONG).show();

            return;
        }

        firebaseHelper.syncEvent(eventId,
                new FirebaseHelper.UploadCallback() {

                    @Override
                    public void onSuccess() {

                        Toast.makeText(MainActivity.this,
                                "Event synchronised with Firebase",
                                Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(MainActivity.this,
                                "Firebase sync failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
