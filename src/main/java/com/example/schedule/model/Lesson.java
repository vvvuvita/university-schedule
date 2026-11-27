
package com.example.schedule.model;

import java.time.LocalDateTime;
import java.util.UUID;
import java.io.Serializable;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Lecture.class, name = "lecture"),
        @JsonSubTypes.Type(value = Practice.class, name = "practice"),
        @JsonSubTypes.Type(value = CancelledLesson.class, name = "cancelled")
})

public class Lesson implements Serializable {

    private static final long serialVersionUID = 1L;

    protected UUID id;
    protected LocalDateTime dateTime;
    protected String group;
    protected String discipline;
    protected String room;
    protected String teacher;
    protected String notes;

    private int priority = 0;

    public Lesson() {
        this.id = UUID.randomUUID();
        this.notes = "";
    }

    public Lesson(LocalDateTime dateTime, String group, String discipline,
                  String room, String teacher) {
        this();
        this.dateTime = dateTime;
        this.group = group;
        this.discipline = discipline;
        this.room = room;
        this.teacher = teacher;
    }

    // Геттеры

    public UUID getId() {
        return id;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public String getGroup() {
        return group;
    }

    public String getDiscipline() {
        return discipline;
    }

    public String getRoom() {
        return room;
    }

    public String getTeacher() {
        return teacher;
    }

    public String getNotes() {
        return notes;
    }

    public int getPriority() {
        return priority;
    }

    // Сеттеры

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public void setDiscipline(String discipline) {
        this.discipline = discipline;
    }

    public void setRoom(String room) {
        this.room = room;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    @Override
    public String toString() {
        return "Lesson{" +
                "date-time=" + dateTime +
                ", group=" + group +
                ", discipline=" + discipline +
                ", room=" + room +
                ", teacher=" + teacher +
                '}';
    }
}


