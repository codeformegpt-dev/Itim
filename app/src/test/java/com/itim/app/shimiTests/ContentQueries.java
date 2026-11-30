package com.itim.app.shimiTests;

import com.itim.app.model.content.Component;
import com.itim.app.model.content.DefaultSourceSchedule;
import com.itim.app.model.content.SchedulePortion;
import com.itim.app.model.content.SourceLevel;
import com.itim.app.model.content.SourceSchedule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * "שאילתות" על המסד המזויף. כל מתודה כאן מחליפה מתודה של DAO
 * (ComponentDao, ScheduleDao): לולאה על רשימה במקום SQL.
 * כשאין תוצאה: null, כמו ב-DAO.
 */
public final class ContentQueries {

    private ContentQueries() {
    }

    public static Component getComponent(long id) {
        for (Component c : FakeContentDb.getComponents()) {
            if (c.getId() == id) {
                return c;
            }
        }
        return null;
    }

    /** העלה הראשון של המקור שה-orderIndex שלו לפחות from (כמו getFirstLeafFrom). */
    public static Component getFirstLeafFrom(long sourceId, int fromOrderIndex) {
        for (Component c : FakeContentDb.getComponents()) {
            if (c.getSourceId() == sourceId && c.getText() != null && c.getOrderIndex() >= fromOrderIndex) {
                return c;
            }
        }
        return null;
    }

    /** העלים של המקור בטווח, לפי הסדר. הרשימה ממוינת לפי orderIndex, ולכן גם התוצאה. */
    public static List<Component> getLeaves(long sourceId, int fromOrderIndex, int toOrderIndex) {
        List<Component> result = new ArrayList<>();
        for (Component c : FakeContentDb.getComponents()) {
            if (c.getSourceId() == sourceId && c.getText() != null
                    && c.getOrderIndex() >= fromOrderIndex && c.getOrderIndex() <= toOrderIndex) {
                result.add(c);
            }
        }
        return result;
    }

    /** האבות של רכיב, מהעליון ביותר עד הישיר. */
    public static List<Component> ancestorsOf(Component c) {
        List<Component> result = new ArrayList<>();
        Long parentId = c.getParentId();
        while (parentId != null) {
            Component parent = getComponent(parentId);
            if (parent == null) {
                break;
            }
            result.add(0, parent); // הוספה בהתחלה, כדי שהעליון יהיה ראשון
            parentId = parent.getParentId();
        }
        return result;
    }

    public static Long getDefaultScheduleId(long sourceId) {
        for (DefaultSourceSchedule d : FakeContentDb.getDefaultSourceSchedules()) {
            if (d.getSourceId() == sourceId) {
                return d.getSourceScheduleId();
            }
        }
        return null;
    }

    public static SourceSchedule getSchedule(long scheduleId) {
        for (SourceSchedule s : FakeContentDb.getSourceSchedules()) {
            if (s.getId() == scheduleId) {
                return s;
            }
        }
        return null;
    }

    /** ההספק של לוח בתאריך, או null. */
    public static SchedulePortion getPortion(long scheduleId, LocalDate date) {
        for (SchedulePortion p : FakeContentDb.getSchedulePortions()) {
            if (p.getScheduleId() == scheduleId && p.getDate().equals(date)) {
                return p;
            }
        }
        return null;
    }

    public static String levelName(long sourceId, int depth) {
        for (SourceLevel l : FakeContentDb.getSourceLevels()) {
            if (l.getSourceId() == sourceId && l.getDepth() == depth) {
                return l.getName();
            }
        }
        return "";
    }
}
