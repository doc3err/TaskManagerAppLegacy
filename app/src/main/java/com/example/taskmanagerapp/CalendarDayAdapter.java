package com.example.taskmanagerapp;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayViewHolder> {

    public interface OnDayClickListener {
        void onDayClick(DayItem day);
    }

    public static class DayItem {
        public final LocalDate date;
        public final boolean inCurrentMonth;
        public final boolean isSelected;
        public final boolean isToday;
        public final boolean hasTask;
        public final boolean isRangeStart;
        public final boolean isRangeMiddle;
        public final boolean isRangeEnd;

        public DayItem(LocalDate date,
                       boolean inCurrentMonth,
                       boolean isSelected,
                       boolean isToday,
                       boolean hasTask,
                       boolean isRangeStart,
                       boolean isRangeMiddle,
                       boolean isRangeEnd) {
            this.date = date;
            this.inCurrentMonth = inCurrentMonth;
            this.isSelected = isSelected;
            this.isToday = isToday;
            this.hasTask = hasTask;
            this.isRangeStart = isRangeStart;
            this.isRangeMiddle = isRangeMiddle;
            this.isRangeEnd = isRangeEnd;
        }
    }

    private final List<DayItem> items = new ArrayList<>();
    private final OnDayClickListener listener;

    public CalendarDayAdapter(OnDayClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<DayItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        DayItem item = items.get(position);

        holder.tvDay.setText(String.valueOf(item.date.getDayOfMonth()));

        holder.tvDay.setAlpha(item.inCurrentMonth ? 1f : 0.35f);
        holder.dot.setVisibility(item.hasTask ? View.VISIBLE : View.INVISIBLE);

        bindRangeBackground(holder.rangeBar, item);
        bindDayCircle(holder.tvDay, item);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDayClick(item);
            }
        });
    }

    private void bindRangeBackground(View rangeBar, DayItem item) {
        if (!(item.isRangeStart || item.isRangeMiddle || item.isRangeEnd)) {
            rangeBar.setVisibility(View.INVISIBLE);
            return;
        }

        rangeBar.setVisibility(View.VISIBLE);

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.parseColor("#DBEAFE"));

        float radius = 999f;

        if (item.isRangeStart && item.isRangeEnd) {
            drawable.setCornerRadii(new float[]{radius, radius, radius, radius, radius, radius, radius, radius});
        } else if (item.isRangeStart) {
            drawable.setCornerRadii(new float[]{radius, radius, 0, 0, 0, 0, radius, radius});
        } else if (item.isRangeEnd) {
            drawable.setCornerRadii(new float[]{0, 0, radius, radius, radius, radius, 0, 0});
        } else {
            drawable.setCornerRadius(0f);
        }

        rangeBar.setBackground(drawable);
    }

    private void bindDayCircle(TextView tvDay, DayItem item) {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);

        if (item.isSelected) {
            circle.setColor(Color.parseColor("#1D4ED8"));
            tvDay.setTextColor(Color.WHITE);
            tvDay.setBackground(circle);
            return;
        }

        if (item.isToday) {
            circle.setColor(Color.WHITE);
            circle.setStroke(2, Color.parseColor("#1D4ED8"));
            tvDay.setTextColor(Color.parseColor("#1D4ED8"));
            tvDay.setBackground(circle);
            return;
        }

        tvDay.setBackground(null);
        tvDay.setTextColor(item.inCurrentMonth
                ? Color.parseColor("#111827")
                : Color.parseColor("#9CA3AF"));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        FrameLayout rangeBar;
        TextView tvDay;
        View dot;

        public DayViewHolder(@NonNull View itemView) {
            super(itemView);
            rangeBar = itemView.findViewById(R.id.rangeBar);
            tvDay = itemView.findViewById(R.id.tvDay);
            dot = itemView.findViewById(R.id.dot);
        }
    }
}