package org.team4153.core.config.impl;

import java.util.ArrayList;
import java.util.Arrays;

import org.team4153.core.config.*;
import org.team4153.core.config.ConfigValue.*;

public final class ObjectBuilder implements ConfigValue {
  public Type type() {return null;}
  public String stringValue() {return null;}
  public boolean isIntermediate() {return true;}

  // just for 0-alloc `<T> T[] Collection.toArray(T[])` usage.
  static final String[]      EMPTY_S  = new String[0];
  static final ConfigValue[] EMPTY_CV = new ConfigValue[0];

  private final ArrayList<String> keys        = new ArrayList<>();
  private final ArrayList<ConfigValue> values = new ArrayList<>();

  public void add(String key, ConfigValue value) {add(key, value, false);}
  public void add(String key, ConfigValue value, boolean listAppend) {
    int idx = keys.indexOf(key);
    if (idx == -1) {
      if (listAppend) {
        keys.add(key);
        values.add(new ConfigList(new ConfigValue[]{ value }));
        return;
      }
      else {
        keys.add(key);
        values.add(value);
        return;
      }
    }


    ConfigValue existing = values.get(idx);
    if (listAppend) {
      if (existing instanceof ConfigList list) {
        ConfigValue[] valuess = list.unsafeValues();
        ConfigValue[] newValues = new ConfigValue[valuess.length + 1];

        System.arraycopy(valuess, 0, newValues, 0, valuess.length);
        newValues[valuess.length] = value;

        values.set(idx, new ConfigList(newValues));
      }
      else {

        values.set(idx, new ConfigList(new ConfigValue[]{ value }));
      }
      return;
    }

    // only merge if both are objects
    if (!existing.isObject()) {
      values.set(idx, value);
      return;
    }

    if (!value.isObject()) {
      values.set(idx, value);
      return;
    }

    values.set(idx, merge((ConfigObject) existing, (ConfigObject) value));
  }

  public ConfigObject build() {
    String[]      ks = keys.toArray(EMPTY_S);
    ConfigValue[] vs = values.toArray(EMPTY_CV);

    sort(ks, vs);

    return new ConfigObject(vs, ks);
  }



  // This is probably the worst way of doing this but whatever. This also will guaranteeably not be C1-ed
  static ConfigObject merge(ConfigObject a, ConfigObject b) {
    int i = 0; // keep i in first few registers for faster bytecodes (iload_3)
    ConfigValue[] aValues = a.unsafeValues();
    String[]      aKeys   = a.unsafeKeys();
    ConfigValue[] bValues = b.unsafeValues();
    String[]      bKeys   = b.unsafeKeys();

    ObjectBuilder ob = new ObjectBuilder();

    for (; i < aValues.length; i++) {
      ob.add(aKeys[i], aValues[i]);
    }

    for (i = 0; i < bValues.length; i++) {
      ob.add(bKeys[i], bValues[i]);
    }

    return ob.build();
  }

  static ConfigList merge(ConfigList a, ConfigList b) {
    ConfigValue[] aValues = a.unsafeValues();
    ConfigValue[] bValues = b.unsafeValues();

    ConfigValue[] out = new ConfigValue[aValues.length + bValues.length];

    System.arraycopy(aValues, 0, out, 0, aValues.length);
    System.arraycopy(bValues, 0, out, aValues.length, bValues.length);

    return new ConfigList(out);
  }


  // NOTE: this might cause a lot of cache misses?
  static void sort(String[] keys, ConfigValue[] values) {
    final int length = keys.length;

    for (int i = length / 2 - 1; i >= 0; i--) {
      heapify(keys, values, length, i);
    }

    for (int i = length - 1; i > 0; i--) {
      String tempKey = keys[i];
      ConfigValue tempValue = values[i];

      keys[i] = keys[0];
      values[i] = values[0];

      keys[0] = tempKey;
      values[0] = tempValue;

      heapify(keys, values, i, 0);
    }
  }


  // might hit C1
  private static void heapify(String[] keys, ConfigValue[] values, int n, int i) {
    int largest = i;

    int left = 2 * i + 1;
    int right = 2 * i + 2;

    // compare based on keys
    if (left < n && keys[left].compareTo(keys[largest]) > 0) {
      largest = left;
    }

    if (right < n && keys[right].compareTo(keys[largest]) > 0) {
      largest = right;
    }


    if (largest != i) {
      // swap values in accordance to keys
      String tempKey = keys[i];
      ConfigValue tempValue = values[i];

      keys[i] = keys[largest];
      values[i] = values[largest];

      keys[largest] = tempKey;
      values[largest] = tempValue;

      heapify(keys, values, n, largest);
    }
  }
}