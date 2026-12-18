package com.labscript.engine.simulink;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One section of an R2010a .mdl file: {@code Name { key value ... child { } }}. */
public final class MdlNode {
    public final String name;
    public final Map<String, String> props = new LinkedHashMap<>();
    public final List<MdlNode> kids = new ArrayList<>();
    public MdlNode(String name) { this.name = name; }
    public String get(String k) { return props.get(k); }
    public String get(String k, String d) { String v = props.get(k); return v == null ? d : v; }
    public List<MdlNode> all(String n) { List<MdlNode> o = new ArrayList<>(); for (MdlNode k : kids) if (k.name.equals(n)) o.add(k); return o; }
    public MdlNode first(String n) { for (MdlNode k : kids) if (k.name.equals(n)) return k; return null; }
}
