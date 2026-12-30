package com.example.playinkodi.history;

import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.playinkodi.R;

import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ItemViewHolder> {

    private final List<HistoryItem> itemList;
    private final OnItemActionListener actionListener;

    public interface OnItemActionListener {
        void onDelete(int position);
        void onClick(int position);
    }

    public HistoryAdapter(List<HistoryItem> itemList, OnItemActionListener listener) {
        this.itemList = itemList;
        this.actionListener = listener;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.history_list, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        HistoryItem item = itemList.get(position);
        holder.title.setText(TextUtils.isEmpty(item.getTitle()) ? item.getUrl() : item.getTitle());
        holder.url.setText(item.getUrl());
        holder.date.setText(DateUtils.formatDateTime(
            holder.itemView.getContext(),
            item.getVisitedAt(),
            DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_ABBREV_ALL
        ));

        // Positions shift after a delete, so read the current one on click
        holder.deleteIcon.setOnClickListener(v -> {
            int current = holder.getAdapterPosition();
            if (current != RecyclerView.NO_POSITION) {
                actionListener.onDelete(current);
            }
        });
        holder.itemView.setOnClickListener(v -> {
            int current = holder.getAdapterPosition();
            if (current != RecyclerView.NO_POSITION) {
                actionListener.onClick(current);
            }
        });
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView url;
        final TextView date;
        final View deleteIcon;

        ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.history_title);
            url = itemView.findViewById(R.id.history_url);
            date = itemView.findViewById(R.id.history_date);
            deleteIcon = itemView.findViewById(R.id.history_delete);
        }
    }
}
