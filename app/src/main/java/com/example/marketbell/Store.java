package com.example.marketbell;

import android.content.*;
import org.json.*;
import java.util.*;

final class Store {
    static final String PREF="marketbell", KEY="items";
    static JSONArray get(Context c) {
        try { return new JSONArray(c.getSharedPreferences(PREF,0).getString(KEY,"[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    static void put(Context c, JSONArray a) { c.getSharedPreferences(PREF,0).edit().putString(KEY,a.toString()).apply(); }
}
