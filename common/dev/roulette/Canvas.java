package dev.roulette;

/** Minimal 2D drawing surface implemented per Minecraft version. Colours are ARGB. */
public interface Canvas {
    void fill(int x1, int y1, int x2, int y2, int argb);
    void gradient(int x1, int y1, int x2, int y2, int top, int bottom);
    void text(String s, float x, float y, int argb);
    int width(String s);
    void push();
    void pop();
    void translate(float x, float y);
    void scale(float s);
    void rotate(float degrees);
    int screenW();
    int screenH();

    /** Sound hooks: click, land, complete, fail, pop. */
    interface Sfx { void play(String sound, float pitch); }
}
