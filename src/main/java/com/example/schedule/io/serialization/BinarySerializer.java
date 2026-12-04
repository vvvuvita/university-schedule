package com.example.schedule.io.serialization;

import com.example.schedule.model.Lesson;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class BinarySerializer implements Serializer<ScheduleData> {

    private static final int MAGIC = 0x53434844;
    private static final int BINARY_FORMAT_VERSION = 3;

    @Override
    public String format() {
        return "bin";
    }

    //сохранение в текущую версию — v3
    @Override
    public void save(ScheduleData data, Path file) throws IOException {
        saveVersion(data, file, 3);
    }

    //сохранение в версию v1
    public void saveV1(ScheduleData data, Path file) throws IOException {
        saveVersion(data, file, 1);
    }

    //сохранение в версию v2
    public void saveV2(ScheduleData data, Path file) throws IOException {
        saveVersion(data, file, 2);
    }

    //сохранение данных в указанную версию
    private void saveVersion(
            ScheduleData source,
            Path file,
            int version
    ) throws IOException {

        if (version < 1 || version > BINARY_FORMAT_VERSION) {
            throw new IOException("Неподдерживаемая версия схемы: " + version);
        }

        ScheduleData exportData = copyForExport(source);

        //подготавливаем поля в соответствии с выбранной версией
        if (exportData.getLessons() != null) {
            for (Lesson lesson : exportData.getLessons()) {
                if (version == 1) {
                    lesson.setNotes("");
                    lesson.setPriority(0);
                } else if (version == 2) {
                    lesson.setPriority(0);
                }
            }
        }

        exportData.setSchema_version(version);

        //записываем заголовок файла и данные
        try (DataOutputStream dos =
                     new DataOutputStream(Files.newOutputStream(file))) {

            dos.writeInt(MAGIC);
            dos.writeInt(version);

            ObjectOutputStream oos = new ObjectOutputStream(dos);
            oos.writeObject(exportData);
            oos.flush();
        }
    }

    private ScheduleData copyForExport(ScheduleData source)
            throws IOException {

        ScheduleData copy = new ScheduleData();
        copy.setSchema_version(source.getSchema_version());

        List<Lesson> lessonsCopy = new ArrayList<>();

        if (source.getLessons() != null) {
            for (Lesson lesson : source.getLessons()) {
                try {
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();

                    ObjectOutputStream out = new ObjectOutputStream(buffer);
                    out.writeObject(lesson);
                    out.flush();

                    ObjectInputStream in = new ObjectInputStream(
                            new ByteArrayInputStream(buffer.toByteArray())
                    );

                    lessonsCopy.add((Lesson) in.readObject());

                } catch (ClassNotFoundException e) {
                    throw new IOException(
                            "Не удалось скопировать занятие", e
                    );
                }
            }
        }

        copy.setLessons(lessonsCopy);
        return copy;
    }

    //загрузка расписания из бинарного файла
    @Override
    public ScheduleData load(Path file)
            throws IOException, ClassNotFoundException {

        try (DataInputStream dis =
                     new DataInputStream(Files.newInputStream(file))) {

            int magic = dis.readInt();

            if (magic != MAGIC) {
                throw new IOException("Некорректный заголовок бинарного файла");
            }

            int formatVersion = dis.readInt();

            if (formatVersion < 1
                    || formatVersion > BINARY_FORMAT_VERSION) {
                throw new IOException(
                        "Неподдерживаемая версия бинарного формата: "
                                + formatVersion
                );
            }

            ObjectInputStream ois = new ObjectInputStream(dis);

            ScheduleData data = (ScheduleData) ois.readObject();

            int schemaVersion = data.getSchema_version();

            if (schemaVersion < 1 || schemaVersion > 3) {
                throw new IOException(
                        "Неподдерживаемая версия схемы: " + schemaVersion
                );
            }

            boolean migrated = schemaVersion < 3;

            //миграция с версии v1 на версию v2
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

            //миграция с версии v2 на версию v3
            if (schemaVersion == 2) {
                if (data.getLessons() != null) {
                    for (Lesson lesson : data.getLessons()) {
                        lesson.setPriority(0);
                    }
                }

                data.setSchema_version(3);
            }

            data.setMigrated(migrated);

            return data;
        }
    }
}
