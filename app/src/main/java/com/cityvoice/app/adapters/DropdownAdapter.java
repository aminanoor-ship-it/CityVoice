package com.cityvoice.app.adapters;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Filter;

import androidx.annotation.NonNull;

import java.util.List;

/** A dropdown list that always offers every option, whichever one is already selected. */
public class DropdownAdapter extends ArrayAdapter<String> {
    private final List<String> options;

    public DropdownAdapter(Context context, List<String> options) {
        super(context, android.R.layout.simple_list_item_1, options);
        this.options = options;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                results.values = options;
                results.count = options.size();
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                notifyDataSetChanged();
            }
        };
    }
}
