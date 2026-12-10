package com.example.taskmanagerapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class DrawerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface Listener {
        void onParentClick(DrawerItem parent, int adapterPosition);
        void onChildClick(DrawerItem child);
    }

    private static final int VT_PARENT = 1;
    private static final int VT_CHILD = 2;

    private final Listener listener;
    private final List<DrawerItem> rootParents;
    private final List<DrawerItem> visibleItems = new ArrayList<>();

    private int selectedId = -1;

    public DrawerAdapter(@NonNull List<DrawerItem> rootParents, @NonNull Listener listener) {
        this.rootParents = rootParents;
        this.listener = listener;
        rebuildVisible();
    }

    public void setSelectedId(int id) {
        int old = selectedId;
        selectedId = id;
        // перерисуем всё — у нас список маленький, это ок и просто
        notifyDataSetChanged();
    }

    public void rebuildVisible() {
        visibleItems.clear();
        for (DrawerItem p : rootParents) {
            visibleItems.add(p);
            if (p.expanded && p.children != null) {
                visibleItems.addAll(p.children);
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return visibleItems.get(position).type == DrawerItem.Type.PARENT ? VT_PARENT : VT_CHILD;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == VT_PARENT) {
            View v = inf.inflate(R.layout.item_drawer_parent, parent, false);
            return new ParentVH(v);
        } else {
            View v = inf.inflate(R.layout.item_drawer_child, parent, false);
            return new ChildVH(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        DrawerItem item = visibleItems.get(position);
        holder.itemView.setActivated(item.id == selectedId);

        if (holder instanceof ParentVH) {
            ParentVH vh = (ParentVH) holder;
            vh.title.setText(item.title);
            vh.icon.setImageResource(item.iconRes);

            boolean hasChildren = item.children != null && !item.children.isEmpty();
            vh.chevron.setVisibility(hasChildren ? View.VISIBLE : View.INVISIBLE);

            if (hasChildren) {
                // Плавный поворот стрелки
                float targetRotation = item.expanded ? 90f : 0f;
                vh.chevron.animate().rotation(targetRotation).setDuration(160).start();
            } else {
                vh.chevron.setRotation(0f);
            }

            vh.itemView.setOnClickListener(v ->
                    listener.onParentClick(item, holder.getAdapterPosition()));

        } else if (holder instanceof ChildVH) {
            ChildVH vh = (ChildVH) holder;
            vh.title.setText(item.title);

            vh.itemView.setOnClickListener(v ->
                    listener.onChildClick(item));
        }
    }

    @Override
    public int getItemCount() {
        return visibleItems.size();
    }

    public void toggleParentExpand(@NonNull DrawerItem parent) {
        if (parent.children == null || parent.children.isEmpty()) return;

        int parentIndex = visibleItems.indexOf(parent);
        if (parentIndex < 0) return;

        if (parent.expanded) {
            int removeCount = parent.children.size();
            parent.expanded = false;

            for (int i = 0; i < removeCount; i++) {
                visibleItems.remove(parentIndex + 1);
            }
            notifyItemChanged(parentIndex);
            notifyItemRangeRemoved(parentIndex + 1, removeCount);
        } else {
            parent.expanded = true;
            visibleItems.addAll(parentIndex + 1, parent.children);
            notifyItemChanged(parentIndex);
            notifyItemRangeInserted(parentIndex + 1, parent.children.size());
        }
    }

    static class ParentVH extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView title;
        TextView chevron;

        ParentVH(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.icon);
            title = itemView.findViewById(R.id.title);
            chevron = itemView.findViewById(R.id.chevron);
        }
    }

    static class ChildVH extends RecyclerView.ViewHolder {
        TextView title;

        ChildVH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.title);
        }
    }
}
