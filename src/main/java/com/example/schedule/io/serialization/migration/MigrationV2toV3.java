package com.example.schedule.io.serialization.migration;

import com.example.schedule.io.serialization.ScheduleData;
import com.example.schedule.model.Lesson;

public class MigrationV2toV3 {

    public static void migrate(ScheduleData data) {
        if (data.getLessons() != null) {
            for (Lesson lesson : data.getLessons()) {
                lesson.setPriority(0);
            }
        }

        data.setSchema_version(3);
        data.setMigrated(true);
    }
}
