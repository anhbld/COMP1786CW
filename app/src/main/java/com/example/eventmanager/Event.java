
package com.example.eventmanager;

public class Event {

    private int id;
    private String name;
    private String date;
    private String location;
    private String organiser;
    private String type;
    private String status;

    private String description;
    private String contactEmail;
    private String contactPhone;

    // Constructor with all fields
    public Event(int id, String name, String date,
                 String location, String organiser,
                 String type, String status,
                 String description, String contactEmail,
                 String contactPhone) {

        this.id = id;
        this.name = name;
        this.date = date;
        this.location = location;
        this.organiser = organiser;
        this.type = type;
        this.status = status;
        this.description = description;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
    }

    // Backwards-compatible constructor
    public Event(int id, String name, String date,
                 String location, String organiser,
                 String type, String status) {

        this(id, name, date, location, organiser,
                type, status, "", "", "");
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDate() { return date; }
    public String getLocation() { return location; }
    public String getOrganiser() { return organiser; }
    public String getType() { return type; }
    public String getStatus() { return status; }

    public String getDescription() { return description; }
    public String getContactEmail() { return contactEmail; }
    public String getContactPhone() { return contactPhone; }
}
