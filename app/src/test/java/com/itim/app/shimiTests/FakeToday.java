package com.itim.app.shimiTests;

import java.time.LocalDate;

/**
 * "היום" מזויף. באפליקציה כל תאריך מגיע ממקום אחד (TodayProvider, LOG-10).
 * כאן אפשר לקדם אותו ביד, כדי להראות כמה ימים בדקה.
 */
public final class FakeToday {

    // מתחיל ביום הראשון שיש בו הספקים במסד המזויף
    private static LocalDate today = LocalDate.of(2026, 11, 23);

    private FakeToday() {
    }

    public static LocalDate today() {
        return today;
    }

    /** LocalDate לא משתנה: plusDays מחזירה אובייקט חדש, ולכן מציבים אותו. */
    public static void nextDay() {
        today = today.plusDays(1);
    }
}
