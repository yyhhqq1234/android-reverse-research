package com.fj.menu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Mini radar: camera nodes of the FNAF map + live animatronic position pins. */
public final class EspRadar extends View {

    public static final class Node {
        public String name;
        public int x;
        public int y;
    }

    public static final class Pin {
        public String name;
        public String label;
        public int x;
        public int y;
        public int color;
        public String nearest = "-";
        public int dist = -1;
        public boolean hidden;
    }

    private final List<Node> mNodes = new ArrayList<Node>();
    private final List<Pin> mPins = new ArrayList<Pin>();
    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG);

    public EspRadar(Context c) {
        super(c);
        mText.setColor(0xFFB9CBD6);
        mText.setTextSize(18f);
    }

    public void setData(List<Node> nodes, List<Pin> pins) {
        mNodes.clear();
        mNodes.addAll(nodes);
        mPins.clear();
        mPins.addAll(pins);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        mFill.setColor(0xFF0B1014);
        canvas.drawRoundRect(new RectF(0, 0, w, h), 8f, 8f, mFill);
        if (mNodes.isEmpty()) {
            canvas.drawText("未取到相机节点", 12f, h / 2f, mText);
            return;
        }
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < mNodes.size(); i++) {
            Node n = mNodes.get(i);
            minX = Math.min(minX, n.x);
            minY = Math.min(minY, n.y);
            maxX = Math.max(maxX, n.x);
            maxY = Math.max(maxY, n.y);
        }
        float pad = 46f;
        float sx = (w - pad * 2f) / Math.max(1f, (maxX - minX));
        float sy = (h - pad * 2f) / Math.max(1f, (maxY - minY));
        float s = Math.min(sx, sy);

        // camera nodes
        for (int i = 0; i < mNodes.size(); i++) {
            Node n = mNodes.get(i);
            float px = pad + (n.x - minX) * s;
            float py = pad + (n.y - minY) * s;
            mFill.setColor(0xFF24323C);
            canvas.drawCircle(px, py, 11f, mFill);
            mStroke.setStyle(Paint.Style.STROKE);
            mStroke.setStrokeWidth(2f);
            mStroke.setColor(0xFF3F5563);
            canvas.drawCircle(px, py, 11f, mStroke);
            mText.setTextSize(16f);
            mText.setColor(0xFF8FA3B0);
            canvas.drawText(n.name, px + 14f, py + 6f, mText);
        }

        // group pins that sit on the same spot / same camera so nothing is hidden
        Map<String, List<Pin>> groups = new LinkedHashMap<String, List<Pin>>();
        for (int i = 0; i < mPins.size(); i++) {
            Pin p = mPins.get(i);
            if (p.x == 0 && p.y == 0) {
                continue;
            }
            String key = (p.dist >= 0 && p.dist <= 80)
                    ? ("N:" + p.nearest)
                    : ("P:" + Math.round(p.x / 24f) + "," + Math.round(p.y / 24f));
            List<Pin> list = groups.get(key);
            if (list == null) {
                list = new ArrayList<Pin>();
                groups.put(key, list);
            }
            list.add(p);
        }

        for (Map.Entry<String, List<Pin>> e : groups.entrySet()) {
            List<Pin> g = e.getValue();
            Pin first = g.get(0);
            // anchor: nearest node when close, otherwise the pin itself
            float ax = pad + (first.x - minX) * s;
            float ay = pad + (first.y - minY) * s;
            Node anchorNode = null;
            if (first.dist >= 0 && first.dist <= 80) {
                for (int k = 0; k < mNodes.size(); k++) {
                    if (mNodes.get(k).name.equals(first.nearest)) {
                        anchorNode = mNodes.get(k);
                        break;
                    }
                }
            }
            float nx = anchorNode == null ? ax : pad + (anchorNode.x - minX) * s;
            float ny = anchorNode == null ? ay : pad + (anchorNode.y - minY) * s;

            if (g.size() == 1) {
                drawPin(canvas, first, ax, ay, nx, ny);
            } else {
                // 同点多敌：围成一圈，全部画出来
                float radius = 15f + 2f * g.size();
                for (int k = 0; k < g.size(); k++) {
                    Pin p = g.get(k);
                    double ang = -Math.PI / 2 + 2 * Math.PI * k / g.size();
                    float px = ax + (float) (Math.cos(ang) * radius);
                    float py = ay + (float) (Math.sin(ang) * radius);
                    drawPin(canvas, p, px, py, nx, ny);
                }
            }
        }
    }

    private void drawPin(Canvas canvas, Pin p, float px, float py, float nx, float ny) {
        mStroke.setStyle(Paint.Style.STROKE);
        mStroke.setStrokeWidth(1.6f);
        mStroke.setColor(p.color & 0x80FFFFFF);
        canvas.drawLine(nx, ny, px, py, mStroke);
        mFill.setColor(p.color);
        canvas.drawCircle(px, py, 8f, mFill);
        mStroke.setStyle(Paint.Style.STROKE);
        mStroke.setStrokeWidth(1.5f);
        mStroke.setColor(Color.BLACK);
        canvas.drawCircle(px, py, 8f, mStroke);
        mText.setTextSize(17f);
        mText.setColor(p.color);
        canvas.drawText(p.label, px - 5f, py - 12f, mText);
    }
}
