package com.github.thermo911;

import java.util.HashMap;
import java.util.Map;

public class Environment {
    private final Environment parent;
    private final Map<String, Object> values = new HashMap<>();

    public Environment() {
        this(null);
    }

    public Environment(Environment parent) {
        this.parent = parent;
    }

    public void define(String name, Object value) {
        values.put(name, value);
    }

    public void assign(String name, Object value) {
        if (!values.containsKey(name)) {
            if (parent == null) {
                throw new EvaluateError("Variable " + name + " is unknown.");
            }
            parent.assign(name, value);
            return;
        }
        values.put(name, value);
    }

    public Object get(String name) {
        if (!values.containsKey(name)) {
            if (parent == null) {
                throw new EvaluateError("Variable " + name + " is not defined.");
            }
            return parent.get(name);
        }
        return values.get(name);
    }
}
