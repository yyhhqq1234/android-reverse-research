package com.fj.menu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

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
    private final RectF mBox = new RectF();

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

        // animatronic pins
        for (int i = 0; i < mPins.size(); i++) {
            Pin p = mPins.get(i);
            if (p.x == 0 && p.y == 0) {
                continue;
            }
            float px = pad + (p.x - minX) * s;
            float py = pad + (p.y - minY) * s;
            // link to nearest node
            Node best = null;
            int bd = Integer.MAX_VALUE;
            for (int k = 0; k < mNodes.size(); k++) {
                Node n = mNodes.get(k);
                int dx = n.x - p.x;
                int dy = n.y - p.y;
                int d = dx * dx + dy * dy;
                if (d < bd) {
                    bd = d;
                    best = n;
                }
            }
            if (best != null) {
                float bx = pad + (best.x - minX) * s;
                float by = pad + (best.y - minY) * s;
                mStroke.setStrokeWidth(2f);
                mStroke.setColor(p.color & 0x80FFFFFF);
                canvas.drawLine(bx, by, px, py, mStroke);
            }
            mFill.setColor(p.color);
            canvas.drawCircle(px, py, 9f, mFill);
            mText.setTextSize(18f);
            mText.setColor(p.color);
            canvas.drawText(p.label, px - 6f, py - 14f, mText);
        }
    }
}
