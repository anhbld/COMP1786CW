
package com.example.eventmanager;

import android.app.DatePickerDialog;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddEvent extends AppCompatActivity {

    EditText etEventName, etLocation, etOrganiser;
    EditText etEventDescription, etContactEmail, etContactPhone;

    Button btnSelectDate, btnSaveEvent;
    TextView tvSelectedDate;

    Spinner spEventType, spEventStatus;

    DatabaseHelper databaseHelper;

    String selectedDate = "";
    int eventId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_event);

        databaseHelper = new DatabaseHelper(this);

        etEventName = findViewById(R.id.editTextName);
        etLocation = findViewById(R.id.editTextLocation);
        etOrganiser = findViewById(R.id.editTextOrganiser);

        etEventDescription = findViewById(R.id.editTextDescription);
        etContactEmail = findViewById(R.id.editTextTextEmailAddress);
        etContactPhone = findViewById(R.id.editTextPhone);

        btnSelectDate = findViewById(R.id.buttonDatePicker);
        btnSaveEvent = findViewById(R.id.buttonAddEvent);

        tvSelectedDate = findViewById(R.id.textViewDateDisplay);

        spEventType = findViewById(R.id.spinnerEventType);
        spEventStatus = findViewById(R.id.spinnerEventStatus);

        setupSpinners();

        Intent intent = getIntent();
        eventId = intent.getIntExtra("eventId", -1);

        if (eventId != -1) {
            setTitle("Edit Event");
            btnSaveEvent.setText("Review Changes");
            loadEvent(intent);
        } else {
            setTitle("Add Event");
        }

        btnSelectDate.setOnClickListener(view -> showDatePicker());

        btnSaveEvent.setOnClickListener(view -> validateAndReview());
    }

    private void setupSpinners() {

        ArrayAdapter<CharSequence> typeAdapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.event_types,
                        android.R.layout.simple_spinner_item
                );

        typeAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spEventType.setAdapter(typeAdapter);

        ArrayAdapter<CharSequence> statusAdapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.event_statuses,
                        android.R.layout.simple_spinner_item
                );

        statusAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spEventStatus.setAdapter(statusAdapter);
    }

    private void loadEvent(Intent intent) {

        etEventName.setText(intent.getStringExtra("eventName"));
        etLocation.setText(intent.getStringExtra("eventLocation"));
        etOrganiser.setText(intent.getStringExtra("eventOrganiser"));

        etEventDescription.setText(
                intent.getStringExtra("eventDescription")
        );

        etContactEmail.setText(
                intent.getStringExtra("contactEmail")
        );

        etContactPhone.setText(
                intent.getStringExtra("contactPhone")
        );

        selectedDate = intent.getStringExtra("eventDate");

        if (selectedDate != null) {
            tvSelectedDate.setText(selectedDate);
        }

        setSpinnerSelection(
                spEventType,
                intent.getStringExtra("eventType")
        );

        setSpinnerSelection(
                spEventStatus,
                intent.getStringExtra("eventStatus")
        );
    }

    private void setSpinnerSelection(Spinner spinner, String value) {

        if (value == null) return;

        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i).toString().equals(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog picker = new DatePickerDialog(
                this,
                (datePicker, year, month, day) -> {

                    selectedDate = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            day,
                            month + 1,
                            year
                    );

                    tvSelectedDate.setText(selectedDate);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    private boolean isValidDate(String date) {

        SimpleDateFormat format =
                new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        format.setLenient(false);

        try {
            Date parsedDate = format.parse(date);

            return parsedDate != null &&
                    format.format(parsedDate).equals(date);

        } catch (ParseException e) {
            return false;
        }
    }

    private void validateAndReview() {

        String name = etEventName.getText().toString().trim();
        String location = etLocation.getText().toString().trim();
        String organiser = etOrganiser.getText().toString().trim();

        String description =
                etEventDescription.getText().toString().trim();

        String email = etContactEmail.getText().toString().trim();
        String phone = etContactPhone.getText().toString().trim();

        String type = spEventType.getSelectedItem().toString();
        String status = spEventStatus.getSelectedItem().toString();

        // Required field validation
        if (name.isEmpty()) {
            etEventName.setError("Please enter the event name");
            etEventName.requestFocus();
            return;
        }

        if (selectedDate.isEmpty()) {
            Toast.makeText(this,
                    "Please select an event date",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isValidDate(selectedDate)) {
            Toast.makeText(this,
                    "Please enter a valid date (DD/MM/YYYY)",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (location.isEmpty()) {
            etLocation.setError("Please enter the event location");
            etLocation.requestFocus();
            return;
        }

        if (organiser.isEmpty()) {
            etOrganiser.setError("Please enter the organiser");
            etOrganiser.requestFocus();
            return;
        }

        // Optional email validation
        if (!email.isEmpty() &&
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            etContactEmail.setError("Please enter a valid email address");
            etContactEmail.requestFocus();
            return;
        }

        // Optional phone validation
        if (!phone.isEmpty()) {

            String digits = phone.replaceAll("[^0-9]", "");

            if (!Patterns.PHONE.matcher(phone).matches()
                    || digits.length() < 7
                    || digits.length() > 15) {

                etContactPhone.setError("Please enter a valid phone number");
                etContactPhone.requestFocus();
                return;
            }
        }

        // Duplicate check: same event name and date
        if (databaseHelper.isDuplicateEvent(name, selectedDate, eventId)) {

            etEventName.setError(
                    "An event with this name and date already exists"
            );

            etEventName.requestFocus();
            return;
        }

        // All validation passed. Show confirmation.
        showConfirmation(
                name, selectedDate, location, organiser,
                type, status, description, email, phone
        );
    }

    private void showConfirmation(
            String name,
            String date,
            String location,
            String organiser,
            String type,
            String status,
            String description,
            String email,
            String phone) {

        String details =
                "Event Name: " + name +
                        "\nDate: " + date +
                        "\nLocation: " + location +
                        "\nOrganiser: " + organiser +
                        "\nType: " + type +
                        "\nStatus: " + status +
                        "\nDescription: " +
                        (description.isEmpty() ? "Not provided" : description) +
                        "\nContact Email: " +
                        (email.isEmpty() ? "Not provided" : email) +
                        "\nContact Phone: " +
                        (phone.isEmpty() ? "Not provided" : phone);

        new AlertDialog.Builder(this)
                .setTitle("Confirm Event Details")
                .setMessage(details)
                .setNegativeButton("Edit", (dialog, which) -> {
                    // Dialog closes; form remains available.
                })
                .setPositiveButton("Confirm", (dialog, which) -> {

                    Intent result = new Intent();

                    result.putExtra("eventId", eventId);
                    result.putExtra("eventName", name);
                    result.putExtra("eventDate", date);
                    result.putExtra("eventLocation", location);
                    result.putExtra("eventOrganiser", organiser);
                    result.putExtra("eventType", type);
                    result.putExtra("eventStatus", status);

                    result.putExtra("eventDescription", description);
                    result.putExtra("contactEmail", email);
                    result.putExtra("contactPhone", phone);

                    setResult(RESULT_OK, result);
                    finish();
                })
                .show();
    }
}
