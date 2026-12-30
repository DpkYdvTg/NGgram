package org.thunderdog.challegram.charts.view_data;

import android.animation.ValueAnimator;
import android.graphics.Paint;
import android.graphics.Path;

import androidx.core.graphics.ColorUtils;

import org.thunderdog.challegram.charts.BaseChartView;
import org.thunderdog.challegram.charts.data.ChartData;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;


public class LineViewData {

    public final ChartData.Line line;
    public final Paint bottomLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    public final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    public final Paint selectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public final Path bottomLinePath = new Path();
    public final Path chartPath = new Path();
    public final Path chartPathPicker = new Path();
    public ValueAnimator animatorIn;
    public ValueAnimator animatorOut;
    public int linesPathBottomSize;

    public float[] linesPath;
    public float[] linesPathBottom;

    public int lineColor;

    public boolean enabled = true;

    public float alpha = 1f;

    public LineViewData(ChartData.Line line) {
        this.line = line;

        paint.setStrokeWidth(Screen.dpf(2));
        paint.setStyle(Paint.Style.STROKE);
        if (!BaseChartView.USE_LINES) {
            paint.setStrokeJoin(Paint.Join.ROUND);
        }
        paint.setColor(line.color);

        bottomLinePaint.setStrokeWidth(Screen.dpf(1));
        bottomLinePaint.setStyle(Paint.Style.STROKE);
        bottomLinePaint.setColor(line.color);

        selectionPaint.setStrokeWidth(Screen.dpf(10));
        selectionPaint.setStyle(Paint.Style.STROKE);
        selectionPaint.setStrokeCap(Paint.Cap.ROUND);
        selectionPaint.setColor(line.color);


        linesPath = new float[line.y.length << 2];
        linesPathBottom = new float[line.y.length << 2];
    }

    /** NGgram: the series' place in its chart (set by BaseChartView.setData with Expressive design), or -1. */
    public int nggramIndex = -1;

    /** NGgram M3E: series colours from the roles: primary, tertiary, secondary, error, then their containers. */
    private static final int[] NGGRAM_SERIES = {
        com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY,
        com.dpkydv.nggram.appearance.NggramExpressive.TERTIARY,
        com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY,
        com.dpkydv.nggram.appearance.NggramExpressive.ERROR,
        com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY_CONTAINER,
        com.dpkydv.nggram.appearance.NggramExpressive.TERTIARY_CONTAINER,
        com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER,
        com.dpkydv.nggram.appearance.NggramExpressive.ERROR_CONTAINER
    };

    /**
     * NGgram M3E: series 5 to 8 in the light scheme. The containers (tone 90) all but vanish on the chart card
     * (surfaceContainerLow, tone 96), so they take the on-containers (tone 10 to 30) there. Dark keeps the containers:
     * there the on-containers (tone 90) would look like series 1 to 4 (tone 80).
     */
    private static final int[] NGGRAM_SERIES_LIGHT_EXTRA = {
        com.dpkydv.nggram.appearance.NggramExpressive.ON_PRIMARY_CONTAINER,
        com.dpkydv.nggram.appearance.NggramExpressive.ON_TERTIARY_CONTAINER,
        com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER,
        com.dpkydv.nggram.appearance.NggramExpressive.ON_ERROR_CONTAINER
    };

    public void updateColors() {
        if (nggramIndex >= 0 && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
            final int slot = nggramIndex % NGGRAM_SERIES.length;
            int role = NGGRAM_SERIES[slot];
            if (slot >= 4 && !Theme.isDark()) {
                role = NGGRAM_SERIES_LIGHT_EXTRA[slot - 4];
            }
            lineColor = com.dpkydv.nggram.appearance.NggramExpressive.color(role);
            paint.setColor(lineColor);
            bottomLinePaint.setColor(lineColor);
            selectionPaint.setColor(lineColor);
            return;
        }
        /*TODO if (line.colorKey != null && Theme.hasThemeKey(line.colorKey)) {
            lineColor = Theme.getColor(line.colorKey);
        } else {*/
            int color = Theme.fillingColor(); // key_windowBackgroundWhite
            boolean darkBackground = ColorUtils.calculateLuminance(color) < 0.5f;
            lineColor = darkBackground ? line.colorDark : line.color;
        //}
        paint.setColor(lineColor);
        bottomLinePaint.setColor(lineColor);
        selectionPaint.setColor(lineColor);
    }
}
