package com.example.schedule.io.serialization;

import com.example.schedule.model.Lesson;
import java.io.Serializable;
import java.util.List;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

public class ScheduleData implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int CURRENT_SCHEMA_VERSION = 3;

    private int schema_version = 1;
    private List<Lesson> lessons;

    //флаг, показывающий, произошла ли миграция при загрузке
    private transient boolean migrated;

    public ScheduleData() {
    }

    public ScheduleData(List<Lesson> lessons) {
        this.lessons = lessons;
        this.schema_version = CURRENT_SCHEMA_VERSION;
    }

    public int getSchema_version() {
        return schema_version;
    }

    public void setSchema_version(int schema_version) {
        this.schema_version = schema_version;
    }

    public List<Lesson> getLessons() {
        return lessons;
    }

    public void setLessons(List<Lesson> lessons) {
        this.lessons = lessons;
    }

    public boolean isMigrated() {
        return migrated;
    }

    public void setMigrated(boolean migrated) {
        this.migrated = migrated;
    }

    private void writeObject(ObjectOutputStream out) throws IOException {
        out.defaultWriteObject();
    }

    private void readObject(ObjectInputStream in)
            throws IOException, ClassNotFoundException {
        in.defaultReadObject();

        if (schema_version == 0) {
            schema_version = 1;
        }
    }
}
