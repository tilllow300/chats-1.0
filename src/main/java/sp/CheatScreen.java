package sp;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

public class CheatScreen
extends Screen {
    private static final String[] THEMES = new String[]{"Lava", "Eis", "Galaxie", "Blitz", "Matrix"};
    private static final int[][] COLORS = new int[][]{{3802368, 14170624, 16765498}, {268851, 1869521, 14744319}, {852513, 6954928, 16743129}, {657944, 3882920, 16775018}, {2560, 748319, 7143290}};
    private static int theme = 0;
    private int clicked = -1;
    private long clickTime;

    public CheatScreen() {
        super(Text.literal("SP Cheats"));
    }

    public boolean shouldPause() {
        return false;
    }

    public void renderBackground(DrawContext g, int mx, int my, float d) {
    }

    private int left() {
        return this.width / 2 - 110;
    }

    private int top() {
        return this.height / 2 - 105;
    }

    private int buttonY(int i) {
        return this.top() + 30 + i * 28;
    }

    private static int mix(int a, int b, double f) {
        int r = 0;
        for (int sh = 0; sh <= 16; sh += 8) {
            int x = a >> sh & 0xFF;
            int y = b >> sh & 0xFF;
            r |= (int)((double)x + (double)(y - x) * f) << sh;
        }
        return r;
    }

    private static int color(double v, int alpha) {
        v = Math.max(0.0, Math.min(1.0, v));
        int[] c = COLORS[theme];
        int rgb = v < 0.6 ? CheatScreen.mix(c[0], c[1], v / 0.6) : CheatScreen.mix(c[1], c[2], (v - 0.6) / 0.4);
        return alpha << 24 | rgb;
    }

    private void plasma(DrawContext g, int x, int y, int w, int h, double t, double bright) {
        for (int i = 0; i < w; i += 4) {
            for (int j = 0; j < h; j += 4) {
                double v = Math.sin((double)(x + i) * 0.06 + t) + Math.sin((double)(y + j) * 0.09 - t * 1.6) + Math.sin((double)(i + j) * 0.04 + t * 0.7);
                g.fill(x + i, y + j, Math.min(x + i + 4, x + w), Math.min(y + j + 4, y + h), CheatScreen.color((v + 3.0) / 6.0 * bright, 235));
            }
        }
    }

    public void render(DrawContext g, int mx, int my, float delta) {
        double t = (double)(System.currentTimeMillis() % 100000L) / 500.0;
        int l = this.left();
        int top = this.top();
        g.fill(0, 0, this.width, this.height, -1879048192);
        this.plasma(g, l, top, 220, 212, t, 0.55);
        for (int i = 0; i < 45; ++i) {
            double p = (t * (0.08 + (double)(i % 5) * 0.02) + (double)i * 0.137) % 1.0;
            if (theme == 0 || theme == 2) {
                p = 1.0 - p;
            }
            int px = l + i * 53 % 216 + (int)(Math.sin(t + (double)i) * 3.0) + 1;
            int py = top + (int)(p * 200.0);
            g.fill(px, py, px + 2, py + (theme == 4 ? 10 : 2), CheatScreen.color(1.0, 200));
        }
        if (theme == 3 && (int)(t * 4.0) % 5 == 0) {
            int x = l + 20 + (int)(t * 97.0) % 180;
            for (int y = top; y < top + 212; y += 12) {
                g.fill(x += (y * 31 + (int)t) % 13 - 6, y, x + 2, y + 12, -1);
            }
        }
        g.drawCenteredTextWithShadow(this.textRenderer, "\u2726 SP CHEATS \u2726", this.width / 2, top + 10, CheatScreen.color(0.9 + Math.sin(t * 3.0) * 0.1, 255));
        String[] labels = new String[]{"Hitbox: " + (SpCheats.hitbox == 0.0f ? "AUS" : "+" + SpCheats.hitbox), "Mace-Spam: " + CheatScreen.onOff(SpCheats.spam), "Auto-Stun-Slam: " + CheatScreen.onOff(SpCheats.stunSlam), "Totem-Dummy: " + CheatScreen.onOff(SpCheats.totem), "Obsidian-Box: " + (SpCheats.box == 0 ? "AUS" : SpCheats.box + "x" + SpCheats.box), "Effekt: " + THEMES[theme]};
        boolean[] on = new boolean[]{SpCheats.hitbox > 0.0f, SpCheats.spam, SpCheats.stunSlam, SpCheats.totem, SpCheats.box > 0, true};
        for (int i = 0; i < 6; ++i) {
            int x = l + 20;
            int y = this.buttonY(i);
            boolean hover = mx >= x && mx < x + 180 && my >= y && my < y + 22;
            this.plasma(g, x - 2, y - 2, 184, 26, t * 3.0, hover ? 1.0 : 0.7);
            if (on[i]) {
                this.plasma(g, x, y, 180, 22, t * 2.0 + (double)i, 0.75);
            } else {
                g.fill(x, y, x + 180, y + 22, -267382768);
            }
            long age = System.currentTimeMillis() - this.clickTime;
            if (i == this.clicked && age < 400L) {
                for (int k = 0; k < 20; ++k) {
                    double a = (double)k * Math.PI / 10.0;
                    double r = (double)age / 8.0;
                    int sx = x + 90 + (int)(Math.cos(a) * r * 2.2);
                    int sy = y + 11 + (int)(Math.sin(a) * r);
                    g.fill(sx, sy, sx + 3, sy + 3, CheatScreen.color(1.0, 255));
                }
            }
            g.drawCenteredTextWithShadow(this.textRenderer, labels[i], this.width / 2, y + 7, -1);
        }
    }

    private static String onOff(boolean b) {
        return b ? "AN" : "AUS";
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        for (int i = 0; i < 6; ++i) {
            if (mx < (double)(this.left() + 20) || mx >= (double)(this.left() + 200) || my < (double)this.buttonY(i) || my >= (double)(this.buttonY(i) + 22)) continue;
            switch (i) {
                case 0: {
                    SpCheats.hitbox = SpCheats.hitbox == 0.0f ? 0.5f : (SpCheats.hitbox < 1.0f ? 1.0f : 0.0f);
                    break;
                }
                case 1: {
                    SpCheats.spam = !SpCheats.spam;
                    break;
                }
                case 2: {
                    SpCheats.stunSlam = !SpCheats.stunSlam;
                    break;
                }
                case 3: {
                    SpCheats.totem = !SpCheats.totem;
                    break;
                }
                case 4: {
                    SpCheats.box = (SpCheats.box + 1) % 3;
                    break;
                }
                default: {
                    theme = (theme + 1) % THEMES.length;
                }
            }
            this.clicked = i;
            this.clickTime = System.currentTimeMillis();
            this.client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            return true;
        }
        return super.mouseClicked(click, doubled);
    }
}

