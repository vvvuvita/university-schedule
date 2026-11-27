package com.example.schedule.serialization;

import com.example.schedule.io.serialization.JsonSerializer;
import com.example.schedule.io.serialization.ScheduleData;
import com.example.schedule.model.Lesson;
import com.example.schedule.model.Lecture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonMigrationTest {

    @Test
    void migrates_v1_file_to_v3_and_fills_new_fields() throws Exception {
        //находим тестовый файл версии 1
        Path file = Path.of(
                getClass()
                        .getResource("/schedule-v1.json")
                        .toURI()
        );

        //создаём сериализатор
        JsonSerializer serializer = new JsonSerializer();

        //загружаем файл: миграция должна произойти автоматически
        ScheduleData data = serializer.load(file);

        //проверяем версию после миграции
        assertEquals(
                ScheduleData.CURRENT_SCHEMA_VERSION,
                data.getSchema_version()
        );

        //проверяем, что занятия не потерялись
        List<Lesson> lessons = data.getLessons();

        assertEquals(2, lessons.size());

        //проверяем заполнение notes
        assertEquals("", lessons.get(0).getNotes());
        assertEquals("", lessons.get(1).getNotes());

        //проверяем заполнение priority
        assertEquals(0, lessons.get(0).getPriority());
        assertEquals(0, lessons.get(1).getPriority());

        //проверяем флаг миграции
        assertTrue(data.isMigrated());
    }

    @Test
    void shouldRejectInvalidLessonsStructure(@TempDir Path tempDir)
            throws IOException {
        Path file = tempDir.resolve("invalid.json");

        Files.writeString(file, """
            {
              "schema_version": 2,
              "lessons": "invalid"
            }
            """);

        JsonSerializer serializer = new JsonSerializer();

        assertThrows(IOException.class, () -> serializer.load(file));
    }

    @Test
    void shouldRejectLessonWithoutDate(@TempDir Path tempDir)
            throws IOException {
        Path file = tempDir.resolve("no-date.json");

        Files.writeString(file, """
            {
              "schema_version": 2,
              "lessons": [
                {
                  "type": "lecture",
                  "group": "ИС-21",
                  "discipline": "Java",
                  "room": "101",
                  "teacher": "Иванов"
                }
              ]
            }
            """);

        JsonSerializer serializer = new JsonSerializer();

        assertThrows(IOException.class, () -> serializer.load(file));
    }

    @Test
    void shouldExportV3ToV1(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("downgraded.json");

        JsonSerializer serializer = new JsonSerializer();

        //создаём занятие с notes и priority
        Lesson lesson = new Lecture();
        lesson.setDiscipline("Java");
        lesson.setGroup("ИС-21");
        lesson.setRoom("101");
        lesson.setTeacher("Иванов");
        lesson.setNotes("Важная заметка");
        lesson.setPriority(5);

        ScheduleData data = new ScheduleData(List.of(lesson));

        //экспортируем в версию 1
        serializer.saveV1(data, file);

        //читаем полученный JSON
        String json = Files.readString(file);

        //проверяем версию
        assertTrue(json.contains("\"schema_version\""));
        assertTrue(json.contains("\"schema_version\" : 1")
                || json.contains("\"schema_version\": 1")
                || json.contains("\"schema_version\":1"));

        //проверяем, что новые поля отсутствуют
        assertFalse(json.contains("notes"));
        assertFalse(json.contains("priority"));

        //проверяем сохранение остальных данных
        assertTrue(json.contains("Java"));
        assertTrue(json.contains("ИС-21"));
    }

    @Test
    void shouldRejectFutureSchemaVersion(@TempDir Path tempDir)
            throws IOException {
        Path file = tempDir.resolve("future.json");

        Files.writeString(file, """
            {
              "schema_version": 4,
              "lessons": []
            }
            """);

        JsonSerializer serializer = new JsonSerializer();

        assertThrows(IOException.class, () -> serializer.load(file));
    }
}


