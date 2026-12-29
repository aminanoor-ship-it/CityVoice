package com.cityvoice.app.adapters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cityvoice.app.R;
import com.cityvoice.app.databinding.ItemHistoryBinding;
import com.cityvoice.app.models.ReportHistory;
import com.cityvoice.app.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

/** Shows the status history of one report, newest first. */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.Holder> {
    private final List<ReportHistory> history = new ArrayList<>();

    @SuppressLint("NotifyDataSetChanged")
    public void setHistory(List<ReportHistory> newHistory) {
        history.clear();
        history.addAll(newHistory);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ReportHistory entry = history.get(position);
        Context context = holder.itemView.getContext();
        String change;
        if (entry.getOldStatus() == null) {
            change = context.getString(R.string.history_submitted);
        } else if (entry.getOldStatus().equals(entry.getNewStatus())) {
            change = context.getString(R.string.history_response);
        } else {
            change = context.getString(R.string.history_change,
                    entry.getOldStatus(), entry.getNewStatus());
        }
        holder.views.changeText.setText(change);
        holder.views.timeText.setText(DateUtils.dateTime(entry.getChangedAt()));
        boolean hasResponse = entry.getAdminResponse() != null;
        holder.views.responseText.setVisibility(hasResponse ? View.VISIBLE : View.GONE);
        if (hasResponse) {
            holder.views.responseText.setText(
                    context.getString(R.string.city_response, entry.getAdminResponse()));
        }
    }

    @Override
    public int getItemCount() {
        return history.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final ItemHistoryBinding views;

        Holder(ItemHistoryBinding views) {
            super(views.getRoot());
            this.views = views;
        }
    }
}
