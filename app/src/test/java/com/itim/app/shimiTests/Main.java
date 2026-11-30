package com.itim.app.shimiTests;

import com.itim.app.model.content.Component;
import com.itim.app.model.content.DefaultSourceSchedule;
import com.itim.app.model.content.SchedulePortion;
import com.itim.app.model.content.Source;
import com.itim.app.model.content.SourceLevel;
import com.itim.app.model.content.SourceSchedule;
import com.itim.app.model.state.Mode;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/**
 * תפריט בטרמינל שמדמה את הזרימה של האפליקציה:
 * בחירת מסלול (יומי או חופשי), בחירת מקור, והצגת המקור.
 * הנתונים מגיעים מ-FakeContentDb.
 */
public class Main {

    // Scanner אחד לכל התוכנית: קורא שורות מהמקלדת.
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("ברוך הבא לעתים (גרסת טרמינל) 📖");

        while (true) {
            Mode mode = chooseMode();
            if (mode == null) {
                System.out.println("להתראות!");
                return;
            }

            Source source = chooseSource();
            if (source == null) {
                continue; // חזרה לבחירת מסלול
            }

            if (mode == Mode.DAILY) {
                showDaily(source);
            } else {
                showPersonal(source);
            }

            System.out.println();
            System.out.println("(Enter לחזרה לתפריט)");
            scanner.nextLine();
        }
    }

    // ================= שלב 1: מסלול =================

    /** מחזיר את המסלול שנבחר, או null ליציאה. */
    private static Mode chooseMode() {
        title("בחר מסלול");
        System.out.println("1. יומי");
        System.out.println("2. חופשי");
        System.out.println("0. יציאה");

        int choice = readNumber(0, 2);
        if (choice == 1) {
            return Mode.DAILY;
        }
        if (choice == 2) {
            return Mode.PERSONAL;
        }
        return null;
    }

    // ================= שלב 2: מקור =================

    /** מחזיר את המקור שנבחר, או null לחזרה. */
    private static Source chooseSource() {
        title("בחר מקור");
        List<Source> sources = FakeContentDb.getSources();
        for (int i = 0; i < sources.size(); i++) {
            System.out.println((i + 1) + ". " + sources.get(i).getLabel());
        }
        System.out.println("0. חזרה");

        int choice = readNumber(0, sources.size());
        if (choice == 0) {
            return null;
        }
        return sources.get(choice - 1); // ברשימה סופרים מ-0, בתפריט מ-1
    }

    // ================= שלב 3א: מסלול יומי =================

    /** מציג את ההספק של ברירת המחדל של המקור, בתאריך שהמשתמש בוחר. */
    private static void showDaily(Source source) {
        SourceSchedule schedule = findDefaultSchedule(source.getId());
        if (schedule == null) {
            System.out.println("למקור הזה אין לוח הספקים.");
            return;
        }

        LocalDate date = readDate();
        SchedulePortion portion = findPortion(schedule.getId(), date);

        title(source.getLabel() + " | " + schedule.getTitle() + " | " + date);
        if (portion == null) {
            System.out.println("אין הספק בתאריך הזה.");
            System.out.println("במסד המזויף יש הספקים רק מ-2026-11-23 עד 2026-11-27.");
            return;
        }

        if (portion.getTitle() != null) {
            System.out.println("ההספק: " + portion.getTitle());
        }

        Component start = findComponent(portion.getStartComponentId());
        Component end = findComponent(portion.getEndComponentId());
        if (start == null || end == null) {
            System.out.println("ההספק מצביע על רכיב שלא קיים במסד.");
            return;
        }
        printRange(source.getId(), start.getOrderIndex(), end.getOrderIndex());
    }

    // ================= שלב 3ב: מסלול חופשי =================

    /** מציג את כל המקור מההתחלה. */
    private static void showPersonal(Source source) {
        title(source.getLabel() + " | לימוד חופשי");
        printRange(source.getId(), Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    // ================= הצגת טקסט =================

    /**
     * מדפיס את העלים של המקור שה-orderIndex שלהם בין from ל-to (כולל),
     * ולפני כל עלה את הכותרות של האבות שלו שעוד לא הודפסו.
     */
    private static void printRange(long sourceId, int fromOrderIndex, int toOrderIndex) {
        Set<Long> printedHeaders = new HashSet<>();

        for (Component c : FakeContentDb.getComponents()) {
            boolean inRange = c.getSourceId() == sourceId
                    && c.getText() != null
                    && c.getOrderIndex() >= fromOrderIndex
                    && c.getOrderIndex() <= toOrderIndex;
            if (!inRange) {
                continue;
            }

            // הכותרות: מהאב העליון ועד האב הישיר
            List<Component> ancestors = ancestorsOf(c);
            for (int depth = 1; depth <= ancestors.size(); depth++) {
                Component header = ancestors.get(depth - 1);
                if (printedHeaders.add(header.getId())) { // add מחזיר true רק בפעם הראשונה
                    System.out.println();
                    System.out.println(indent(depth) + "■ " + header.getLabel());
                }
            }

            int leafDepth = ancestors.size() + 1;
            String label = c.getLabel().isEmpty()
                    ? levelName(sourceId, leafDepth)
                    : c.getLabel();
            System.out.println(indent(leafDepth) + label + ": " + c.getText());
        }
    }

    /** האבות של רכיב, מהעליון ביותר עד הישיר. */
    private static List<Component> ancestorsOf(Component c) {
        List<Component> result = new ArrayList<>();
        Long parentId = c.getParentId();
        while (parentId != null) {
            Component parent = findComponent(parentId);
            if (parent == null) {
                break;
            }
            result.add(0, parent); // הוספה בהתחלה, כדי שהעליון יהיה ראשון
            parentId = parent.getParentId();
        }
        return result;
    }

    // ================= "שאילתות" על המסד המזויף =================

    private static SourceSchedule findDefaultSchedule(long sourceId) {
        for (DefaultSourceSchedule d : FakeContentDb.getDefaultSourceSchedules()) {
            if (d.getSourceId() == sourceId) {
                for (SourceSchedule s : FakeContentDb.getSourceSchedules()) {
                    if (s.getId() == d.getSourceScheduleId()) {
                        return s;
                    }
                }
            }
        }
        return null;
    }

    private static SchedulePortion findPortion(long scheduleId, LocalDate date) {
        for (SchedulePortion p : FakeContentDb.getSchedulePortions()) {
            if (p.getScheduleId() == scheduleId && p.getDate().equals(date)) {
                return p;
            }
        }
        return null;
    }

    private static Component findComponent(long id) {
        for (Component c : FakeContentDb.getComponents()) {
            if (c.getId() == id) {
                return c;
            }
        }
        return null;
    }

    private static String levelName(long sourceId, int depth) {
        for (SourceLevel l : FakeContentDb.getSourceLevels()) {
            if (l.getSourceId() == sourceId && l.getDepth() == depth) {
                return l.getName();
            }
        }
        return "";
    }

    // ================= קלט מהמשתמש =================

    /** קורא מספר בין min ל-max, ושואל שוב עד שמקבל מספר תקין. */
    private static int readNumber(int min, int max) {
        while (true) {
            System.out.print("> ");
            String line = scanner.nextLine().trim();
            try {
                int n = Integer.parseInt(line);
                if (n >= min && n <= max) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // לא מספר: נופלים להודעה למטה
            }
            System.out.println("הקלד מספר בין " + min + " ל-" + max);
        }
    }

    /** Enter = היום. אחרת תאריך בפורמט yyyy-mm-dd. */
    private static LocalDate readDate() {
        while (true) {
            System.out.println("תאריך (Enter = היום, או למשל 2026-11-23):");
            System.out.print("> ");
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(line);
            } catch (DateTimeParseException e) {
                System.out.println("תאריך לא תקין.");
            }
        }
    }

    // ================= עזרי הדפסה =================

    private static String indent(int depth) {
        return "  ".repeat(depth - 1);
    }

    private static void title(String text) {
        System.out.println();
        System.out.println("===== " + text + " =====");
    }
}
