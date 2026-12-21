package br.com.vegajus.app;

import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Só o que PendingReturn e Trail usam. */
final class Disk implements SharedPreferences, SharedPreferences.Editor {

    final Map<String, Object> values = new HashMap<>();

    @Override
    public String getString(String key, String fallback) {
        return (String) values.getOrDefault(key, fallback);
    }

    @Override
    public long getLong(String key, long fallback) {
        return (Long) values.getOrDefault(key, fallback);
    }

    @Override
    public Editor edit() {
        return this;
    }

    @Override
    public Editor putString(String key, String value) {
        values.put(key, value);
        return this;
    }

    @Override
    public Editor putLong(String key, long value) {
        values.put(key, value);
        return this;
    }

    @Override
    public Editor clear() {
        values.clear();
        return this;
    }

    @Override
    public boolean commit() {
        return true;
    }

    @Override
    public void apply() {}

    @Override
    public Map<String, ?> getAll() {
        return values;
    }

    @Override
    public boolean contains(String key) {
        return values.containsKey(key);
    }

    @Override
    public Set<String> getStringSet(String key, Set<String> fallback) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int getInt(String key, int fallback) {
        throw new UnsupportedOperationException();
    }

    @Override
    public float getFloat(String key, float fallback) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean getBoolean(String key, boolean fallback) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Editor putStringSet(String key, Set<String> value) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Editor putInt(String key, int value) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Editor putFloat(String key, float value) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Editor putBoolean(String key, boolean value) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Editor remove(String key) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        throw new UnsupportedOperationException();
    }
}
