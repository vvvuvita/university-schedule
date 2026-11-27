package com.example.schedule.serialization;

import com.example.schedule.io.serialization.BinarySerializer;
import com.example.schedule.io.serialization.ScheduleData;
import com.example.schedule.model.Lesson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BinaryMigrationTest {
    @Test
    void migratesVersion1ToVersion3(@TempDir Path tempDir) throws Exception {

        //создаём старые данные (версия 1)
        Lesson lesson = new Lesson();
        lesson.setNotes(null);

        ScheduleData oldData = new ScheduleData(List.of(lesson));
        oldData.setSchema_version(1);

        //создаём временный бинарный файл
        Path file = tempDir.resolve("schedule.bin");

        //записываем данные в файл с заголовком версии 1
        try (DataOutputStream dos =
                     new DataOutputStream(Files.newOutputStream(file))) {

            dos.writeInt(0x53434844); // MAGIC: SCHD
            dos.writeInt(1);          // версия бинарного формата

            ObjectOutputStream oos = new ObjectOutputStream(dos);
            oos.writeObject(oldData);
            oos.flush();
        }

        //загружаем файл новым сериализатором
        BinarySerializer serializer = new BinarySerializer();
        ScheduleData migratedData = serializer.load(file);

        //проверяем миграцию до версии 3
        assertEquals(3, migratedData.getSchema_version());

        //проверяем notes
        assertEquals("", migratedData.getLessons().get(0).getNotes());

        //проверяем новое поле priority
        assertEquals(0, migratedData.getLessons().get(0).getPriority());

        //проверяем флаг миграции
        assertTrue(migratedData.isMigrated());
    }

    @Test
    void shouldRejectFutureSchemaVersion(@TempDir Path tempDir) throws Exception {

        Path file = tempDir.resolve("future.bin");

        ScheduleData data = new ScheduleData(List.of());
        data.setSchema_version(4);

        //создаём файл с корректным бинарным заголовком
        try (DataOutputStream dos =
                     new DataOutputStream(Files.newOutputStream(file))) {

            dos.writeInt(0x53434844); // MAGIC: SCHD
            dos.writeInt(3);          // текущая версия бинарного формата

            ObjectOutputStream oos = new ObjectOutputStream(dos);
            oos.writeObject(data);
            oos.flush();
        }

        BinarySerializer serializer = new BinarySerializer();

        assertThrows(IOException.class, () -> serializer.load(file));
    }
}
