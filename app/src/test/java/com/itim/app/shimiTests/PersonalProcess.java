package com.itim.app.shimiTests;

import com.itim.app.model.content.Component;
import com.itim.app.model.state.Mode;
import com.itim.app.model.state.Progress;

import java.util.ArrayList;
import java.util.List;

/**
 * התהליך המשני: לימוד חופשי, "ממשיכים מאיפה שעצרתי".
 * גרסה פשוטה של ReadingRepository מהאפיון (סעיף 5.5): openPersonal, savePosition, restartPersonal.
 */
public final class PersonalProcess {

    private PersonalProcess() {
    }

    /** יש מקום שמור למקור? */
    public static boolean hasSavedPosition(long sourceId) {
        return FakePersonalDb.getProgress(Mode.PERSONAL, sourceId) != null;
    }

    /**
     * העלה שממנו מתחילים (openPersonal): המקום השמור, ואם אין (או שהוא לא תקין, BR-13)
     * העלה הראשון של המקור. null = למקור אין עלים.
     */
    public static Component getStartLeaf(long sourceId) {
        Progress progress = FakePersonalDb.getProgress(Mode.PERSONAL, sourceId);
        if (progress != null) {
            Component saved = ContentQueries.getComponent(progress.getComponentId());
            if (saved != null && saved.getSourceId() == sourceId && saved.getText() != null) {
                return saved;
            }
            FakePersonalDb.deleteProgress(Mode.PERSONAL, sourceId); // מקום שמור לא תקין: מוחקים
        }
        return ContentQueries.getFirstLeafFrom(sourceId, 1);
    }

    /** "עמוד": עד size עלים, החל מהעלה from. */
    public static List<Component> getPage(long sourceId, Component from, int size) {
        List<Component> page = new ArrayList<>();
        Component c = from;
        while (c != null && page.size() < size) {
            page.add(c);
            c = ContentQueries.getFirstLeafFrom(sourceId, c.getOrderIndex() + 1);
        }
        return page;
    }

    /** העלה שאחרי העמוד, או null בסוף המקור. */
    public static Component getNextLeaf(long sourceId, List<Component> page) {
        Component last = page.get(page.size() - 1);
        return ContentQueries.getFirstLeafFrom(sourceId, last.getOrderIndex() + 1);
    }

    /** שמירת מקום (savePosition, DA-06). */
    public static void savePosition(long sourceId, long leafId) {
        FakePersonalDb.upsertProgress(Mode.PERSONAL, sourceId, leafId);
    }

    /** התחלה מחדש (restartPersonal, BR-45): מוחקים את המקום השמור. */
    public static void restart(long sourceId) {
        FakePersonalDb.deleteProgress(Mode.PERSONAL, sourceId);
    }
}
