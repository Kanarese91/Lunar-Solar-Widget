package com.lunarsolar.widget;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * Companion studio app styled after Ayana / Nothing OS. Automatically follows
 * the device Light / Dark mode, exposes SOLID / FROST / TRANSPARENT style pills
 * and AUTO / LIGHT / DARK appearance pills, previews both 2x4 Horizontal & 4x2
 * Vertical widgets live with Space Grotesk + JetBrains Mono typography, and pins
 * either receiver to the home screen in one tap.
 */
public class MainActivity extends Activity {

    private static final int REQ_LOC = 1001;
    private static final int COL_RED = WidgetRenderer.COL_SIGNAL_RED;

    private Typeface displayFont;
    private Typeface monoFont;

    // Resolved UI colors (refreshed on Light/Dark switches)
    private int uiBg, uiSurface, uiBorder, uiPrimary, uiSecondary;

    private ImageView previewImage;
    private FrameLayout previewBackdrop;
    private TextView infoText;
    private TextView dateOffsetLabel;
    private TextView locationBadge;
    private SeekBar dateScrubber;
    private EditText latInput;
    private EditText lonInput;

    private Button tabHoriz, tabVert;
    private Button styleSolid, styleFrost, styleClear;
    private Button appAuto, appLight, appDark;

    private WidgetRenderer.LayoutMode previewMode = WidgetRenderer.LayoutMode.HORIZONTAL;
    private int dayOffset = 0;
    private boolean userTouchedSpinner = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadFonts();
        WidgetRefreshJobService.schedule(this);
        rebuildAndRefresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPreview();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        BaseWidgetProvider.refreshAll(this);
        rebuildAndRefresh();
    }

    private void loadFonts() {
        try { displayFont = getResources().getFont(R.font.space_grotesk); }
        catch (Throwable t) { displayFont = Typeface.SANS_SERIF; }
        try { monoFont = getResources().getFont(R.font.jetbrains_mono); }
        catch (Throwable t) { monoFont = Typeface.MONOSPACE; }
    }

    private void resolveUiPalette() {
        boolean dark = Prefs.resolveIsDark(this);
        if (dark) {
            uiBg = 0xFF0E1013;
            uiSurface = 0xFF171B22;
            uiBorder = 0xFF2D333D;
            uiPrimary = 0xFFF2F4F7;
            uiSecondary = 0xFF989FA9;
        } else {
            uiBg = 0xFFECEFF4;
            uiSurface = 0xFFF8FAFC;
            uiBorder = 0xFFC8CFD8;
            uiPrimary = 0xFF1A1A1E;
            uiSecondary = 0xFF63686E;
        }
        if (getWindow() != null) {
            getWindow().setStatusBarColor(uiBg);
            getWindow().setNavigationBarColor(uiBg);
            View decor = getWindow().getDecorView();
            int vis = decor.getSystemUiVisibility();
            if (!dark) {
                vis |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vis |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            } else {
                vis &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vis &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            decor.setSystemUiVisibility(vis);
        }
    }

    private void rebuildAndRefresh() {
        userTouchedSpinner = false;
        resolveUiPalette();
        buildUi();
        refreshPreview();
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private GradientDrawable box(int fill, int stroke, float radDp, float strokeDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radDp));
        if (strokeDp > 0) gd.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return gd;
    }

    private TextView mono(String txt, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(bold ? Typeface.create(monoFont, Typeface.BOLD) : monoFont);
        return tv;
    }

    private TextView display(String txt, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(bold ? Typeface.create(displayFont, Typeface.BOLD) : displayFont);
        return tv;
    }

    private Button chip(String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        b.setTypeface(Typeface.create(monoFont, Typeface.BOLD));
        b.setPadding(dp(4), 0, dp(4), 0);
        b.setOnClickListener(listener);
        return b;
    }

    private void styleChip(Button b, boolean active) {
        b.setBackground(box(active ? uiPrimary : uiSurface, active ? uiPrimary : uiBorder, 10, 1));
        b.setTextColor(active ? uiBg : uiSecondary);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(uiBg);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(22), dp(16), dp(28));
        scroll.addView(root);

        // Header
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        View dot = new View(this);
        dot.setBackground(box(COL_RED, 0, 99, 0));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(8), dp(8));
        dLp.rightMargin = dp(10);
        hdr.addView(dot, dLp);

        TextView title = display("AYANA · LUNAR & SOLAR", 20, uiPrimary, true);
        title.setLetterSpacing(0.03f);
        hdr.addView(title);
        root.addView(hdr);

        TextView sub = mono("WIDGET STUDIO · V3.0 · SPACE GROTESK + JETBRAINS MONO", 9.8f, uiSecondary, false);
        sub.setLetterSpacing(0.05f);
        sub.setPadding(0, dp(4), 0, dp(12));
        root.addView(sub);

        // Layout mode chips
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mrLp.bottomMargin = dp(10);

        tabHoriz = chip("2×4 HORIZONTAL", new View.OnClickListener() {
            @Override public void onClick(View v) {
                previewMode = WidgetRenderer.LayoutMode.HORIZONTAL;
                styleAllChips();
                refreshPreview();
            }
        });
        LinearLayout.LayoutParams halfL = new LinearLayout.LayoutParams(0, dp(36), 1f);
        halfL.rightMargin = dp(5);
        modeRow.addView(tabHoriz, halfL);

        tabVert = chip("4×2 VERTICAL", new View.OnClickListener() {
            @Override public void onClick(View v) {
                previewMode = WidgetRenderer.LayoutMode.VERTICAL;
                styleAllChips();
                refreshPreview();
            }
        });
        LinearLayout.LayoutParams halfR = new LinearLayout.LayoutParams(0, dp(36), 1f);
        halfR.leftMargin = dp(5);
        modeRow.addView(tabVert, halfR);
        root.addView(modeRow, mrLp);

        // Preview frame with subtle gradient backdrop so FROST & TRANSPARENT are visibly obvious
        previewBackdrop = new FrameLayout(this);
        previewBackdrop.setPadding(dp(8), dp(8), dp(8), dp(8));
        previewImage = new ImageView(this);
        previewImage.setAdjustViewBounds(true);
        previewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        previewBackdrop.addView(previewImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pbLp.bottomMargin = dp(12);
        root.addView(previewBackdrop, pbLp);

        // Dual Pin Buttons
        LinearLayout pinRow = new LinearLayout(this);
        pinRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prLp.bottomMargin = dp(10);

        Button pinH = chip("+ ADD 2×4 HORIZ", new View.OnClickListener() {
            @Override public void onClick(View v) {
                requestPin(HorizontalWidgetProvider.class, "2×4 Horizontal");
            }
        });
        pinH.setBackground(box(uiPrimary, uiPrimary, 10, 1));
        pinH.setTextColor(uiBg);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, dp(42), 1f);
        p1.rightMargin = dp(5);
        pinRow.addView(pinH, p1);

        Button pinV = chip("+ ADD 4×2 VERT", new View.OnClickListener() {
            @Override public void onClick(View v) {
                requestPin(VerticalWidgetProvider.class, "4×2 Vertical");
            }
        });
        pinV.setBackground(box(uiSurface, uiBorder, 10, 1));
        pinV.setTextColor(uiPrimary);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, dp(42), 1f);
        p2.leftMargin = dp(5);
        pinRow.addView(pinV, p2);
        root.addView(pinRow, prLp);

        // Surface Theme & Appearance Card
        LinearLayout themeCard = makeCard();
        themeCard.addView(mono("SURFACE STYLE", 10, uiSecondary, true));

        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = dp(8);
        srLp.bottomMargin = dp(12);

        styleSolid = chip("SOLID", new View.OnClickListener() {
            @Override public void onClick(View v) { setStyle(Prefs.ThemeStyle.SOLID); }
        });
        styleFrost = chip("FROST", new View.OnClickListener() {
            @Override public void onClick(View v) { setStyle(Prefs.ThemeStyle.FROST); }
        });
        styleClear = chip("TRANSPARENT", new View.OnClickListener() {
            @Override public void onClick(View v) { setStyle(Prefs.ThemeStyle.TRANSPARENT); }
        });
        styleRow.addView(styleSolid, triadLp(0, 4));
        styleRow.addView(styleFrost, triadLp(4, 4));
        styleRow.addView(styleClear, triadLp(4, 0));
        themeCard.addView(styleRow, srLp);

        themeCard.addView(mono("APPEARANCE (FOLLOWS OS)", 10, uiSecondary, true));

        LinearLayout appRow = new LinearLayout(this);
        appRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        arLp.topMargin = dp(8);

        appAuto = chip("AUTO (OS)", new View.OnClickListener() {
            @Override public void onClick(View v) { setAppearance(Prefs.AppearanceMode.AUTO); }
        });
        appLight = chip("LIGHT", new View.OnClickListener() {
            @Override public void onClick(View v) { setAppearance(Prefs.AppearanceMode.LIGHT); }
        });
        appDark = chip("DARK", new View.OnClickListener() {
            @Override public void onClick(View v) { setAppearance(Prefs.AppearanceMode.DARK); }
        });
        appRow.addView(appAuto, triadLp(0, 4));
        appRow.addView(appLight, triadLp(4, 4));
        appRow.addView(appDark, triadLp(4, 0));
        themeCard.addView(appRow, arLp);
        root.addView(themeCard);

        styleAllChips();

        // Ephemeris Summary Card
        LinearLayout sumCard = makeCard();
        infoText = mono("COMPUTING…", 11f, uiPrimary, false);
        infoText.setLineSpacing(dp(4), 1f);
        sumCard.addView(infoText);
        root.addView(sumCard);

        // Location Card
        LinearLayout locCard = makeCard();
        locCard.addView(mono("LOCATION & COORDINATES", 10, uiSecondary, true));
        locationBadge = mono("", 10.5f, uiPrimary, false);
        locationBadge.setPadding(0, dp(4), 0, dp(8));
        locCard.addView(locationBadge);

        Spinner spinner = new Spinner(this);
        ArrayAdapter<AstronomyEngine.City> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, AstronomyEngine.PRESET_CITIES) {
            @Override public View getView(int pos, View cv, ViewGroup parent) {
                TextView tv = (TextView) super.getView(pos, cv, parent);
                tv.setTextColor(uiPrimary);
                tv.setTypeface(monoFont);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                return tv;
            }
            @Override public View getDropDownView(int pos, View cv, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(pos, cv, parent);
                tv.setBackgroundColor(uiSurface);
                tv.setTextColor(uiPrimary);
                tv.setTypeface(monoFont);
                tv.setPadding(dp(14), dp(12), dp(14), dp(12));
                return tv;
            }
        };
        spinner.setAdapter(adapter);
        spinner.setSelection(Prefs.getCityIndex(this));
        spinner.setBackground(box(uiBg, uiBorder, 8, 1));
        spinner.setPadding(dp(10), dp(10), dp(10), dp(10));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (!userTouchedSpinner) { userTouchedSpinner = true; return; }
                Prefs.setCityIndex(MainActivity.this, pos);
                syncCoordInputs();
                BaseWidgetProvider.refreshAll(MainActivity.this);
                refreshPreview();
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        locCard.addView(spinner);

        LinearLayout coordRow = new LinearLayout(this);
        coordRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crLp.topMargin = dp(8);
        latInput = makeCoordField("LAT");
        lonInput = makeCoordField("LON");
        syncCoordInputs();
        LinearLayout.LayoutParams f1 = new LinearLayout.LayoutParams(0, dp(36), 1f);
        f1.rightMargin = dp(5);
        coordRow.addView(latInput, f1);
        LinearLayout.LayoutParams f2 = new LinearLayout.LayoutParams(0, dp(36), 1f);
        f2.rightMargin = dp(5);
        coordRow.addView(lonInput, f2);
        Button setBtn = chip("SET", new View.OnClickListener() {
            @Override public void onClick(View v) { applyCustomCoords(); }
        });
        setBtn.setBackground(box(uiBg, uiBorder, 8, 1));
        setBtn.setTextColor(uiPrimary);
        coordRow.addView(setBtn, new LinearLayout.LayoutParams(dp(58), dp(36)));
        locCard.addView(coordRow, crLp);

        Button gpsBtn = chip("USE DEVICE GPS", new View.OnClickListener() {
            @Override public void onClick(View v) { fetchDeviceLocation(); }
        });
        gpsBtn.setBackground(box(uiBg, uiBorder, 8, 1));
        gpsBtn.setTextColor(uiPrimary);
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36));
        gLp.topMargin = dp(8);
        locCard.addView(gpsBtn, gLp);
        root.addView(locCard);

        // Panchanga & Time Card
        LinearLayout prefCard = makeCard();
        prefCard.addView(mono("PANCHANGA & TIME", 10, uiSecondary, true));
        Switch swSid = makeSwitchRow(prefCard, "Nirayana Panchanga Ayana (Sidereal)", Prefs.isSiderealMode(this));
        swSid.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
                Prefs.setSiderealMode(MainActivity.this, checked);
                BaseWidgetProvider.refreshAll(MainActivity.this);
                refreshPreview();
            }
        });
        Switch sw24 = makeSwitchRow(prefCard, "24-Hour Time Format", Prefs.isUse24h(this));
        sw24.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
                Prefs.setUse24h(MainActivity.this, checked);
                BaseWidgetProvider.refreshAll(MainActivity.this);
                refreshPreview();
            }
        });
        root.addView(prefCard);

        // Date Scrubber
        LinearLayout scrubCard = makeCard();
        LinearLayout sHdr = new LinearLayout(this);
        sHdr.setOrientation(LinearLayout.HORIZONTAL);
        sHdr.setGravity(Gravity.CENTER_VERTICAL);
        sHdr.addView(mono("DATE PREVIEW", 10, uiSecondary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button todayBtn = chip("TODAY", new View.OnClickListener() {
            @Override public void onClick(View v) {
                dayOffset = 0;
                dateScrubber.setProgress(180);
                refreshPreview();
            }
        });
        todayBtn.setBackground(box(uiBg, uiBorder, 6, 1));
        todayBtn.setTextColor(uiPrimary);
        sHdr.addView(todayBtn, new LinearLayout.LayoutParams(dp(64), dp(28)));
        scrubCard.addView(sHdr);

        dateOffsetLabel = mono("LIVE TODAY", 10.5f, uiPrimary, false);
        dateOffsetLabel.setPadding(0, dp(4), 0, dp(4));
        scrubCard.addView(dateOffsetLabel);

        dateScrubber = new SeekBar(this);
        dateScrubber.setMax(360);
        dateScrubber.setProgress(180);
        final android.os.Handler scrubHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable scrubTask = new Runnable() {
            @Override public void run() { refreshPreview(); }
        };
        dateScrubber.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                dayOffset = prog - 180;
                scrubHandler.removeCallbacks(scrubTask);
                scrubHandler.postDelayed(scrubTask, 60L);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {
                scrubHandler.removeCallbacks(scrubTask);
                refreshPreview();
            }
        });
        scrubCard.addView(dateScrubber);
        root.addView(scrubCard);

        setContentView(scroll);
    }

    private LinearLayout.LayoutParams triadLp(float lDp, float rDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), 1f);
        lp.leftMargin = dp(lDp);
        lp.rightMargin = dp(rDp);
        return lp;
    }

    private void setStyle(Prefs.ThemeStyle s) {
        Prefs.setThemeStyle(this, s);
        styleAllChips();
        BaseWidgetProvider.refreshAll(this);
        refreshPreview();
    }

    private void setAppearance(Prefs.AppearanceMode m) {
        Prefs.setAppearanceMode(this, m);
        BaseWidgetProvider.refreshAll(this);
        rebuildAndRefresh();
    }

    private void styleAllChips() {
        styleChip(tabHoriz, previewMode == WidgetRenderer.LayoutMode.HORIZONTAL);
        styleChip(tabVert, previewMode == WidgetRenderer.LayoutMode.VERTICAL);

        Prefs.ThemeStyle st = Prefs.getThemeStyle(this);
        styleChip(styleSolid, st == Prefs.ThemeStyle.SOLID);
        styleChip(styleFrost, st == Prefs.ThemeStyle.FROST);
        styleChip(styleClear, st == Prefs.ThemeStyle.TRANSPARENT);

        Prefs.AppearanceMode ap = Prefs.getAppearanceMode(this);
        styleChip(appAuto, ap == Prefs.AppearanceMode.AUTO);
        styleChip(appLight, ap == Prefs.AppearanceMode.LIGHT);
        styleChip(appDark, ap == Prefs.AppearanceMode.DARK);
    }

    private EditText makeCoordField(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(uiSecondary);
        et.setTextColor(uiPrimary);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        et.setTypeface(monoFont);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        et.setBackground(box(uiBg, uiBorder, 8, 1));
        et.setPadding(dp(10), 0, dp(10), 0);
        return et;
    }

    private void syncCoordInputs() {
        if (latInput != null) latInput.setText(String.format(Locale.US, "%.4f", Prefs.getLat(this)));
        if (lonInput != null) lonInput.setText(String.format(Locale.US, "%.4f", Prefs.getLon(this)));
    }

    private void applyCustomCoords() {
        try {
            double lat = Double.parseDouble(latInput.getText().toString().trim());
            double lon = Double.parseDouble(lonInput.getText().toString().trim());
            if (lat < -89 || lat > 89 || lon < -180 || lon > 180) {
                Toast.makeText(this, "Enter valid Lat (-89..89) and Lon (-180..180)", Toast.LENGTH_SHORT).show();
                return;
            }
            Prefs.setCustomLocation(this, String.format(Locale.US, "Custom %.2f, %.2f", lat, lon), lat, lon);
            BaseWidgetProvider.refreshAll(this);
            refreshPreview();
            Toast.makeText(this, "Coordinates updated", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Invalid coordinate number", Toast.LENGTH_SHORT).show();
        }
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(14));
        card.setBackground(box(uiSurface, uiBorder, 14, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);
        return card;
    }

    private Switch makeSwitchRow(LinearLayout parent, String label, boolean initial) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(2));
        TextView tv = display(label, 13.5f, uiPrimary, false);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(initial);
        row.addView(sw);
        parent.addView(row);
        return sw;
    }

    private void refreshPreview() {
        long previewMillis = System.currentTimeMillis() + dayOffset * 86400000L;
        AstronomyEngine.CelestialSnapshot snap = AstronomyEngine.compute(
                previewMillis,
                Prefs.getLat(this),
                Prefs.getLon(this),
                Prefs.getTimeZone(this),
                Prefs.getLocationName(this),
                Prefs.isUse24h(this),
                Prefs.isSiderealMode(this)
        );

        boolean dark = Prefs.resolveIsDark(this);
        Prefs.ThemeStyle style = Prefs.getThemeStyle(this);

        // Show subtle wallpaper-like gradient behind FROST & TRANSPARENT previews so translucency pops
        if (style == Prefs.ThemeStyle.FROST || style == Prefs.ThemeStyle.TRANSPARENT) {
            GradientDrawable wall = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    dark ? new int[]{0xFF1F2A3A, 0xFF101319, 0xFF2B2130}
                         : new int[]{0xFFBAC7D8, 0xFFD9DEE6, 0xFFC5BECD});
            wall.setCornerRadius(dp(18));
            previewBackdrop.setBackground(wall);
        } else {
            previewBackdrop.setBackground(null);
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int w, h;
        if (previewMode == WidgetRenderer.LayoutMode.HORIZONTAL) {
            w = Math.min(1180, Math.max(960, dm.widthPixels - dp(40)));
            h = Math.round(w * 0.49f);
        } else {
            w = 640;
            h = 1200;
        }
        Bitmap bmp = WidgetRenderer.render(this, snap, previewMode, w, h, dark, style);
        previewImage.setImageBitmap(bmp);

        if (dayOffset == 0) {
            dateOffsetLabel.setText("LIVE TODAY · " + snap.dateLabel);
        } else {
            String sign = dayOffset > 0 ? "+" : "";
            dateOffsetLabel.setText("PREVIEW · " + snap.dateLabel + " (" + sign + dayOffset + "d)");
        }

        locationBadge.setText(String.format(Locale.US, "%s · %.4f°N, %.4f°E · %s",
                snap.locationLabel.toUpperCase(Locale.US), snap.lat, snap.lon, snap.tzShortLabel));

        String modeLabel = snap.usedSiderealMode ? "NIRAYANA" : "TROPICAL";
        infoText.setText(String.format(Locale.US,
                "MOON   %s · %.1f%% (%s)\n"
              + "NEXT   %s %s · RISE %s · SET %s\n"
              + "AYANA  %s (%s) · DEC %+.2f°\n"
              + "SOLAR  SR %s · SS %s · DL %s",
                snap.moonPhaseName.toUpperCase(Locale.US), snap.moonIlluminationPct,
                snap.isWaxing ? "WAXING" : "WANING",
                snap.nextMajorPhaseLabel, snap.nextMajorPhaseText, snap.moonriseText, snap.moonsetText,
                snap.isUttarayana ? "UTTARAYANA" : "DAKSHINAYANA", modeLabel, snap.sunDeclinationDeg,
                snap.sunriseText, snap.sunsetText, snap.daylightText));
    }

    private void requestPin(Class<?> providerClass, String label) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        ComponentName cn = new ComponentName(this, providerClass);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported()) {
            mgr.requestPinAppWidget(cn, null, null);
        } else {
            Toast.makeText(this, "Add via Home Screen → Widgets → Lunar & Solar (" + label + ")",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void fetchDeviceLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
            return;
        }
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            Location best = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (best == null) best = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (best == null) best = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
            if (best != null) {
                Prefs.setCustomLocation(this, "Device GPS", best.getLatitude(), best.getLongitude());
                syncCoordInputs();
                BaseWidgetProvider.refreshAll(this);
                refreshPreview();
                Toast.makeText(this, String.format(Locale.US, "GPS set (%.3f, %.3f)",
                        best.getLatitude(), best.getLongitude()), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "No cached GPS fix. Use city list or SET coordinates.", Toast.LENGTH_LONG).show();
            }
        } catch (SecurityException se) {
            Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOC && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            fetchDeviceLocation();
        }
    }
}
