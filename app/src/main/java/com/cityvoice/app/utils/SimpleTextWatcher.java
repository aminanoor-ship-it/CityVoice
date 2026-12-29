package com.cityvoice.app.utils;

import android.text.Editable;
import android.text.TextWatcher;

/** Runs one action each time the text of a field changes. */
public class SimpleTextWatcher implements TextWatcher {
    private final Runnable onChanged;

    public SimpleTextWatcher(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    @Override
    public void beforeTextChanged(CharSequence text, int start, int count, int after) { }

    @Override
    public void onTextChanged(CharSequence text, int start, int before, int count) { }

    @Override
    public void afterTextChanged(Editable text) {
        onChanged.run();
    }
}
