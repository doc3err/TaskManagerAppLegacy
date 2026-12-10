package com.example.taskmanagerapp;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CommentsAdapter extends RecyclerView.Adapter<CommentsAdapter.CommentViewHolder> {

    public static class CommentItem {
        public final Integer commentId;
        public final Integer userId;
        public final String authorName;
        public final String timeText;
        public final String messageText;
        public final String replyAuthor;
        public final String replyText;
        public final String attachmentName;
        public final boolean mine;
        public final int nestingLevel;

        public CommentItem(Integer commentId,
                           Integer userId,
                           String authorName,
                           String timeText,
                           String messageText,
                           String replyAuthor,
                           String replyText,
                           String attachmentName,
                           boolean mine,
                           int nestingLevel) {
            this.commentId = commentId;
            this.userId = userId;
            this.authorName = authorName;
            this.timeText = timeText;
            this.messageText = messageText;
            this.replyAuthor = replyAuthor;
            this.replyText = replyText;
            this.attachmentName = attachmentName;
            this.mine = mine;
            this.nestingLevel = nestingLevel;
        }
    }

    public interface Listener {
        void onReplyClick(CommentItem item);
        void onCommentLongClick(CommentItem item, View anchor);
    }

    private final List<CommentItem> items = new ArrayList<>();
    private final Listener listener;

    public CommentsAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<CommentItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_comment, parent, false);
        return new CommentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        CommentItem item = items.get(position);

        holder.tvAvatar.setText(buildInitials(item.authorName));
        holder.tvAuthor.setText(item.authorName);
        holder.tvTime.setText(item.timeText);
        holder.tvMessage.setText(item.messageText);

        if (item.mine) {
            holder.tvAvatar.setBackgroundColor(Color.parseColor("#DBEAFE"));
            if (holder.itemView instanceof MaterialCardView) {
                MaterialCardView card = (MaterialCardView) holder.itemView;
                card.setStrokeColor(Color.parseColor("#BFDBFE"));
                card.setCardBackgroundColor(Color.parseColor("#F8FBFF"));
            }
        } else {
            holder.tvAvatar.setBackgroundColor(Color.parseColor("#E5E7EB"));
            if (holder.itemView instanceof MaterialCardView) {
                MaterialCardView card = (MaterialCardView) holder.itemView;
                card.setStrokeColor(Color.parseColor("#E5E7EB"));
                card.setCardBackgroundColor(Color.WHITE);
            }
        }

        if (isEmpty(item.replyAuthor) || isEmpty(item.replyText)) {
            holder.layoutReplyContainer.setVisibility(View.GONE);
        } else {
            holder.layoutReplyContainer.setVisibility(View.VISIBLE);
            holder.tvReplyAuthor.setText(item.replyAuthor);
            holder.tvReplyText.setText(item.replyText);
        }

        if (isEmpty(item.attachmentName)) {
            holder.layoutAttachment.setVisibility(View.GONE);
        } else {
            holder.layoutAttachment.setVisibility(View.VISIBLE);
            holder.tvAttachmentName.setText(item.attachmentName);
        }

        ViewGroup.MarginLayoutParams params =
                (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();

        if (params != null) {
            params.setMarginStart(dp(holder.itemView, item.nestingLevel > 0 ? 24 : 0));
            holder.itemView.setLayoutParams(params);
        }

        holder.tvReplyAction.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReplyClick(item);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onCommentLongClick(item, holder.itemView);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String buildInitials(String name) {
        if (isEmpty(name)) {
            return "U";
        }

        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }

        String first = parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        String second = parts[1].substring(0, 1).toUpperCase(Locale.ROOT);
        return first + second;
    }

    private int dp(View view, int value) {
        float density = view.getResources().getDisplayMetrics().density;
        return (int) (value * density);
    }

    static class CommentViewHolder extends RecyclerView.ViewHolder {

        TextView tvAvatar;
        TextView tvAuthor;
        TextView tvTime;
        TextView tvReplyAction;
        TextView tvMessage;

        View layoutReplyContainer;
        TextView tvReplyAuthor;
        TextView tvReplyText;

        View layoutAttachment;
        TextView tvAttachmentName;

        CommentViewHolder(@NonNull View itemView) {
            super(itemView);

            tvAvatar = itemView.findViewById(R.id.tvCommentAvatar);
            tvAuthor = itemView.findViewById(R.id.tvCommentAuthor);
            tvTime = itemView.findViewById(R.id.tvCommentTime);
            tvReplyAction = itemView.findViewById(R.id.tvReplyAction);
            tvMessage = itemView.findViewById(R.id.tvCommentMessage);

            layoutReplyContainer = itemView.findViewById(R.id.layoutReplyContainer);
            tvReplyAuthor = itemView.findViewById(R.id.tvReplyAuthor);
            tvReplyText = itemView.findViewById(R.id.tvReplyText);

            layoutAttachment = itemView.findViewById(R.id.layoutAttachment);
            tvAttachmentName = itemView.findViewById(R.id.tvAttachmentName);
        }
    }
}