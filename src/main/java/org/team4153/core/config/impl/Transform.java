package org.team4153.core.config.impl;

import java.util.Arrays;
import java.util.Stack;

import org.team4153.core.config.ConfigValue;
import static org.team4153.core.config.ConfigValue.*;
import org.team4153.core.config.impl.Computable.*;

public class Transform {
  public final ConfigValue root;
  public final Stack<String> stack = new Stack<>();

  public Transform(ConfigValue root) {
    this.root = root;
  }

  public void transform() {
    traverse(root, root);
  }

  public void traverse(ConfigValue parent, ConfigValue elem) {
    if (elem instanceof Computable c) {
      compute(parent, c);
    }
    else if (elem instanceof ConfigObject object) {
      ConfigValue[] vals = object.unsafeValues();
      String[] keys = object.unsafeKeys();

      for (int i = 0; i < keys.length; i++) {
        stack.push(keys[i]);
        traverse(object, vals[i]);
        assert stack.pop().equals(keys[i]);
      }
    }
    else if (elem instanceof ConfigList list) {
      ConfigValue[] arr = list.unsafeValues();

      for (int i = 0; i < arr.length; i++) {
        String str = Integer.toString(i);
        stack.push(str);
        traverse(list, arr[i]);
        assert stack.pop().equals(str);
      }
    }
  }

  public void compute(ConfigValue parent, Computable computable) {
    String key = stack.peek();

    ConfigValue[] values = switch (parent) {
      case ConfigObject o -> o.unsafeValues();
      case ConfigList   l -> l.unsafeValues();
      default -> throw new IllegalArgumentException(parent.toString());
    };
    int index;

    ConfigValue o = switch (computable) {
      case Concat cc -> {
        ConfigValue left = cc.left, right = cc.right;

        if (left instanceof Computable c) {
          left = computeNested(cc, c);
        }
        if (right instanceof Computable c) {
          right = computeNested(cc, c);
        }

        if (parent instanceof ConfigObject object) {
          String[] keys = object.unsafeKeys();
          index = Arrays.binarySearch(keys, key);
        }
        else {
          index = Integer.parseInt(key);
        }
        yield Concat.concat(left, right);
      }

      case Splice s -> {
        String path = s.path;
        boolean optional = s.optional;
        ConfigValue res = null;

        ConfigValue target = resolve(parent, path);
        if (target == null) {
          target = resolve(root, path);

          if (target == null) res = optional? null : ConfigNull;
        }

        if (parent instanceof ConfigObject object) {
          String[] keys = object.unsafeKeys();
          index = Arrays.binarySearch(keys, key);
        }
        else {
          index = Integer.parseInt(key);
        }

        if (target == null) yield res;
        else yield validateSplice(s, target);
      }

      default -> throw new IllegalArgumentException(computable.toString());
    };

    values[index] = o;
  }


  private ConfigValue computeNested(Computable parent, Computable computable) {
    return switch (computable) {
      case Concat cc -> {
        ConfigValue left = cc.left, right = cc.right;

        if (left instanceof Computable c) {
          left = computeNested(computable, c);
        }
        if (right instanceof Computable c) {
          right = computeNested(computable, c);
        }

        yield Concat.concat(left, right);
      }

      case Splice s -> {
        String path = s.path;
        boolean optional = s.optional;

        ConfigValue target = resolve(parent, path);
        if (target == null) {
          target = resolve(root, path);

          if (target == null) yield optional? null : ConfigNull;
        }

        yield validateSplice(s, target);
      }

      default -> throw new IllegalArgumentException(computable.toString());
    };
  }


  private ConfigValue validateSplice(Splice s, ConfigValue target) {
    if (target instanceof Splice t) {
      String path = t.path;
      boolean optional = t.optional;

      ConfigValue targetTarget = resolve(root, path);
      if (targetTarget == null) {
        return optional? null : ConfigNull;
      }

      String stackString = stackString();
      if (targetTarget == s || stackString.equals(path)) {
        throw new ConfigException.UnresolvedSubstitution(stackString, path);
      }

      if (targetTarget instanceof Computable computable) {
        return computeNested(s, computable);
      }
      else {
        return target;
      }
    }
    else if (target instanceof Computable computable) {
      return computeNested(s, computable);
    }
    else {
      return target;
    }
  }


  public ConfigValue resolve(ConfigValue elem, String path) {
    int idx = path.indexOf('.');
    if (path.isEmpty()) {
      return elem;
    }
    else if (elem instanceof ConfigObject object) {
      if (idx == -1) {
        return object.get(path);
      }

      String part = path.substring(0, idx);
      String rest = path.substring(idx + 1);

      ConfigValue v = object.get(part);
      return resolve(v, rest);
    }
    else if (elem instanceof ConfigList l) {
      if (idx == -1) {
        int element = Integer.parseInt(path);
        return l.get(element);
      }

      int element = Integer.parseInt(path.substring(0, idx));
      String rest = path.substring(idx + 1);

      ConfigValue v = l.get(element);
      return resolve(v, rest);
    }
    else {
      return null;
    }
  }

  public String stackString() {
    StringBuilder sb = new StringBuilder();

    for (int i = 0; i < stack.size() - 1; i++) {
      sb.append(stack.get(i)).append('.');
    }
    sb.append(stack.lastElement());

    return sb.toString();
  }
}
