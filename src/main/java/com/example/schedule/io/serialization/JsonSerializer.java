package com.example.schedule.io.serialization;

import com.example.schedule.model.Lesson;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.example.schedule.io.serialization.migration.MigrationV2toV1;
import java.io.IOException;
import java.nio.file.Path;

public class JsonSerializer implements Serializer<ScheduleData> {

    private final ObjectMapper mapper;

    public JsonSerializer() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    @Override
    public String format() {
        return "json";
    }

    @Override
    public void save(ScheduleData data, Path file) throws IOException {
        //перед сохранением устанавливаем актуальную версию схемы
        data.setSchema_version(ScheduleData.CURRENT_SCHEMA_VERSION);

        mapper.writeValue(file.toFile(), data);
    }

    public void saveV1(ScheduleData data, Path file) throws IOException {
        ObjectNode dataNode = mapper.valueToTree(data);

        MigrationV2toV1.migrate(dataNode);

        mapper.writeValue(file.toFile(), dataNode);
    }

    public void saveV2(ScheduleData data, Path file) throws IOException {
        ObjectNode root = mapper.valueToTree(data);

        // Устанавливаем версию схемы 2
        root.put("schema_version", 2);

        // В версии 2 поле notes сохраняется,
        // а поле priority удаляется
        JsonNode lessonsNode = root.get("lessons");

        if (lessonsNode != null && lessonsNode.isArray()) {
            for (JsonNode lessonNode : lessonsNode) {
                if (lessonNode instanceof ObjectNode) {
                    ((ObjectNode) lessonNode).remove("priority");
                }
            }
        }

        mapper.writeValue(file.toFile(), root);
    }

    @Override
    public ScheduleData load(Path file) throws IOException {
        //сначала читаем файл как JSON-дерево
        JsonNode root = mapper.readTree(file.toFile());

        if (!(root instanceof ObjectNode)) {
            throw new IOException("Некорректный формат JSON");
        }

        ObjectNode dataNode = (ObjectNode) root;

        //если schema_version отсутствует, считаем файл версией 1
        int version = dataNode.has("schema_version")
                ? dataNode.get("schema_version").asInt()
                : 1;

        //файл более новой версии открыть нельзя
        if (version > ScheduleData.CURRENT_SCHEMA_VERSION) {
            throw new IOException(
                    "Версия файла " + version
                            + " новее поддерживаемой версии "
                            + ScheduleData.CURRENT_SCHEMA_VERSION
            );
        }

        JsonNode lessonsNode = dataNode.get("lessons");

        if (lessonsNode == null || !lessonsNode.isArray()) {
            throw new IOException(
                    "Некорректный файл: lessons должен быть массивом"
            );
        }

        for (JsonNode lessonNode : lessonsNode) {
            if (!(lessonNode instanceof ObjectNode)) {
                throw new IOException(
                        "Некорректный файл: занятие должно быть объектом"
                );
            }
        }

        //запоминаем, произошла ли миграция
        boolean migrated = version < ScheduleData.CURRENT_SCHEMA_VERSION;

        //миграция версии 1 в версию 2
        if (version == 1) {
            migrateV1toV2(dataNode);
            version = 2;
        }

        //миграция версии 2 в версию 3
        if (version == 2) {
            migrateV2toV3(dataNode);
            version = 3;
        }

        //преобразуем JSON-дерево в объект
        ScheduleData data = mapper.treeToValue(dataNode, ScheduleData.class);

        if (data.getLessons() != null) {
            for (Lesson lesson : data.getLessons()) {
                if (lesson.getDateTime() == null) {
                    throw new IOException(
                            "Некорректное занятие: отсутствует дата"
                    );
                }
            }
        }

        //устанавливаем флаг миграции
        data.setMigrated(migrated);

        return data;
    }

    private void migrateV1toV2(ObjectNode dataNode) throws IOException {
        JsonNode lessonsNode = dataNode.get("lessons");

        if (lessonsNode == null || !lessonsNode.isArray()) {
            throw new IOException(
                    "Некорректный файл: поле lessons отсутствует "
                            + "или не является массивом"
            );
        }

        //обрабатываем каждое занятие
        for (JsonNode lessonNode : lessonsNode) {
            if (!(lessonNode instanceof ObjectNode)) {
                throw new IOException(
                        "Некорректная запись занятия в JSON"
                );
            }

            ObjectNode lesson = (ObjectNode) lessonNode;

            if (!lesson.has("notes") || lesson.get("notes").isNull()) {
                lesson.put("notes", "");
            }
        }

        //обновляем версию схемы до 2
        dataNode.put("schema_version", 2);
    }

    private void migrateV2toV3(ObjectNode dataNode) throws IOException {
        JsonNode lessonsNode = dataNode.get("lessons");

        if (lessonsNode == null || !lessonsNode.isArray()) {
            throw new IOException(
                    "Некорректный файл: поле lessons отсутствует "
                            + "или не является массивом"
            );
        }

        //добавляем новое поле priority
        for (JsonNode lessonNode : lessonsNode) {
            if (!(lessonNode instanceof ObjectNode)) {
                throw new IOException(
                        "Некорректная запись занятия в JSON"
                );
            }

            ObjectNode lesson = (ObjectNode) lessonNode;

            if (!lesson.has("priority") || lesson.get("priority").isNull()) {
                lesson.put("priority", 0);
            }
        }

        //обновляем версию схемы до 3
        dataNode.put("schema_version", 3);
    }
}

