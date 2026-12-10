package com.example.taskmanagerapp;

import java.util.List;

public class DrawerItem {

    public enum Type { PARENT, CHILD }

    public final Type type;
    public final int id;
    public final String title;
    public final int iconRes; // для PARENT, для CHILD можно 0
    public final List<DrawerItem> children; // только для PARENT
    public boolean expanded; // только для PARENT

    // Parent
    public DrawerItem(int id, String title, int iconRes, List<DrawerItem> children) {
        this.type = Type.PARENT;
        this.id = id;
        this.title = title;
        this.iconRes = iconRes;
        this.children = children;
        this.expanded = false;
    }

    // Child
    public DrawerItem(int id, String title) {
        this.type = Type.CHILD;
        this.id = id;
        this.title = title;
        this.iconRes = 0;
        this.children = null;
        this.expanded = false;
    }
}
