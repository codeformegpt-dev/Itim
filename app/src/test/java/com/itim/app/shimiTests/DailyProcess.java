package com.itim.app.shimiTests;

import com.itim.app.model.content.Component;
import com.itim.app.model.content.SchedulePortion;
import com.itim.app.model.content.Source;
import com.itim.app.model.state.DailySchedule;
import com.itim.app.model.state.DailyStatus;
import com.itim.app.model.state.FixedPace;
import com.itim.app.model.state.Mode;
import com.itim.app.model.state.Progress;

import java.time.LocalDate;

/**
 * התהליך המרכזי: המסלול היומי, "מה לומדים היום".
 * גרסה פשוטה של logic.daily מהאפיון (סעיף 5.4), סינכרונית ובלי ListenableFuture.
 * כאן רק לוגיקה: חישובים וכתיבה למסד האישי. ההדפסה והקלט ב-Main.
 */
public final class DailyProcess {

    private DailyProcess() {
    }

    /** "התאריך שלי" = היום + offsetDays של השורה (0 כשאין שורה). BR-15. */
    public static LocalDate getEffectiveDate(long sourceId) {
        DailySchedule row = FakePersonalDb.getDailySchedule(sourceId);
        int offsetDays = (row == null) ? 0 : row.getOffsetDays();
        return FakeToday.today().plusDays(offsetDays);
    }

    /**
     * הקצב: איזה לוח הלומד לומד.
     * יש שורה עם FixedPace: הלוח שהלומד בחר. אחרת: ברירת המחדל של המקור.
     * null: למקור אין לוח בכלל. (בגרסה המלאה: PaceResolver.resolve)
     */
    public static Long getScheduleId(long sourceId) {
        DailySchedule row = FakePersonalDb.getDailySchedule(sourceId);
        if (row != null) {
            FixedPace pace = FakePersonalDb.getFixedPace(row.getId());
            if (pace != null) {
                return pace.getSourceScheduleId();
            }
        }
        return ContentQueries.getDefaultScheduleId(sourceId);
    }

    /** ההספק של המקור בתאריך, לפי הקצב. null = אין הספק. (בגרסה המלאה: PortionLookup.getPortion) */
    public static SchedulePortion getPortion(long sourceId, LocalDate date) {
        Long scheduleId = getScheduleId(sourceId);
        if (scheduleId == null) {
            return null;
        }
        return ContentQueries.getPortion(scheduleId, date);
    }

    /**
     * המצב של המקור ב"תאריך שלי", לרשימת המקורות (DA-52, BR-21):
     * אין הספק / סיימת / באמצע / לא התחלת.
     */
    public static DailyStatus computeStatus(Source source) {
        long sourceId = source.getId();
        LocalDate effective = getEffectiveDate(sourceId);
        SchedulePortion portion = getPortion(sourceId, effective);

        // 1. אין הספק בתאריך הזה
        if (portion == null) {
            return new DailyStatus(sourceId, source.getLabel(), null, DailyStatus.DailyState.NO_PORTION);
        }

        // 2. סיים את התאריך הזה
        DailySchedule row = FakePersonalDb.getDailySchedule(sourceId);
        if (row != null && effective.equals(row.getLastCompletedDate())) {
            return new DailyStatus(sourceId, source.getLabel(), portion.getTitle(), DailyStatus.DailyState.COMPLETED);
        }

        // 3. יש מקום שמור בתוך ההספק (BR-14)
        Progress progress = FakePersonalDb.getProgress(Mode.DAILY, sourceId);
        if (progress != null) {
            Component saved = ContentQueries.getComponent(progress.getComponentId());
            Component start = ContentQueries.getComponent(portion.getStartComponentId());
            Component end = ContentQueries.getComponent(portion.getEndComponentId());
            if (saved != null && start != null && end != null
                    && saved.getOrderIndex() >= start.getOrderIndex()
                    && saved.getOrderIndex() <= end.getOrderIndex()) {
                return new DailyStatus(sourceId, source.getLabel(), portion.getTitle(), DailyStatus.DailyState.IN_PROGRESS);
            }
        }

        // 4. אחרת
        return new DailyStatus(sourceId, source.getLabel(), portion.getTitle(), DailyStatus.DailyState.NOT_STARTED);
    }

    /**
     * "סיימתי" (DA-11, BR-18): שומר את "התאריך שלי" כתאריך האחרון שהושלם.
     * אין שורה: יוצרים שורה עם הקצב של ברירת המחדל.
     * יש שורה: מעדכנים רק כשהתאריך מאוחר מהשמור.
     */
    public static void markCompleted(long sourceId) {
        LocalDate effective = getEffectiveDate(sourceId);
        DailySchedule row = FakePersonalDb.getDailySchedule(sourceId);

        if (row == null) {
            Long defaultScheduleId = ContentQueries.getDefaultScheduleId(sourceId);
            if (defaultScheduleId == null) {
                throw new IllegalStateException("No DailySchedule row and no default schedule for sourceId " + sourceId);
            }
            long newId = FakePersonalDb.insertDailySchedule(sourceId, 0, effective);
            FakePersonalDb.insertFixedPace(newId, defaultScheduleId);
            return;
        }

        LocalDate last = row.getLastCompletedDate();
        if (last == null || effective.isAfter(last)) {
            FakePersonalDb.replaceDailySchedule(
                    new DailySchedule(row.getId(), sourceId, row.getOffsetDays(), effective));
        }
    }

    /** שמירת מקום במסלול היומי, כשהלומד עוצר באמצע (DA-06). */
    public static void savePosition(long sourceId, long leafId) {
        FakePersonalDb.upsertProgress(Mode.DAILY, sourceId, leafId);
    }
}
