package com.itim.app.shimiTests;

import com.itim.app.model.content.Component;
import com.itim.app.model.content.SchedulePortion;
import com.itim.app.model.content.Source;
import com.itim.app.model.content.SourceSchedule;
import com.itim.app.model.state.DailyStatus;
import com.itim.app.model.state.Mode;
import com.itim.app.model.state.Progress;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/**
 * המסכים, בטרמינל. כאן רק הדפסה וקלט.
 * הלוגיקה: DailyProcess (התהליך המרכזי) ו-PersonalProcess (התהליך המשני).
 * הנתונים: FakeContentDb (תוכן, לקריאה בלבד) ו-FakePersonalDb (המצב של הלומד).
 */
public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int PAGE_SIZE = 2; // כמה עלים מוצגים בכל פעם

    public static void main(String[] args) {
        System.out.println("ברוך הבא לעתים (גרסת טרמינל) 📖");

        while (true) {
            Mode mode = chooseMode();
            if (mode == null) {
                System.out.println("להתראות!");
                return;
            }
            if (mode == Mode.DAILY) {
                dailyMenu();
            } else {
                Source source = chooseSource();
                if (source != null) {
                    personalReader(source);
                }
            }
        }
    }

    // ================= מסך 1: בחירת מסלול =================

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

    // ================= התהליך המרכזי: המסלול היומי =================

    /** רשימת המקורות עם המצב של כל אחד היום (SCR-02). */
    private static void dailyMenu() {
        while (true) {
            title("יומי · היום: " + FakeToday.today().format(DATE));
            List<Source> sources = FakeContentDb.getSources();
            for (int i = 0; i < sources.size(); i++) {
                Source s = sources.get(i);
                DailyStatus status = DailyProcess.computeStatus(s);
                System.out.println((i + 1) + ". " + s.getLabel() + "   " + statusText(status)
                        + "   (" + scheduleTitle(s.getId()) + ")");
            }
            System.out.println("9. עבור ליום הבא ⏭");
            System.out.println("0. חזרה");

            int choice = readNumber(0, 9);
            if (choice == 0) {
                return;
            }
            if (choice == 9) {
                FakeToday.nextDay();
            } else if (choice <= sources.size()) {
                dailyReader(sources.get(choice - 1));
            } else {
                System.out.println("אין מקור במספר הזה.");
            }
        }
    }

    /** מסך הלימוד היומי (SCR-04): ההספק של "התאריך שלי", עמוד אחרי עמוד. */
    private static void dailyReader(Source source) {
        long sourceId = source.getId();
        LocalDate effective = DailyProcess.getEffectiveDate(sourceId);
        SchedulePortion portion = DailyProcess.getPortion(sourceId, effective);

        title(source.getLabel() + " | " + scheduleTitle(sourceId) + " | " + effective.format(DATE));
        if (portion == null) {
            System.out.println("אין הספק בתאריך הזה.");
            pause();
            return;
        }
        if (portion.getTitle() != null) {
            System.out.println("ההספק: " + portion.getTitle());
        }

        Component start = ContentQueries.getComponent(portion.getStartComponentId());
        Component end = ContentQueries.getComponent(portion.getEndComponentId());
        List<Component> leaves = ContentQueries.getLeaves(sourceId, start.getOrderIndex(), end.getOrderIndex());

        // מאיפה מתחילים: מהמקום השמור, אם הוא בתוך ההספק (BR-14). אחרת מההתחלה.
        int index = 0;
        Progress saved = FakePersonalDb.getProgress(Mode.DAILY, sourceId);
        if (saved != null) {
            for (int i = 0; i < leaves.size(); i++) {
                if (leaves.get(i).getId() == saved.getComponentId()) {
                    index = i;
                    System.out.println("(ממשיכים מאיפה שעצרת)");
                }
            }
        }

        Set<Long> printedHeaders = new HashSet<>();
        while (true) {
            int pageEnd = Math.min(index + PAGE_SIZE, leaves.size());
            printLeaves(sourceId, leaves.subList(index, pageEnd), printedHeaders);

            System.out.println();
            if (pageEnd == leaves.size()) {
                System.out.println("— סוף ההספק —");
                System.out.println("1. סיימתי ✓");
                System.out.println("0. חזרה");
                if (readNumber(0, 1) == 1) {
                    DailyProcess.markCompleted(sourceId);
                    System.out.println("כל הכבוד! ההספק של " + effective.format(DATE) + " הושלם 🎉");
                    pause();
                }
                return;
            }

            System.out.println("1. המשך");
            System.out.println("2. עצור כאן (שמור מקום)");
            System.out.println("0. חזרה");
            int choice = readNumber(0, 2);
            if (choice == 1) {
                index = pageEnd;
            } else {
                if (choice == 2) {
                    DailyProcess.savePosition(sourceId, leaves.get(index).getId());
                    System.out.println("המקום נשמר.");
                }
                return;
            }
        }
    }

    // ================= התהליך המשני: לימוד חופשי =================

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
        return sources.get(choice - 1);
    }

    /** מסך הלימוד החופשי: ממשיכים מהמקום השמור, עמוד אחרי עמוד. */
    private static void personalReader(Source source) {
        long sourceId = source.getId();
        title(source.getLabel() + " | לימוד חופשי");
        System.out.println(PersonalProcess.hasSavedPosition(sourceId)
                ? "ממשיכים מאיפה שעצרת 📌"
                : "מתחילים מההתחלה");

        Component current = PersonalProcess.getStartLeaf(sourceId);
        if (current == null) {
            System.out.println("אין טקסט במקור הזה.");
            pause();
            return;
        }

        Set<Long> printedHeaders = new HashSet<>();
        while (true) {
            List<Component> page = PersonalProcess.getPage(sourceId, current, PAGE_SIZE);
            printLeaves(sourceId, page, printedHeaders);
            Component next = PersonalProcess.getNextLeaf(sourceId, page);

            System.out.println();
            if (next != null) {
                System.out.println("1. הבא");
            } else {
                System.out.println("— סוף המקור —");
            }
            System.out.println("2. שמור מקום ויציאה");
            System.out.println("3. התחל מחדש");
            System.out.println("0. יציאה בלי לשמור");

            int choice = readNumber(0, 3);
            if (choice == 1 && next != null) {
                current = next;
            } else if (choice == 2) {
                PersonalProcess.savePosition(sourceId, current.getId());
                System.out.println("המקום נשמר. בפעם הבאה נמשיך מכאן.");
                pause();
                return;
            } else if (choice == 3) {
                PersonalProcess.restart(sourceId);
                current = PersonalProcess.getStartLeaf(sourceId);
                printedHeaders.clear();
                System.out.println("מתחילים מחדש.");
            } else if (choice == 0) {
                return;
            }
        }
    }

    // ================= הדפסה =================

    /** מדפיס עלים, ולפני כל עלה את הכותרות של האבות שלו שעוד לא הודפסו. */
    private static void printLeaves(long sourceId, List<Component> leaves, Set<Long> printedHeaders) {
        for (Component c : leaves) {
            List<Component> ancestors = ContentQueries.ancestorsOf(c);
            for (int depth = 1; depth <= ancestors.size(); depth++) {
                Component header = ancestors.get(depth - 1);
                if (printedHeaders.add(header.getId())) { // add מחזיר true רק בפעם הראשונה
                    System.out.println(indent(depth) + "■ " + header.getLabel());
                }
            }
            int leafDepth = ancestors.size() + 1;
            String label = c.getLabel().isEmpty() ? ContentQueries.levelName(sourceId, leafDepth) : c.getLabel();
            System.out.println(indent(leafDepth) + label + ": " + c.getText());
        }
    }

    private static String statusText(DailyStatus status) {
        switch (status.getState()) {
            case COMPLETED:
                return "✓ סיימת";
            case IN_PROGRESS:
                return "◐ באמצע";
            case NOT_STARTED:
                return "○ לא התחלת";
            default:
                return "— אין הספק";
        }
    }

    private static String scheduleTitle(long sourceId) {
        Long scheduleId = DailyProcess.getScheduleId(sourceId);
        SourceSchedule schedule = (scheduleId == null) ? null : ContentQueries.getSchedule(scheduleId);
        return (schedule == null) ? "בלי לוח" : schedule.getTitle();
    }

    // ================= קלט =================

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

    private static void pause() {
        System.out.println("(Enter להמשך)");
        scanner.nextLine();
    }

    private static String indent(int depth) {
        return "  ".repeat(depth - 1);
    }

    private static void title(String text) {
        System.out.println();
        System.out.println("===== " + text + " =====");
    }
}
