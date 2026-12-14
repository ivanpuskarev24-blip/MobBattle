package net.minecraft.network.chat;

public class Component {
    private final String text;
    private Component(String t) { text = t; }
    public static Component literal(String s) { return new Component(s); }
    public String getString() { return text; }
    @Override public String toString() { return text; }
}
