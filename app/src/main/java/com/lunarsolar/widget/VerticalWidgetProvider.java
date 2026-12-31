package com.lunarsolar.widget;

/** Option B — Vertical 4×2 (portrait): Lunar on top, Solar & Earth on bottom. */
public class VerticalWidgetProvider extends BaseWidgetProvider {
    @Override
    protected WidgetRenderer.LayoutMode getLayoutMode() {
        return WidgetRenderer.LayoutMode.VERTICAL;
    }
}
