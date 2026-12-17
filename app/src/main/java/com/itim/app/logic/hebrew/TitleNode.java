package com.itim.app.logic.hebrew;

import androidx.annotation.NonNull;

import org.jetbrains.annotations.NonNls;

import java.util.Objects;

public class TitleNode {

    private final long id;
    @NonNull
    private final String label;

    public TitleNode(long id, @NonNull String label) {
        this.id = id;
        this.label = label;
    }

    public long getId() {
        return id;
    }

    @NonNull
    public String getLabel() {
        return label;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        TitleNode titleNode = (TitleNode) o;
        return id == titleNode.id && Objects.equals(label, titleNode.label);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, label);
    }
}
