package com.lunarsolar.widget;

/** Option A — Horizontal 2×4 (landscape): Lunar on left, Solar & Earth on right. */
public class HorizontalWidgetProvider extends BaseWidgetProvider {
    @Override
    protected WidgetRenderer.LayoutMode getLayoutMode() {
        return WidgetRenderer.LayoutMode.HORIZONTAL;
    }
}
