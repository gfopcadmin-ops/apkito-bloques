package com.apkito.bloques;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import java.util.Random;

/**
 * Blocos — jogo de blocos que caem (estilo arcade) offline: 10x16, peças coloridas,
 * pré-visualização da peça fantasma, níveis e recorde salvo. APKito, com.apkito.bloques.
 */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xFF0B1B29);
        getWindow().setNavigationBarColor(0xFF0B1B29);
        setContentView(new GameView(this));
    }

    static class GameView extends View {
        final int COLS = 10, ROWS = 16;
        int[][] grid = new int[ROWS][COLS];
        // 7 tetrominós em matrizes 4x4
        final int[][][] SHAPES = {
                {{0,0,0,0},{1,1,1,1},{0,0,0,0},{0,0,0,0}}, // I
                {{2,2},{2,2}},                             // O
                {{0,3,0},{3,3,3},{0,0,0}},                 // T
                {{0,4,4},{4,4,0},{0,0,0}},                 // S
                {{5,5,0},{0,5,5},{0,0,0}},                 // Z
                {{6,0,0},{6,6,6},{0,0,0}},                 // J
                {{0,0,7},{7,7,7},{0,0,0}},                 // L
        };
        final int[] COLORS = {0, 0xFF22D3EE, 0xFFFACC15, 0xFFA78BFA, 0xFF4ADE80, 0xFFF87171, 0xFF60A5FA, 0xFFFB923C};
        int cur = 0, rot = 0, cx = 3, cy = 0;
        int score = 0, lines = 0, level = 1, best = 0;
        boolean over = false;
        long lastDrop = 0, lastTouch = 0;
        final Random rnd = new Random();
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        float W, H, bx, by, cell;
        final RectF bLeft = new RectF(), bRot = new RectF(), bRight = new RectF(), bDown = new RectF();

        GameView(Context c) { super(c); setKeepScreenOn(true); }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = w; H = h;
            cell = Math.min(w * 0.095f, (h * 0.72f) / ROWS);
            bx = (w - cell * COLS) / 2f;
            by = h * 0.115f;
            float barY = by + cell * ROWS + h * 0.025f;
            float gap = w * 0.03f, bw = (w - gap * 5) / 4f, bh = Math.min(h * 0.085f, cell * 2.6f);
            bLeft.set(gap, barY, gap + bw, barY + bh);
            bRot.set(gap * 2 + bw, barY, gap * 2 + bw * 2, barY + bh);
            bRight.set(gap * 3 + bw * 2, barY, gap * 3 + bw * 3, barY + bh);
            bDown.set(gap * 4 + bw * 3, barY, gap * 4 + bw * 4, barY + bh);
            spawn();
        }

        int[][] shape(int type, int r) {
            int[][] m = SHAPES[type];
            int n = m.length;
            int[][] cur = new int[n][n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) cur[i][j] = m[i][j];
            for (int k = 0; k < r; k++) {
                int[][] nx = new int[n][n];
                for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) nx[j][n - 1 - i] = cur[i][j];
                cur = nx;
            }
            return cur;
        }

        void spawn() {
            cur = rnd.nextInt(7); rot = 0;
            int[][] s = shape(cur, rot);
            cx = (COLS - s.length) / 2; cy = 0;
            if (collide(s, cx, cy)) { over = true; }
        }

        boolean collide(int[][] s, int px, int py) {
            for (int i = 0; i < s.length; i++) for (int j = 0; j < s.length; j++) {
                if (s[i][j] == 0) continue;
                int x = px + j, y = py + i;
                if (x < 0 || x >= COLS || y >= ROWS) return true;
                if (y >= 0 && grid[y][x] != 0) return true;
            }
            return false;
        }

        void lock() {
            int[][] s = shape(cur, rot);
            for (int i = 0; i < s.length; i++) for (int j = 0; j < s.length; j++) {
                if (s[i][j] == 0) continue;
                int x = cx + j, y = cy + i;
                if (y >= 0 && y < ROWS && x >= 0 && x < COLS) grid[y][x] = s[i][j];
            }
            int cleared = 0;
            for (int r = ROWS - 1; r >= 0; r--) {
                boolean full = true;
                for (int c2 = 0; c2 < COLS; c2++) if (grid[r][c2] == 0) { full = false; break; }
                if (full) {
                    cleared++;
                    for (int rr = r; rr > 0; rr--) System.arraycopy(grid[rr - 1], 0, grid[rr], 0, COLS);
                    for (int c2 = 0; c2 < COLS; c2++) grid[0][c2] = 0;
                    r++;
                }
            }
            if (cleared > 0) {
                int[] pts = {0, 100, 300, 500, 800};
                score += pts[Math.min(4, cleared)] * level;
                lines += cleared;
                level = 1 + lines / 10;
            }
            if (score > best) best = score;
            spawn();
        }

        void rotate() {
            int[][] s = shape(cur, (rot + 1) % 4);
            if (!collide(s, cx, cy)) rot = (rot + 1) % 4;
            else if (!collide(s, cx - 1, cy)) { cx--; rot = (rot + 1) % 4; }
            else if (!collide(s, cx + 1, cy)) { cx++; rot = (rot + 1) % 4; }
        }

        void move(int dx) { if (!collide(shape(cur, rot), cx + dx, cy)) cx += dx; }

        void down() {
            if (!collide(shape(cur, rot), cx, cy + 1)) cy++;
            else lock();
        }

        void hardDrop() {
            while (!collide(shape(cur, rot), cx, cy + 1)) { cy++; score += 2; }
            lock();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() != MotionEvent.ACTION_DOWN) return true;
            long now = System.currentTimeMillis();
            if (over) { reset(); return true; }
            if (now - lastTouch < 90) return true;
            lastTouch = now;
            float x = e.getX(), y = e.getY();
            if (bLeft.contains(x, y)) move(-1);
            else if (bRight.contains(x, y)) move(1);
            else if (bRot.contains(x, y)) rotate();
            else if (bDown.contains(x, y)) down();
            else if (y < by) hardDrop();
            invalidate();
            return true;
        }

        void reset() {
            grid = new int[ROWS][COLS]; score = 0; lines = 0; level = 1; over = false; spawn(); lastDrop = System.currentTimeMillis();
        }

        long interval() { return Math.max(110, 600 - (level - 1) * 45); }

        @Override
        protected void onDraw(Canvas c) {
            long now = System.currentTimeMillis();
            // fundo
            p.setShader(new LinearGradient(0, 0, 0, H, new int[]{0xFF0B1B29, 0xFF0E2A3A, 0xFF123A4A}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);

            // cabeçalho
            t.setTypeface(Typeface.create("sans-serif-negro", Typeface.NORMAL));
            t.setTextAlign(Paint.Align.LEFT);
            t.setTextSize(W * 0.065f);
            t.setColor(0xFFFFC857);
            c.drawText("BLOQUES", W * 0.05f, H * 0.062f, t);
            t.setTypeface(Typeface.create("medio-sans-serif", Typeface.NORMAL));
            t.setTextSize(W * 0.036f);
            t.setColor(0xFF9FD3E3);
            c.drawText("APKito · rompe las líneas", W * 0.05f, H * 0.092f, t);
            t.setTextAlign(Paint.Align.RIGHT);
            t.setTypeface(Typeface.create("sans-serif-negro", Typeface.NORMAL));
            t.setTextSize(W * 0.05f);
            t.setColor(Color.WHITE);
            c.drawText(String.valueOf(score), W * 0.95f, H * 0.060f, t);
            t.setTypeface(Typeface.create("medio-sans-serif", Typeface.NORMAL));
            t.setTextSize(W * 0.034f);
            t.setColor(0xFF7CE0C3);
            c.drawText("nivel" + level + " · " + lines + "líneas", W * 0.95f, H * 0.090f, t);

            // tabuleiro
            p.setColor(0xB305141F);
            c.drawRoundRect(new RectF(bx - cell * 0.18f, by - cell * 0.18f, bx + cell * COLS + cell * 0.18f, by + cell * ROWS + cell * 0.18f), cell * 0.5f, cell * 0.5f, p);
            p.setColor(0x18FFFFFF);
            for (int r = 0; r < ROWS; r++) for (int col = 0; col < COLS; col++) {
                float x = bx + col * cell, y = by + r * cell;
                c.drawRoundRect(new RectF(x + 1, y + 1, x + cell - 1, y + cell - 1), cell * 0.16f, cell * 0.16f, p);
            }
            // peças fixas
            for (int r = 0; r < ROWS; r++) for (int col = 0; col < COLS; col++)
                if (grid[r][col] != 0) block(c, bx + col * cell, by + r * cell, COLORS[grid[r][col]]);

            if (!over) {
                // peça fantasma
                int[][] s = shape(cur, rot);
                int gy = cy;
                while (!collide(s, cx, gy + 1)) gy++;
                p.setColor(0x33FFFFFF);
                for (int i = 0; i < s.length; i++) for (int j = 0; j < s.length; j++) if (s[i][j] != 0) {
                    float x = bx + (cx + j) * cell, y = by + (gy + i) * cell;
                    c.drawRoundRect(new RectF(x + 2, y + 2, x + cell - 2, y + cell - 2), cell * 0.18f, cell * 0.18f, p);
                }
                // peça atual
                for (int i = 0; i < s.length; i++) for (int j = 0; j < s.length; j++) if (s[i][j] != 0)
                    block(c, bx + (cx + j) * cell, by + (cy + i) * cell, COLORS[s[i][j]]);

                // gravidade
                if (now - lastDrop >= interval()) { down(); lastDrop = now; }
                postInvalidateOnAnimation();
            } else {
                p.setColor(0xD9050E16);
                c.drawRect(0, 0, W, H, p);
                t.setTextAlign(Paint.Align.CENTER);
                t.setTypeface(Typeface.create("sans-serif-negro", Typeface.NORMAL));
                t.setTextSize(W * 0.085f);
                t.setColor(0xFFFFC857);
                c.drawText("FIN DEL PARTIDO", W / 2f, H * 0.36f, t);
                t.setTextSize(W * 0.055f);
                t.setColor(Color.WHITE);
                c.drawText("Puntos:" + score, W / 2f, H * 0.45f, t);
                t.setTypeface(Typeface.create("medio-sans-serif", Typeface.NORMAL));
                t.setTextSize(W * 0.044f);
                t.setColor(0xFF9FD3E3);
                c.drawText("Récord:" + best + " · " + lines + "líneas", W / 2f, H * 0.51f, t);
                t.setTypeface(Typeface.create("sans-serif-negro", Typeface.NORMAL));
                t.setTextSize(W * 0.05f);
                t.setColor(0xFF7CE0C3);
                c.drawText("TOCA PARA VOLVER A JUGAR", W / 2f, H * 0.64f, t);
            }

            // botões
            button(c, bLeft, "◀");
            button(c, bRot, "⟳");
            button(c, bRight, "▶");
            button(c, bDown, "▼");
            t.setTextAlign(Paint.Align.CENTER);
            t.setTypeface(Typeface.create("medio-sans-serif", Typeface.NORMAL));
            t.setTextSize(W * 0.028f);
            t.setColor(0x88FFFFFF);
            c.drawText("Tocar la parte superior = derribar  ·  ▼ = bajar", W / 2f, bLeft.bottom + H * 0.032f, t);
        }

        void block(Canvas c, float x, float y, int col) {
            p.setColor(col);
            c.drawRoundRect(new RectF(x + 1.5f, y + 1.5f, x + cell - 1.5f, y + cell - 1.5f), cell * 0.20f, cell * 0.20f, p);
            p.setColor(0x40FFFFFF);
            c.drawRoundRect(new RectF(x + cell * 0.18f, y + cell * 0.14f, x + cell * 0.82f, y + cell * 0.34f), cell * 0.1f, cell * 0.1f, p);
        }

        void button(Canvas c, RectF r, String s) {
            p.setColor(0xFF1B4361);
            c.drawRoundRect(r, r.height() * 0.32f, r.height() * 0.32f, p);
            p.setColor(0x33FFFFFF);
            c.drawRoundRect(new RectF(r.left + 3, r.top + 3, r.right - 3, r.top + r.height() * 0.35f), r.height() * 0.2f, r.height() * 0.2f, p);
            t.setTextAlign(Paint.Align.CENTER);
            t.setTypeface(Typeface.create("sans-serif-negro", Typeface.NORMAL));
            t.setTextSize(r.height() * 0.52f);
            t.setColor(Color.WHITE);
            Paint.FontMetrics fm = t.getFontMetrics();
            float ty = r.centerY() - (fm.ascent + fm.descent) / 2f;
            c.drawText(s, r.centerX(), ty, t);
        }
    }
}
