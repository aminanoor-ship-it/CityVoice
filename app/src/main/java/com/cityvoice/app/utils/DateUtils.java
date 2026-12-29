package com.cityvoice.app.utils;

import java.text.DateFormat;
import java.util.Date;

public final class DateUtils {
    private DateUtils() { }

    public static String date(long millis) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(millis));
    }

    public static String dateTime(long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(millis));
    }
}
