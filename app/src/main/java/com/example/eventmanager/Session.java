
package com.example.eventmanager;

public class Session {

    private int id;
    private int eventId;

    private String name;
    private String time;
    private String speaker;
    private String room;
    private String type;
    private String description;

    public Session(int id, int eventId, String name,
                   String time, String speaker,
                   String room, String type,
                   String description) {

        this.id = id;
        this.eventId = eventId;
        this.name = name;
        this.time = time;
        this.speaker = speaker;
        this.room = room;
        this.type = type;
        this.description = description;
    }

    public int getId() { return id; }
    public int getEventId() { return eventId; }
    public String getName() { return name; }
    public String getTime() { return time; }
    public String getSpeaker() { return speaker; }
    public String getRoom() { return room; }
    public String getType() { return type; }
    public String getDescription() { return description; }
}
