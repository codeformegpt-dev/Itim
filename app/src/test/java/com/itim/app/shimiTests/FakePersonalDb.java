package com.itim.app.shimiTests;

import com.itim.app.model.state.DailySchedule;
import com.itim.app.model.state.FixedPace;
import com.itim.app.model.state.Mode;
import com.itim.app.model.state.Progress;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * מסד אישי מזויף: המצב של הלומד.
 * בניגוד ל-FakeContentDb, כאן הרשימות משתנות (ArrayList רגיל), כי הלומד כותב:
 * "סיימתי", שמירת מקום, התחלה מחדש.
 * המתודות כאן מחליפות את ה-DAO (DailyTrackDao, ProgressDao).
 */
public final class FakePersonalDb {

    private static final List<DailySchedule> dailySchedules = new ArrayList<>();
    private static final List<FixedPace> fixedPaces = new ArrayList<>();
    private static final List<Progress> progressRows = new ArrayList<>();

    // במקום autoGenerate של Room: המזהה הבא שיינתן לשורה חדשה
    private static long nextId = 1;

    // מצב התחלתי: במשנה הלומד בחר "שתי משניות ליום" (לוח 3002).
    // שאר המקורות בלי שורה, ולכן לפי ברירת המחדל שלהם.
    static {
        long id = nextId++;
        dailySchedules.add(new DailySchedule(id, 3L, 0, null));
        fixedPaces.add(new FixedPace(id, 3002L));
    }

    private FakePersonalDb() {
    }

    // ===== daily_schedules =====

    /** השורה של המקור, או null אם אין. */
    public static DailySchedule getDailySchedule(long sourceId) {
        for (DailySchedule d : dailySchedules) {
            if (d.getSourceId() == sourceId) {
                return d;
            }
        }
        return null;
    }

    /** מוסיף שורה חדשה ומחזיר את ה-id שלה. */
    public static long insertDailySchedule(long sourceId, int offsetDays, LocalDate lastCompletedDate) {
        long id = nextId++;
        dailySchedules.add(new DailySchedule(id, sourceId, offsetDays, lastCompletedDate));
        return id;
    }

    /** לאובייקטים של model אין setters, ולכן "עדכון" = החלפת האובייקט ברשימה. */
    public static void replaceDailySchedule(DailySchedule updated) {
        for (int i = 0; i < dailySchedules.size(); i++) {
            if (dailySchedules.get(i).getId() == updated.getId()) {
                dailySchedules.set(i, updated);
                return;
            }
        }
    }

    // ===== fixed_paces =====

    public static FixedPace getFixedPace(long dailyScheduleId) {
        for (FixedPace p : fixedPaces) {
            if (p.getDailyScheduleId() == dailyScheduleId) {
                return p;
            }
        }
        return null;
    }

    public static void insertFixedPace(long dailyScheduleId, long sourceScheduleId) {
        fixedPaces.add(new FixedPace(dailyScheduleId, sourceScheduleId));
    }

    // ===== progress =====

    public static Progress getProgress(Mode mode, long sourceId) {
        for (Progress p : progressRows) {
            if (p.getMode() == mode && p.getSourceId() == sourceId) {
                return p;
            }
        }
        return null;
    }

    /** כמו upsertProgress ב-DAO: יש שורה, מחליפים אותה. אין, מוסיפים. */
    public static void upsertProgress(Mode mode, long sourceId, long componentId) {
        Progress old = getProgress(mode, sourceId);
        if (old != null) {
            progressRows.set(progressRows.indexOf(old), new Progress(old.getId(), mode, sourceId, componentId));
        } else {
            progressRows.add(new Progress(nextId++, mode, sourceId, componentId));
        }
    }

    public static void deleteProgress(Mode mode, long sourceId) {
        Progress old = getProgress(mode, sourceId);
        if (old != null) {
            progressRows.remove(old);
        }
    }
}
