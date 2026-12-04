
package com.example.schedule.io.serialization.migration;

import com.example.schedule.io.serialization.ScheduleData;
import com.example.schedule.model.Lesson;

public class BinaryMigrationV2toV1 {

    public static ScheduleData migrate(ScheduleData data) {
        if (data.getLessons() != null) {
            for (Lesson lesson : data.getLessons()) {
                lesson.setNotes("");
                lesson.setPriority(0);
            }
        }

        data.setSchema_version(1);
        return data;
    }
}
