package com.example.schedule.io.serialization;

import com.example.schedule.model.Lesson;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class BinarySerializer implements Serializer<ScheduleData> {

    private static final int MAGIC = 0x53434844;
    private static final int BINARY_FORMAT_VERSION = 3;

    @Override
    public String format() {
        return "bin";
    }

    @Override
    public void save(ScheduleData data, Path file) throws IOException {
        data.setSchema_version(ScheduleData.CURRENT_SCHEMA_VERSION);

        try (DataOutputStream dos =
                     new DataOutputStream(Files.newOutputStream(file))) {
            dos.writeInt(MAGIC);
            dos.writeInt(BINARY_FORMAT_VERSION);

            ObjectOutputStream oos = new ObjectOutputStream(dos);
            oos.writeObject(data);
            oos.flush();
        }
    }

    public void saveV1(ScheduleData data, Path file) throws IOException {
        data.setSchema_version(1);

        try (DataOutputStream dos =
                     new DataOutputStream(Files.newOutputStream(file))) {
            dos.writeInt(MAGIC);
            dos.writeInt(1);

            ObjectOutputStream oos = new ObjectOutputStream(dos);
            oos.writeObject(data);
            oos.flush();
        }
    }

    @Override
    public ScheduleData load(Path file) throws IOException, ClassNotFoundException {

        try (DataInputStream dis =
                     new DataInputStream(Files.newInputStream(file))) {

            int magic = dis.readInt();

            if (magic != MAGIC) {
                throw new IOException("Invalid binary file header");
            }

            int formatVersion = dis.readInt();

            if (formatVersion > BINARY_FORMAT_VERSION || formatVersion < 1) {
                throw new IOException(
                        "Unsupported binary format version: " + formatVersion
                );
            }

            ObjectInputStream ois = new ObjectInputStream(dis);

            ScheduleData data = (ScheduleData) ois.readObject();

            int schemaVersion = data.getSchema_version();

            // Файл более новой версии открыть нельзя
            if (schemaVersion > ScheduleData.CURRENT_SCHEMA_VERSION) {
                throw new IOException(
                        "Unsupported schema version: " + schemaVersion
                );
            }

            boolean migrated = schemaVersion < ScheduleData.CURRENT_SCHEMA_VERSION;

            // миграция v1 - v2
            if (schemaVersion == 1) {
                if (data.getLessons() != null) {
                    for (Lesson lesson : data.getLessons()) {
                        if (lesson.getNotes() == null) {
                            lesson.setNotes("");
                        }
                    }
                }

                data.setSchema_version(2);
                schemaVersion = 2;
            }

            //миграция v2 - v3
            if (schemaVersion == 2) {
                if (data.getLessons() != null) {
                    for (Lesson lesson : data.getLessons()) {
                        lesson.setPriority(0);
                    }
                }

                data.setSchema_version(3);
                schemaVersion = 3;
            }

            data.setMigrated(migrated);

            return data;
        }
    }
}
