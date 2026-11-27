package com.example.schedule.io.serialization.migration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;

public class MigrationV2toV1 {

    public static ObjectNode migrate(ObjectNode data) throws IOException {
        JsonNode lessonsNode = data.get("lessons");

        if (lessonsNode != null && lessonsNode.isArray()) {
            for (JsonNode lessonNode : lessonsNode) {
                if (lessonNode instanceof ObjectNode) {
                    ObjectNode lesson = (ObjectNode) lessonNode;
                    lesson.remove("notes");
                    lesson.remove("priority");
                }
            }
        }

        data.put("schema_version", 1);
        return data;
    }
}
