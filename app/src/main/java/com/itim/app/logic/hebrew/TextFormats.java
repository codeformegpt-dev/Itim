package com.itim.app.logic.hebrew;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

public final class TextFormats {

    private static final String DEFAULT_PATH_SEPARATOR = " › ";
    private static final String DEFAULT_TITLE_DIVIDER = " – ";

    @NonNull
    public static String formatPath(@NonNull List<String> labels) {
        StringBuilder path = new StringBuilder();
        boolean hasAppendedLabel = false;

        for (String label : labels) {
            if (label != null && !label.trim().isEmpty()) {
                if (hasAppendedLabel)
                    path.append(DEFAULT_PATH_SEPARATOR);
                path.append(label);
                hasAppendedLabel = true;
            }
        }
        return path.toString();
    }

    @NonNull
    private static List<String> toStringList (@NonNull List<TitleNode> chain) {
        List<String> stringList = new ArrayList<>(chain.size());
        for (TitleNode titlenode : chain)
            stringList.add(titlenode.getLabel());
        return stringList;
    }

    @NonNull
    public static String formatPortionTitle(List<TitleNode> startChain, @NonNull List<TitleNode> endChain) {
        List<String> aChain = toStringList(startChain);
        String A = formatPath(aChain);
        if (startChain.get(startChain.size() - 1).getId() == endChain.get(endChain.size() - 1).getId())
            return A;
        int common = 0;
        for (int i = 0; i < startChain.size() && i < endChain.size(); i++) {
            if (startChain.get(i).getId() != endChain.get(i).getId())
                break;
            common++;
        }
        String B = formatPath(toStringList(endChain.subList(common, endChain.size())));
        if (B.isEmpty()) return A;
        return A + DEFAULT_TITLE_DIVIDER + B;
    }

    public static List<String> resultPath(String sourceLabel, List<String> ancestorLabels, String ownLabel) {
        List<String> resultPath = new ArrayList<>();
        resultPath.add(sourceLabel);
        List<String> ancestorLabelsList = new ArrayList<>(); //חלופה שהוצעה הייתה להשתמש ברשימה אחת. להכניס אליה קודם את ה"אבות. ואז להכניס להתחלה את תווית המקור באמצעות List.addFirst. אבל נמנענו ממנה כיוון שהSDK המינימלי הוא 24. והמתודה המבוקשת דורשת מינימום של 35. בחרנו בSDK מינימלי נמוך כי קהל היעד של האפליקציה כולל הרבה אנשים עם טלפונים ישנים וישנים מאוד.
        for(String ancestorLabel : ancestorLabels)
            ancestorLabelsList.add(ancestorLabel);
        resultPath.addAll(ancestorLabelsList);
        resultPath.add(ownLabel);

        return List.copyOf(resultPath);


    }

    private TextFormats() {/*Utility class*/}

}
