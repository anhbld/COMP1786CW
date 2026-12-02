
package com.example.eventmanager;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AddSessionActivity extends AppCompatActivity {

    EditText etSessionName, etSessionTime;
    EditText etSessionSpeaker, etSessionRoom;
    EditText etSessionDescription;

    Spinner spSessionType;
    Button btnSaveSession;

    int sessionId = -1;
    int eventId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_session);

        etSessionName = findViewById(R.id.etSessionName);
        etSessionTime = findViewById(R.id.etSessionTime);
        etSessionSpeaker = findViewById(R.id.etSessionSpeaker);
        etSessionRoom = findViewById(R.id.etSessionRoom);
        etSessionDescription = findViewById(R.id.etSessionDescription);

        spSessionType = findViewById(R.id.spSessionType);
        btnSaveSession = findViewById(R.id.btnSaveSession);

        ArrayAdapter<CharSequence> adapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.session_types,
                        android.R.layout.simple_spinner_item
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spSessionType.setAdapter(adapter);

        Intent intent = getIntent();

        eventId = intent.getIntExtra("eventId", -1);
        sessionId = intent.getIntExtra("sessionId", -1);

        if (eventId == -1) {
            Toast.makeText(this,
                    "Invalid event",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (sessionId != -1) {
            setTitle("Edit Session");
            btnSaveSession.setText("Update Session");

            etSessionName.setText(
                    intent.getStringExtra("sessionName")
            );

            etSessionTime.setText(
                    intent.getStringExtra("sessionTime")
            );

            etSessionSpeaker.setText(
                    intent.getStringExtra("sessionSpeaker")
            );

            etSessionRoom.setText(
                    intent.getStringExtra("sessionRoom")
            );

            etSessionDescription.setText(
                    intent.getStringExtra("sessionDescription")
            );

            setSpinnerSelection(
                    intent.getStringExtra("sessionType")
            );

        } else {
            setTitle("Add Session");
        }

        btnSaveSession.setOnClickListener(view -> saveSession());
    }

    private void setSpinnerSelection(String value) {

        if (value == null) return;

        for (int i = 0; i < spSessionType.getCount(); i++) {
            if (spSessionType.getItemAtPosition(i)
                    .toString().equals(value)) {
                spSessionType.setSelection(i);
                break;
            }
        }
    }

    private void saveSession() {

        String name = etSessionName.getText().toString().trim();
        String time = etSessionTime.getText().toString().trim();

        String speaker =
                etSessionSpeaker.getText().toString().trim();

        String room =
                etSessionRoom.getText().toString().trim();

        String description =
                etSessionDescription.getText().toString().trim();

        String type = spSessionType.getSelectedItem().toString();

        if (name.isEmpty()) {
            etSessionName.setError("Please enter the session name");
            etSessionName.requestFocus();
            return;
        }

        if (time.isEmpty()) {
            etSessionTime.setError("Please enter the session time");
            etSessionTime.requestFocus();
            return;
        }

        Intent result = new Intent();

        result.putExtra("sessionId", sessionId);
        result.putExtra("eventId", eventId);
        result.putExtra("sessionName", name);
        result.putExtra("sessionTime", time);
        result.putExtra("sessionSpeaker", speaker);
        result.putExtra("sessionRoom", room);
        result.putExtra("sessionType", type);
        result.putExtra("sessionDescription", description);

        setResult(RESULT_OK, result);
        finish();
    }
}
