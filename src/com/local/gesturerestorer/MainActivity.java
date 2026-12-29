package com.local.gesturerestorer;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.StatusBarManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.local.gesturerestorer.core.GestureAction;
import com.local.gesturerestorer.core.GestureHelper;
import com.local.gesturerestorer.core.GesturePrefs;
import com.local.gesturerestorer.core.GestureWaveView;
import com.local.gesturerestorer.core.GlideTheme;
import com.local.gesturerestorer.core.HapticHelper;
import com.local.gesturerestorer.ui.LiquidToggleView;
import com.local.gesturerestorer.ui.PhonePreviewView;
import com.local.gesturerestorer.ui.UiKit;

import java.util.function.Consumer;

public class MainActivity extends Activity {
    private static final String SHELL_GRANT_CMD =
            "pm grant com.local.gesturerestorer android.permission.WRITE_SECURE_SETTINGS";
    private static final String ADB_GRANT_CMD = "adb shell " + SHELL_GRANT_CMD;

    private int activeTab = 0;
    private GlideTheme theme;

    private ScrollView[] tabViews = new ScrollView[3];
    private LinearLayout[] navItems = new LinearLayout[3];
    private ImageView[] navIcons = new ImageView[3];
    private TextView[] navLabels = new TextView[3];

    private View headerDot;
    private TextView headerStatus;

    private LinearLayout masterCard;
    private TextView masterTitle;
    private TextView masterSub;
    private LiquidToggleView masterToggle;
    private PhonePreviewView phonePreview;

    private static final class ActionRow {
        final ImageView icon;
        final TextView value;
        ActionRow(ImageView icon, TextView value) {
            this.icon = icon;
            this.value = value;
        }
    }

    private ActionRow leftQuickRow, leftHoldRow, rightQuickRow, rightHoldRow;
    private ActionRow bottomQuickRow, bottomHoldRow;
    private LinearLayout bottomSingleBox, bottomSplitBox;
    private ActionRow bottomLeftRow, bottomCenterRow, bottomRightRow;

    private LinearLayout[] themeCards;
    private View[] holdColorDots = new View[7];
    private TextView holdColorVal;
    private LinearLayout[] animStyleCards;
    private SeekBar[] sliders = new SeekBar[3];
    private TextView[] sliderValViews = new TextView[3];
    private LiquidToggleView hapToggle;

    private TextView[] barModePills = new TextView[3];
    private LiquidToggleView imeAvoidToggle;
    private LiquidToggleView lockscreenToggle;
    private TextView navBarSub;
    private View svcDot;
    private TextView svcStatus;
    private TextView autoRestoreVal;
    private View permDot;
    private TextView permStatus;
    private View qsDot;
    private TextView qsSub;
    private TextView qsStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        GestureHelper.syncPeriodicJob(this);
        theme = GesturePrefs.getTheme(this);

        if (getIntent() != null) {
            activeTab = Math.max(0, Math.min(2, getIntent().getIntExtra("tab", 0)));
        }

        if (getWindow() != null) {
            getWindow().setStatusBarColor(Color.BLACK);
            getWindow().setNavigationBarColor(Color.BLACK);
        }

        LinearLayout rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.BLACK);

        final LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(UiKit.dp(this, 22), UiKit.dp(this, 18), UiKit.dp(this, 22), UiKit.dp(this, 12));

        TextView headerTitle = new TextView(this);
        headerTitle.setText("Glide");
        headerTitle.setTextSize(28f);
        headerTitle.setTypeface(Typeface.DEFAULT_BOLD);
        headerTitle.setTextColor(Color.parseColor("#FAFAFA"));
        headerTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(headerTitle);

        LinearLayout statusChip = new LinearLayout(this);
        statusChip.setOrientation(LinearLayout.HORIZONTAL);
        statusChip.setGravity(Gravity.CENTER_VERTICAL);
        statusChip.setPadding(UiKit.dp(this, 11), UiKit.dp(this, 6), UiKit.dp(this, 12), UiKit.dp(this, 6));
        statusChip.setBackground(UiKit.makeSurfaceDrawable(this, "#111114", "#24FFFFFF", 99));

        headerDot = new View(this);
        LinearLayout.LayoutParams hdlp = new LinearLayout.LayoutParams(UiKit.dp(this, 7), UiKit.dp(this, 7));
        hdlp.rightMargin = UiKit.dp(this, 7);
        headerDot.setLayoutParams(hdlp);
        statusChip.addView(headerDot);

        headerStatus = new TextView(this);
        headerStatus.setTextSize(12f);
        headerStatus.setTypeface(Typeface.DEFAULT_BOLD);
        statusChip.addView(headerStatus);
        header.addView(statusChip);
        rootLayout.addView(header);

        FrameLayout contentFrame = new FrameLayout(this);
        contentFrame.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        tabViews[0] = buildGesturesTab();
        tabViews[1] = buildThemesTab();
        tabViews[2] = buildSettingsTab();
        for (ScrollView sv : tabViews) contentFrame.addView(sv);
        rootLayout.addView(contentFrame);

        final LinearLayout bottomNavWrap = new LinearLayout(this);
        bottomNavWrap.setOrientation(LinearLayout.VERTICAL);
        bottomNavWrap.setPadding(UiKit.dp(this, 18), UiKit.dp(this, 8), UiKit.dp(this, 18), UiKit.dp(this, 14));
        bottomNavWrap.setBackgroundColor(Color.BLACK);

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setPadding(UiKit.dp(this, 6), UiKit.dp(this, 6), UiKit.dp(this, 6), UiKit.dp(this, 6));
        bottomBar.setBackground(UiKit.makeSurfaceDrawable(this, "#121216", "#22FFFFFF", 24));

        String[] names = new String[]{"Gestures", "Themes", "Settings"};
        int[] icons = new int[]{R.drawable.ic_tab_gestures, R.drawable.ic_tab_themes, R.drawable.ic_tab_settings};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(UiKit.dp(this, 8), UiKit.dp(this, 8), UiKit.dp(this, 8), UiKit.dp(this, 8));
            item.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            ImageView iv = new ImageView(this);
            iv.setImageResource(icons[i]);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(UiKit.dp(this, 20), UiKit.dp(this, 20));
            ivLp.gravity = Gravity.CENTER_HORIZONTAL;
            iv.setLayoutParams(ivLp);
            item.addView(iv);

            TextView tv = new TextView(this);
            tv.setText(names[i]);
            tv.setTextSize(11f);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, UiKit.dp(this, 3), 0, 0);
            LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tvLp.gravity = Gravity.CENTER_HORIZONTAL;
            tv.setLayoutParams(tvLp);
            item.addView(tv);

            UiKit.attachTouchFeedback(item);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HapticHelper.pulse(MainActivity.this, false);
                    selectTab(idx);
                }
            });
            navItems[i] = item;
            navIcons[i] = iv;
            navLabels[i] = tv;
            bottomBar.addView(item);
        }
        bottomNavWrap.addView(bottomBar);
        rootLayout.addView(bottomNavWrap);

        rootLayout.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top = insets.getSystemWindowInsetTop();
                int bot = insets.getSystemWindowInsetBottom();
                header.setPadding(UiKit.dp(MainActivity.this, 22), top + UiKit.dp(MainActivity.this, 14),
                        UiKit.dp(MainActivity.this, 22), UiKit.dp(MainActivity.this, 10));
                bottomNavWrap.setPadding(UiKit.dp(MainActivity.this, 18), UiKit.dp(MainActivity.this, 8),
                        UiKit.dp(MainActivity.this, 18), bot + UiKit.dp(MainActivity.this, 12));
                return insets;
            }
        });

        setContentView(rootLayout);
        selectTab(activeTab);
        applyThemeColors();
        refreshState();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.hasExtra("tab")) {
            selectTab(Math.max(0, Math.min(2, intent.getIntExtra("tab", 0))));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
    }

    private ScrollView buildGesturesTab() {
        ScrollView sv = makeTabScroll();
        LinearLayout col = makeTabColumn();
        sv.addView(col);

        masterCard = new LinearLayout(this);
        masterCard.setOrientation(LinearLayout.HORIZONTAL);
        masterCard.setGravity(Gravity.CENTER_VERTICAL);
        masterCard.setPadding(UiKit.dp(this, 18), UiKit.dp(this, 18), UiKit.dp(this, 18), UiKit.dp(this, 18));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.bottomMargin = UiKit.dp(this, 16);
        masterCard.setLayoutParams(mlp);

        LinearLayout mTxt = new LinearLayout(this);
        mTxt.setOrientation(LinearLayout.VERTICAL);
        mTxt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        masterTitle = new TextView(this);
        masterTitle.setTextSize(17f);
        masterTitle.setTypeface(Typeface.DEFAULT_BOLD);
        masterTitle.setTextColor(Color.parseColor("#FAFAFA"));
        mTxt.addView(masterTitle);

        masterSub = new TextView(this);
        masterSub.setTextSize(12.5f);
        masterSub.setTextColor(Color.parseColor("#71717A"));
        masterSub.setPadding(0, UiKit.dp(this, 2), 0, 0);
        mTxt.addView(masterSub);
        masterCard.addView(mTxt);

        masterToggle = new LiquidToggleView(this);
        masterToggle.setClickable(false);
        masterToggle.setFocusable(false);
        masterCard.addView(masterToggle);

        View.OnClickListener masterClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                HapticHelper.pulse(MainActivity.this, true);
                GestureHelper.Status st = GestureHelper.readStatus(MainActivity.this);
                if (!st.hasPermission) {
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    Toast.makeText(MainActivity.this, "Enable Glide in Accessibility", Toast.LENGTH_LONG).show();
                } else {
                    GestureHelper.toggleAll(MainActivity.this);
                }
                refreshState();
                masterCard.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        refreshState();
                    }
                }, 450L);
            }
        };
        UiKit.attachTouchFeedback(masterCard);
        masterCard.setOnClickListener(masterClick);
        col.addView(masterCard);

        LinearLayout previewCard = UiKit.makeCardContainer(this);
        previewCard.setPadding(UiKit.dp(this, 16), UiKit.dp(this, 16), UiKit.dp(this, 16), UiKit.dp(this, 14));

        TextView pvHint = new TextView(this);
        pvHint.setText("TAP AN EDGE TO CUSTOMIZE");
        pvHint.setTextSize(10.5f);
        pvHint.setTypeface(Typeface.DEFAULT_BOLD);
        pvHint.setLetterSpacing(0.10f);
        pvHint.setTextColor(Color.parseColor("#71717A"));
        pvHint.setGravity(Gravity.CENTER);
        pvHint.setPadding(0, 0, 0, UiKit.dp(this, 10));
        previewCard.addView(pvHint);

        phonePreview = new PhonePreviewView(this);
        phonePreview.setOnEdgeTapListener(new PhonePreviewView.OnEdgeTapListener() {
            @Override
            public void onEdgeTap(GestureWaveView.Edge edge) {
                showEdgeQuickDialog(edge);
            }
        });
        phonePreview.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(this, 186)));
        previewCard.addView(phonePreview);
        col.addView(previewCard);

        UiKit.addSectionHeader(this, col, "EDGE ACTIONS");
        LinearLayout card = UiKit.makeCardContainer(this);

        leftQuickRow = addActionRow(card, "Left Swipe", GesturePrefs.KEY_LEFT_QUICK, GestureAction.BACK);
        UiKit.addDivider(this, card);
        leftHoldRow = addActionRow(card, "Left Hold", GesturePrefs.KEY_LEFT_HOLD, GestureAction.LAST_APP);
        UiKit.addDivider(this, card);
        rightQuickRow = addActionRow(card, "Right Swipe", GesturePrefs.KEY_RIGHT_QUICK, GestureAction.BACK);
        UiKit.addDivider(this, card);
        rightHoldRow = addActionRow(card, "Right Hold", GesturePrefs.KEY_RIGHT_HOLD, GestureAction.LAST_APP);
        UiKit.addDivider(this, card);

        LinearLayout splitRow = new LinearLayout(this);
        splitRow.setOrientation(LinearLayout.HORIZONTAL);
        splitRow.setGravity(Gravity.CENTER_VERTICAL);
        splitRow.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 13), UiKit.dp(this, 14), UiKit.dp(this, 13));
        TextView sLbl = new TextView(this);
        sLbl.setText("3-Zone Bottom Bar");
        sLbl.setTextSize(14f);
        sLbl.setTextColor(Color.parseColor("#E4E4E7"));
        sLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        splitRow.addView(sLbl);

        final LiquidToggleView splitToggle = new LiquidToggleView(this);
        splitToggle.setChecked(GesturePrefs.isBottomSplit3(this), false);
        splitToggle.setClickable(false);
        splitToggle.setFocusable(false);
        splitRow.addView(splitToggle);
        UiKit.attachTouchFeedback(splitRow);
        splitRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                HapticHelper.pulse(MainActivity.this, false);
                boolean next = !GesturePrefs.isBottomSplit3(MainActivity.this);
                GesturePrefs.setBottomSplit3(MainActivity.this, next);
                splitToggle.setChecked(next, true);
                updateBottomVisibility();
                phonePreview.invalidate();
            }
        });
        card.addView(splitRow);

        bottomSingleBox = new LinearLayout(this);
        bottomSingleBox.setOrientation(LinearLayout.VERTICAL);
        UiKit.addDivider(this, bottomSingleBox);
        bottomQuickRow = addActionRow(bottomSingleBox, "Bottom Swipe", GesturePrefs.KEY_BOTTOM_QUICK, GestureAction.HOME);
        UiKit.addDivider(this, bottomSingleBox);
        bottomHoldRow = addActionRow(bottomSingleBox, "Bottom Hold", GesturePrefs.KEY_BOTTOM_HOLD, GestureAction.RECENTS);
        card.addView(bottomSingleBox);

        bottomSplitBox = new LinearLayout(this);
        bottomSplitBox.setOrientation(LinearLayout.VERTICAL);
        UiKit.addDivider(this, bottomSplitBox);
        bottomLeftRow = addActionRow(bottomSplitBox, "Bottom Left", GesturePrefs.KEY_BOTTOM_LEFT, GestureAction.NOTIFICATIONS);
        UiKit.addDivider(this, bottomSplitBox);
        bottomCenterRow = addActionRow(bottomSplitBox, "Bottom Center", GesturePrefs.KEY_BOTTOM_CENTER, GestureAction.HOME);
        UiKit.addDivider(this, bottomSplitBox);
        bottomRightRow = addActionRow(bottomSplitBox, "Bottom Right", GesturePrefs.KEY_BOTTOM_RIGHT, GestureAction.RECENTS);
        card.addView(bottomSplitBox);

        col.addView(card);
        return sv;
    }

    private ScrollView buildThemesTab() {
        ScrollView sv = makeTabScroll();
        LinearLayout col = makeTabColumn();
        sv.addView(col);

        UiKit.addSectionHeader(this, col, "GESTURE THEMES");
        TextView themeHint = new TextView(this);
        themeHint.setText("Styles the swipe animation only — swipe any edge to preview");
        themeHint.setTextSize(12f);
        themeHint.setTextColor(Color.parseColor("#71717A"));
        themeHint.setPadding(UiKit.dp(this, 6), 0, UiKit.dp(this, 6), UiKit.dp(this, 10));
        col.addView(themeHint);

        GlideTheme[] themes = GlideTheme.values();
        themeCards = new LinearLayout[themes.length];

        for (int row = 0; row < 3; row++) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = UiKit.dp(this, 10);
            r.setLayoutParams(rlp);

            for (int c = 0; c < 2; c++) {
                final int idx = row * 2 + c;
                final GlideTheme t = themes[idx];
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 14), UiKit.dp(this, 14), UiKit.dp(this, 14));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (c == 0) clp.rightMargin = UiKit.dp(this, 10);
                card.setLayoutParams(clp);

                View swatch = new View(this);
                GradientDrawable sg = new GradientDrawable();
                sg.setColor(t.accent);
                sg.setCornerRadius(UiKit.dp(this, 10));
                swatch.setBackground(sg);
                LinearLayout.LayoutParams swlp = new LinearLayout.LayoutParams(UiKit.dp(this, 20), UiKit.dp(this, 20));
                swlp.rightMargin = UiKit.dp(this, 10);
                swatch.setLayoutParams(swlp);
                card.addView(swatch);

                TextView nm = new TextView(this);
                nm.setText(t.name);
                nm.setTextSize(13.5f);
                nm.setTypeface(Typeface.DEFAULT_BOLD);
                nm.setTextColor(Color.parseColor("#E4E4E7"));
                card.addView(nm);

                UiKit.attachTouchFeedback(card);
                card.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        HapticHelper.pulse(MainActivity.this, false);
                        theme = t;
                        GesturePrefs.setTheme(MainActivity.this, t);
                        applyThemeColors();
                    }
                });
                themeCards[idx] = card;
                r.addView(card);
            }
            col.addView(r);
        }

        LinearLayout holdHead = new LinearLayout(this);
        holdHead.setOrientation(LinearLayout.HORIZONTAL);
        holdHead.setGravity(Gravity.CENTER_VERTICAL);
        holdHead.setPadding(UiKit.dp(this, 6), UiKit.dp(this, 6), UiKit.dp(this, 6), UiKit.dp(this, 8));
        TextView holdLbl = new TextView(this);
        holdLbl.setText("HOLD COLOR");
        holdLbl.setTextSize(10.5f);
        holdLbl.setTypeface(Typeface.DEFAULT_BOLD);
        holdLbl.setLetterSpacing(0.10f);
        holdLbl.setTextColor(Color.parseColor("#71717A"));
        holdLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        holdHead.addView(holdLbl);
        holdColorVal = new TextView(this);
        holdColorVal.setTextSize(11.5f);
        holdColorVal.setTypeface(Typeface.DEFAULT_BOLD);
        holdColorVal.setTextColor(UiKit.APP_ACCENT);
        holdHead.addView(holdColorVal);
        col.addView(holdHead);

        LinearLayout holdBar = UiKit.makeCardContainer(this);
        holdBar.setOrientation(LinearLayout.HORIZONTAL);
        holdBar.setGravity(Gravity.CENTER_VERTICAL);
        holdBar.setPadding(UiKit.dp(this, 8), UiKit.dp(this, 10), UiKit.dp(this, 8), UiKit.dp(this, 10));
        for (int i = 0; i < 7; i++) {
            final int holdId = (i == 0) ? -1 : GlideTheme.values()[i - 1].id;
            LinearLayout slot = new LinearLayout(this);
            slot.setGravity(Gravity.CENTER);
            slot.setPadding(UiKit.dp(this, 2), UiKit.dp(this, 4), UiKit.dp(this, 2), UiKit.dp(this, 4));
            slot.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            View item;
            if (i == 0) {
                TextView m = new TextView(this);
                m.setText("Match");
                m.setTextSize(10.5f);
                m.setTypeface(Typeface.DEFAULT_BOLD);
                m.setSingleLine(true);
                m.setGravity(Gravity.CENTER);
                m.setPadding(UiKit.dp(this, 5), UiKit.dp(this, 5), UiKit.dp(this, 5), UiKit.dp(this, 5));
                item = m;
            } else {
                View dot = new View(this);
                dot.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(this, 24), UiKit.dp(this, 24)));
                item = dot;
            }
            holdColorDots[i] = item;
            slot.addView(item);

            UiKit.attachTouchFeedback(slot);
            slot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HapticHelper.pulse(MainActivity.this, false);
                    GesturePrefs.setHoldThemeId(MainActivity.this, holdId);
                    applyThemeColors();
                }
            });
            holdBar.addView(slot);
        }
        col.addView(holdBar);

        UiKit.addSectionHeader(this, col, "SWIPE ANIMATION");
        LinearLayout animRow = new LinearLayout(this);
        animRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams arlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        arlp.bottomMargin = UiKit.dp(this, 18);
        animRow.setLayoutParams(arlp);

        String[] styleNames = new String[]{"Fluid Blob", "Minimal Pill", "Edge Glow"};
        animStyleCards = new LinearLayout[3];
        for (int i = 0; i < 3; i++) {
            final int styleIdx = i;
            LinearLayout sc = new LinearLayout(this);
            sc.setOrientation(LinearLayout.VERTICAL);
            sc.setGravity(Gravity.CENTER);
            sc.setPadding(UiKit.dp(this, 10), UiKit.dp(this, 14), UiKit.dp(this, 10), UiKit.dp(this, 14));
            LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 2) sclp.rightMargin = UiKit.dp(this, 8);
            sc.setLayoutParams(sclp);

            TextView sn = new TextView(this);
            sn.setText(styleNames[i]);
            sn.setTextSize(12.5f);
            sn.setTypeface(Typeface.DEFAULT_BOLD);
            sn.setTextColor(Color.parseColor("#E4E4E7"));
            sc.addView(sn);

            UiKit.attachTouchFeedback(sc);
            sc.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HapticHelper.pulse(MainActivity.this, false);
                    GesturePrefs.setAnimStyle(MainActivity.this, styleIdx);
                    applyThemeColors();
                }
            });
            animStyleCards[i] = sc;
            animRow.addView(sc);
        }
        col.addView(animRow);

        LinearLayout sensHead = new LinearLayout(this);
        sensHead.setOrientation(LinearLayout.HORIZONTAL);
        sensHead.setGravity(Gravity.CENTER_VERTICAL);
        sensHead.setPadding(UiKit.dp(this, 6), UiKit.dp(this, 2), UiKit.dp(this, 4), UiKit.dp(this, 8));
        TextView sensLbl = new TextView(this);
        sensLbl.setText("SENSITIVITY & HAPTICS");
        sensLbl.setTextSize(10.5f);
        sensLbl.setTypeface(Typeface.DEFAULT_BOLD);
        sensLbl.setLetterSpacing(0.10f);
        sensLbl.setTextColor(Color.parseColor("#71717A"));
        sensLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        sensHead.addView(sensLbl);

        ImageView resetBtn = new ImageView(this);
        resetBtn.setImageResource(R.drawable.ic_reset);
        resetBtn.setColorFilter(Color.parseColor("#A1A1AA"));
        resetBtn.setPadding(UiKit.dp(this, 7), UiKit.dp(this, 7), UiKit.dp(this, 7), UiKit.dp(this, 7));
        resetBtn.setBackground(UiKit.makeRipple(this,
                UiKit.makeSurfaceDrawable(this, "#131318", "#20FFFFFF", 10), "#22FFFFFF", 10));
        resetBtn.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(this, 30), UiKit.dp(this, 30)));
        UiKit.attachTouchFeedback(resetBtn);
        resetBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                GesturePrefs.resetSensitivityDefaults(MainActivity.this);
                sliders[0].setProgress(12 - 6);
                sliders[1].setProgress(24 - 18);
                sliders[2].setProgress(260 - 150);
                hapToggle.setChecked(true, true);
                HapticHelper.pulse(MainActivity.this, true);
                Toast.makeText(MainActivity.this, "Sensitivity reset to defaults", Toast.LENGTH_SHORT).show();
            }
        });
        sensHead.addView(resetBtn);
        col.addView(sensHead);

        LinearLayout tuneCard = UiKit.makeCardContainer(this);
        tuneCard.setPadding(UiKit.dp(this, 16), UiKit.dp(this, 14), UiKit.dp(this, 16), UiKit.dp(this, 14));

        addSlider(tuneCard, 0, "Edge Width", 6, 24, GesturePrefs.getSideWidthDp(this), "dp",
                new SliderSaver() {
                    @Override public void save(int v) { GesturePrefs.setSideWidthDp(MainActivity.this, v); }
                });
        addSlider(tuneCard, 1, "Swipe Distance", 18, 48, GesturePrefs.getThresholdDp(this), "dp",
                new SliderSaver() {
                    @Override public void save(int v) { GesturePrefs.setThresholdDp(MainActivity.this, v); }
                });
        addSlider(tuneCard, 2, "Hold Delay", 150, 500, GesturePrefs.getHoldMs(this), "ms",
                new SliderSaver() {
                    @Override public void save(int v) { GesturePrefs.setHoldMs(MainActivity.this, v); }
                });

        LinearLayout hapRow = new LinearLayout(this);
        hapRow.setOrientation(LinearLayout.HORIZONTAL);
        hapRow.setGravity(Gravity.CENTER_VERTICAL);
        hapRow.setPadding(0, UiKit.dp(this, 4), 0, UiKit.dp(this, 2));
        TextView hapLbl = new TextView(this);
        hapLbl.setText("Haptic Feedback");
        hapLbl.setTextSize(14f);
        hapLbl.setTextColor(Color.parseColor("#E4E4E7"));
        hapLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hapRow.addView(hapLbl);

        hapToggle = new LiquidToggleView(this);
        hapToggle.setChecked(GesturePrefs.isHapticEnabled(this), false);
        hapToggle.setClickable(false);
        hapToggle.setFocusable(false);
        hapRow.addView(hapToggle);
        UiKit.attachTouchFeedback(hapRow);
        hapRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean next = !GesturePrefs.isHapticEnabled(MainActivity.this);
                GesturePrefs.setHapticEnabled(MainActivity.this, next);
                hapToggle.setChecked(next, true);
                if (next) HapticHelper.pulse(MainActivity.this, true);
            }
        });
        tuneCard.addView(hapRow);
        col.addView(tuneCard);

        return sv;
    }

    private ScrollView buildSettingsTab() {
        ScrollView sv = makeTabScroll();
        LinearLayout col = makeTabColumn();
        sv.addView(col);

        UiKit.addSectionHeader(this, col, "SYSTEM & OVERRIDES");
        LinearLayout sysCard = UiKit.makeCardContainer(this);

        LinearLayout navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.VERTICAL);
        navWrap.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 13), UiKit.dp(this, 14), UiKit.dp(this, 13));

        TextView nT = new TextView(this);
        nT.setText("System Navigation Bar");
        nT.setTextSize(14f);
        nT.setTextColor(Color.parseColor("#E4E4E7"));
        navWrap.addView(nT);

        navBarSub = new TextView(this);
        navBarSub.setTextSize(11.5f);
        navBarSub.setTextColor(Color.parseColor("#71717A"));
        navBarSub.setPadding(0, UiKit.dp(this, 2), 0, UiKit.dp(this, 10));
        navWrap.addView(navBarSub);

        LinearLayout segRow = new LinearLayout(this);
        segRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] barNames = new String[]{"Buttons", "Gesture Line", "Hidden"};
        for (int i = 0; i < 3; i++) {
            final int barMode = i;
            TextView pill = new TextView(this);
            pill.setText(barNames[i]);
            pill.setTextSize(12f);
            pill.setTypeface(Typeface.DEFAULT_BOLD);
            pill.setSingleLine(true);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(UiKit.dp(this, 6), UiKit.dp(this, 9), UiKit.dp(this, 6), UiKit.dp(this, 9));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 2) plp.rightMargin = UiKit.dp(this, 7);
            pill.setLayoutParams(plp);
            UiKit.attachTouchFeedback(pill);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HapticHelper.pulse(MainActivity.this, false);
                    if (!GestureHelper.hasWriteSecureSettings(MainActivity.this)) {
                        showAdbGuideDialog();
                    } else {
                        GestureHelper.applyNavBarStyle(MainActivity.this, barMode);
                        refreshState();
                    }
                }
            });
            barModePills[i] = pill;
            segRow.addView(pill);
        }
        navWrap.addView(segRow);
        sysCard.addView(navWrap);
        UiKit.addDivider(this, sysCard);

        svcDot = new View(this);
        svcStatus = addStatusRow(sysCard, svcDot, "Accessibility Service", "Tap to re-sync · Hold to open Settings",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        HapticHelper.pulse(MainActivity.this, false);
                        if (GestureHelper.hasWriteSecureSettings(MainActivity.this)) {
                            GestureHelper.applyIfNeeded(MainActivity.this, "settings");
                            refreshState();
                            masterCard.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    refreshState();
                                }
                            }, 450L);
                        } else {
                            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                        }
                    }
                },
                new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                        return true;
                    }
                });
        UiKit.addDivider(this, sysCard);

        LinearLayout arRow = new LinearLayout(this);
        arRow.setOrientation(LinearLayout.HORIZONTAL);
        arRow.setGravity(Gravity.CENTER_VERTICAL);
        arRow.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 13), UiKit.dp(this, 14), UiKit.dp(this, 13));
        GradientDrawable empty = new GradientDrawable();
        empty.setColor(Color.TRANSPARENT);
        empty.setCornerRadius(UiKit.dp(this, 12));
        arRow.setBackground(UiKit.makeRipple(this, empty, "#18FFFFFF", 12));

        LinearLayout arCol = new LinearLayout(this);
        arCol.setOrientation(LinearLayout.VERTICAL);
        arCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView arT = new TextView(this);
        arT.setText("Auto-Restore Schedule");
        arT.setTextSize(14f);
        arT.setTextColor(Color.parseColor("#E4E4E7"));
        arCol.addView(arT);
        TextView arS = new TextView(this);
        arS.setText("Re-applies gestures if OS resets them");
        arS.setTextSize(11.5f);
        arS.setTextColor(Color.parseColor("#71717A"));
        arCol.addView(arS);
        arRow.addView(arCol);

        autoRestoreVal = new TextView(this);
        autoRestoreVal.setTextSize(13f);
        autoRestoreVal.setTypeface(Typeface.DEFAULT_BOLD);
        arRow.addView(autoRestoreVal);

        UiKit.attachTouchFeedback(arRow);
        arRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                HapticHelper.pulse(MainActivity.this, false);
                showAutoRestorePicker();
            }
        });
        sysCard.addView(arRow);
        UiKit.addDivider(this, sysCard);

        LinearLayout imeRow = new LinearLayout(this);
        imeRow.setOrientation(LinearLayout.HORIZONTAL);
        imeRow.setGravity(Gravity.CENTER_VERTICAL);
        imeRow.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 13), UiKit.dp(this, 14), UiKit.dp(this, 13));
        imeRow.setBackground(UiKit.makeRipple(this, empty.getConstantState().newDrawable().mutate(), "#18FFFFFF", 12));
        LinearLayout imeCol = new LinearLayout(this);
        imeCol.setOrientation(LinearLayout.VERTICAL);
        imeCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView imeT = new TextView(this);
        imeT.setText("Avoid Keyboard Edges");
        imeT.setTextSize(14f);
        imeT.setTextColor(Color.parseColor("#E4E4E7"));
        imeCol.addView(imeT);
        TextView imeS = new TextView(this);
        imeS.setText("Move side edges above keyboard while typing");
        imeS.setTextSize(11.5f);
        imeS.setTextColor(Color.parseColor("#71717A"));
        imeCol.addView(imeS);
        imeRow.addView(imeCol);

        imeAvoidToggle = new LiquidToggleView(this);
        imeAvoidToggle.setClickable(false);
        imeAvoidToggle.setFocusable(false);
        imeRow.addView(imeAvoidToggle);
        UiKit.attachTouchFeedback(imeRow);
        imeRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                HapticHelper.pulse(MainActivity.this, false);
                boolean next = !GesturePrefs.isImeAvoidEnabled(MainActivity.this);
                GesturePrefs.setImeAvoidEnabled(MainActivity.this, next);
                imeAvoidToggle.setChecked(next, true);
            }
        });
        sysCard.addView(imeRow);
        UiKit.addDivider(this, sysCard);

        LinearLayout lockRow = new LinearLayout(this);
        lockRow.setOrientation(LinearLayout.HORIZONTAL);
        lockRow.setGravity(Gravity.CENTER_VERTICAL);
        lockRow.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 13), UiKit.dp(this, 14), UiKit.dp(this, 13));
        lockRow.setBackground(UiKit.makeRipple(this, empty.getConstantState().newDrawable().mutate(), "#18FFFFFF", 12));
        LinearLayout lockCol = new LinearLayout(this);
        lockCol.setOrientation(LinearLayout.VERTICAL);
        lockCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView lockT = new TextView(this);
        lockT.setText("Lock Screen Back & Home");
        lockT.setTextSize(14f);
        lockT.setTextColor(Color.parseColor("#E4E4E7"));
        lockCol.addView(lockT);
        TextView lockS = new TextView(this);
        lockS.setText("Allow Back & Home in lock-screen apps (Camera, etc.)");
        lockS.setTextSize(11.5f);
        lockS.setTextColor(Color.parseColor("#71717A"));
        lockCol.addView(lockS);
        lockRow.addView(lockCol);

        lockscreenToggle = new LiquidToggleView(this);
        lockscreenToggle.setClickable(false);
        lockscreenToggle.setFocusable(false);
        lockRow.addView(lockscreenToggle);
        UiKit.attachTouchFeedback(lockRow);
        lockRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                HapticHelper.pulse(MainActivity.this, false);
                boolean next = !GesturePrefs.isLockscreenGesturesEnabled(MainActivity.this);
                GesturePrefs.setLockscreenGesturesEnabled(MainActivity.this, next);
                lockscreenToggle.setChecked(next, true);
            }
        });
        sysCard.addView(lockRow);
        col.addView(sysCard);

        UiKit.addSectionHeader(this, col, "TOOLS & OPTIONAL SETUP");
        LinearLayout extraCard = UiKit.makeCardContainer(this);

        permDot = new View(this);
        permStatus = addStatusRow(extraCard, permDot, "Nav Bar Permission (One-Time)", "Required only to hide bottom bar & auto-restore",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        HapticHelper.pulse(MainActivity.this, false);
                        showAdbGuideDialog();
                    }
                }, null);
        UiKit.addDivider(this, extraCard);

        qsDot = new View(this);
        LinearLayout qsRow = new LinearLayout(this);
        qsRow.setOrientation(LinearLayout.HORIZONTAL);
        qsRow.setGravity(Gravity.CENTER_VERTICAL);
        qsRow.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 13), UiKit.dp(this, 14), UiKit.dp(this, 13));
        qsRow.setBackground(UiKit.makeRipple(this, empty.getConstantState().newDrawable().mutate(), "#18FFFFFF", 12));

        LinearLayout.LayoutParams qdlp = new LinearLayout.LayoutParams(UiKit.dp(this, 8), UiKit.dp(this, 8));
        qdlp.rightMargin = UiKit.dp(this, 12);
        qsDot.setLayoutParams(qdlp);
        qsRow.addView(qsDot);

        LinearLayout qsCol = new LinearLayout(this);
        qsCol.setOrientation(LinearLayout.VERTICAL);
        qsCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView qsT = new TextView(this);
        qsT.setText("Quick Settings Tile");
        qsT.setTextSize(14f);
        qsT.setTextColor(Color.parseColor("#E4E4E7"));
        qsCol.addView(qsT);
        qsSub = new TextView(this);
        qsSub.setTextSize(11.5f);
        qsSub.setTextColor(Color.parseColor("#71717A"));
        qsCol.addView(qsSub);
        qsRow.addView(qsCol);

        qsStatus = new TextView(this);
        qsStatus.setTextSize(13f);
        qsStatus.setTypeface(Typeface.DEFAULT_BOLD);
        qsRow.addView(qsStatus);

        UiKit.attachTouchFeedback(qsRow);
        qsRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                HapticHelper.pulse(MainActivity.this, false);
                if (GestureHelper.isQsTileAdded(MainActivity.this)) {
                    Toast.makeText(MainActivity.this,
                            "Already in Control Center (Edit Quick Settings to remove)",
                            Toast.LENGTH_SHORT).show();
                } else {
                    requestPinQsTile();
                }
            }
        });
        extraCard.addView(qsRow);
        col.addView(extraCard);

        return sv;
    }

    private void selectTab(int idx) {
        activeTab = idx;
        for (int i = 0; i < 3; i++) {
            tabViews[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
        }
        applyThemeColors();
    }

    private void applyThemeColors() {
        for (int i = 0; i < 3; i++) {
            boolean sel = (i == activeTab);
            navItems[i].setBackground(sel ? UiKit.makeSurfaceDrawable(this, "#1D1D22", "#26FFFFFF", 18) : null);
            navIcons[i].setColorFilter(sel ? UiKit.APP_ACCENT : Color.parseColor("#71717A"));
            navLabels[i].setTextColor(sel ? UiKit.APP_ACCENT : Color.parseColor("#71717A"));
        }

        GlideTheme[] themes = GlideTheme.values();
        if (themeCards != null) {
            for (int i = 0; i < themeCards.length; i++) {
                boolean sel = (themes[i] == theme);
                String stroke = sel ? String.format("#%06X", (0xFFFFFF & themes[i].accent)) : "#1CFFFFFF";
                String fill = sel ? "#19191F" : "#0F0F12";
                themeCards[i].setBackground(UiKit.makeRipple(this, UiKit.makeSurfaceDrawable(this, fill, stroke, 16), "#18FFFFFF", 16));
            }
        }

        int holdId = GesturePrefs.getHoldThemeId(this);
        if (holdColorVal != null) {
            holdColorVal.setText(holdId < 0 ? "Match Swipe" : GlideTheme.fromId(holdId).name);
        }
        if (holdColorDots[0] instanceof TextView) {
            boolean sel = (holdId < 0);
            TextView m = (TextView) holdColorDots[0];
            m.setTextColor(sel ? Color.BLACK : Color.parseColor("#A1A1AA"));
            m.setBackground(UiKit.makeSurfaceDrawable(this, sel ? "#E4E4E7" : "#18181D", sel ? "#FFFFFF" : "#26FFFFFF", 10));
        }
        for (int i = 1; i < 7; i++) {
            if (holdColorDots[i] != null) {
                GlideTheme gt = themes[i - 1];
                boolean sel = (holdId == gt.id);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(gt.accent);
                gd.setStroke(UiKit.dp(this, sel ? 3 : 1), sel ? Color.WHITE : Color.parseColor("#33FFFFFF"));
                holdColorDots[i].setBackground(gd);
                holdColorDots[i].setScaleX(sel ? 1.15f : 0.92f);
                holdColorDots[i].setScaleY(sel ? 1.15f : 0.92f);
            }
        }

        int curAnim = GesturePrefs.getAnimStyle(this);
        if (animStyleCards != null) {
            for (int i = 0; i < animStyleCards.length; i++) {
                boolean sel = (i == curAnim);
                String stroke = sel ? "#55FFFFFF" : "#1CFFFFFF";
                String fill = sel ? "#19191F" : "#0F0F12";
                animStyleCards[i].setBackground(UiKit.makeRipple(this, UiKit.makeSurfaceDrawable(this, fill, stroke, 14), "#18FFFFFF", 14));
            }
        }

        for (int i = 0; i < sliders.length; i++) {
            if (sliders[i] != null) {
                sliders[i].setProgressTintList(ColorStateList.valueOf(UiKit.APP_ACCENT));
                sliders[i].setThumbTintList(ColorStateList.valueOf(Color.parseColor("#FAFAFA")));
            }
            if (sliderValViews[i] != null) sliderValViews[i].setTextColor(UiKit.APP_ACCENT);
        }

        ActionRow[] rows = new ActionRow[]{
                leftQuickRow, leftHoldRow, rightQuickRow, rightHoldRow,
                bottomQuickRow, bottomHoldRow, bottomLeftRow, bottomCenterRow, bottomRightRow
        };
        for (ActionRow r : rows) {
            if (r != null) {
                r.value.setTextColor(UiKit.APP_ACCENT);
                r.icon.setColorFilter(Color.parseColor("#A1A1AA"));
            }
        }
        if (autoRestoreVal != null) autoRestoreVal.setTextColor(UiKit.APP_ACCENT);
        if (phonePreview != null) phonePreview.invalidate();
    }

    private void updateBottomVisibility() {
        boolean split = GesturePrefs.isBottomSplit3(this);
        bottomSingleBox.setVisibility(split ? View.GONE : View.VISIBLE);
        bottomSplitBox.setVisibility(split ? View.VISIBLE : View.GONE);
    }

    private void refreshState() {
        GestureHelper.Status st = GestureHelper.readStatus(this);
        boolean active = st.gesturesRunning();
        boolean crashed = st.serviceInA11y && st.a11yEnabled == 1 && !st.serviceRunning;

        UiKit.setDot(this, headerDot, active);
        headerStatus.setText(active ? "Active" : (crashed ? "Paused" : "Off"));
        headerStatus.setTextColor(Color.parseColor(active ? "#4ADE80" : (crashed ? "#FBBF24" : "#A1A1AA")));

        String cardBorder = active ? "#3822C55E" : (crashed ? "#38FBBF24" : "#1EFFFFFF");
        masterCard.setBackground(UiKit.makeRipple(this, UiKit.makeSurfaceDrawable(this, "#101014", cardBorder, 20), "#1AFFFFFF", 20));
        masterTitle.setText(active ? "Gestures Enabled" : (crashed ? "Service Paused" : "Gestures Off"));
        masterSub.setText(active ? "120Hz edge engine running" : (crashed ? "Tap switch to restart gestures" : "Tap switch to activate"));
        masterToggle.setChecked(active, true);

        int barStyle = st.activeBarStyle();
        if (barStyle == GesturePrefs.BAR_BUTTONS) {
            navBarSub.setText("HyperOS / MIUI · Showing 3-button bar");
        } else if (barStyle == GesturePrefs.BAR_LINE) {
            navBarSub.setText("HyperOS / MIUI · Showing gesture line");
        } else {
            navBarSub.setText("HyperOS / MIUI · System bar completely hidden");
        }
        for (int i = 0; i < 3; i++) {
            boolean sel = (i == barStyle);
            barModePills[i].setTextColor(Color.parseColor(sel ? "#FAFAFA" : "#71717A"));
            barModePills[i].setBackground(UiKit.makeRipple(this,
                    UiKit.makeSurfaceDrawable(this, sel ? "#22222A" : "#0B0B0E", sel ? "#55FFFFFF" : "#18FFFFFF", 11),
                    "#18FFFFFF", 11));
        }

        UiKit.setDot(this, svcDot, active);
        svcStatus.setText(active ? "Running" : (crashed ? "Paused · Fix" : "Off"));
        svcStatus.setTextColor(Color.parseColor(active ? "#4ADE80" : (crashed ? "#FBBF24" : "#F87171")));

        UiKit.setDot(this, permDot, st.hasPermission);
        permStatus.setText(st.hasPermission ? "Granted" : "Setup  ›");
        permStatus.setTextColor(Color.parseColor(st.hasPermission ? "#4ADE80" : "#A1A1AA"));

        UiKit.setDot(this, qsDot, st.tileAdded);
        qsSub.setText(st.tileAdded ? "In Control Center (Edit tiles to remove)" : "Pin 1-tap toggle to Control Center");
        qsStatus.setText(st.tileAdded ? "Added" : "Add  ›");
        qsStatus.setTextColor(Color.parseColor(st.tileAdded ? "#4ADE80" : "#A1A1AA"));

        autoRestoreVal.setText(GesturePrefs.autoRestoreLabel(GesturePrefs.getAutoRestoreMode(this)) + "  ▾");
        if (imeAvoidToggle != null) imeAvoidToggle.setChecked(GesturePrefs.isImeAvoidEnabled(this), false);
        if (lockscreenToggle != null) lockscreenToggle.setChecked(GesturePrefs.isLockscreenGesturesEnabled(this), false);

        updateBottomVisibility();
        bindActionRow(leftQuickRow, GesturePrefs.KEY_LEFT_QUICK, GestureAction.BACK);
        bindActionRow(leftHoldRow, GesturePrefs.KEY_LEFT_HOLD, GestureAction.LAST_APP);
        bindActionRow(rightQuickRow, GesturePrefs.KEY_RIGHT_QUICK, GestureAction.BACK);
        bindActionRow(rightHoldRow, GesturePrefs.KEY_RIGHT_HOLD, GestureAction.LAST_APP);
        bindActionRow(bottomQuickRow, GesturePrefs.KEY_BOTTOM_QUICK, GestureAction.HOME);
        bindActionRow(bottomHoldRow, GesturePrefs.KEY_BOTTOM_HOLD, GestureAction.RECENTS);
        bindActionRow(bottomLeftRow, GesturePrefs.KEY_BOTTOM_LEFT, GestureAction.NOTIFICATIONS);
        bindActionRow(bottomCenterRow, GesturePrefs.KEY_BOTTOM_CENTER, GestureAction.HOME);
        bindActionRow(bottomRightRow, GesturePrefs.KEY_BOTTOM_RIGHT, GestureAction.RECENTS);
        phonePreview.invalidate();
    }

    private void bindActionRow(ActionRow row, String key, GestureAction def) {
        if (row == null) return;
        GestureAction act = GesturePrefs.getAction(this, key, def);
        row.icon.setImageResource(act.iconRes);
        row.value.setText(act.label + "  ›");
    }

    private void showEdgeQuickDialog(GestureWaveView.Edge edge) {
        HapticHelper.pulse(this, false);
        if (edge == GestureWaveView.Edge.LEFT) {
            showActionPicker("Left Edge · Swipe", GesturePrefs.KEY_LEFT_QUICK, GestureAction.BACK, leftQuickRow);
        } else if (edge == GestureWaveView.Edge.RIGHT) {
            showActionPicker("Right Edge · Swipe", GesturePrefs.KEY_RIGHT_QUICK, GestureAction.BACK, rightQuickRow);
        } else {
            showActionPicker("Bottom Edge · Swipe Up", GesturePrefs.KEY_BOTTOM_QUICK, GestureAction.HOME, bottomQuickRow);
        }
    }

    private void showAutoRestorePicker() {
        int cur = GesturePrefs.getAutoRestoreMode(this);
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Auto-Restore Schedule")
                .setSingleChoiceItems(GesturePrefs.autoRestoreLabels(), cur, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        GesturePrefs.setAutoRestoreMode(MainActivity.this, which);
                        GestureHelper.syncPeriodicJob(MainActivity.this);
                        autoRestoreVal.setText(GesturePrefs.autoRestoreLabel(which) + "  ▾");
                        dialog.dismiss();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAdbGuideDialog() {
        boolean granted = GestureHelper.hasWriteSecureSettings(this);
        String msg = granted
                ? "Permission is already granted.\n\nGlide can switch your System Navigation Bar (Buttons / Gesture Line / Hidden) and restore after reboots."
                : "Edge swipe gestures work right away without this.\n\nGrant WRITE_SECURE_SETTINGS once only if you want Glide to switch/hide the bottom bar and restore after reboots:\n\n"
                        + "1) On Phone Only (no PC):\n"
                        + "Install Shizuku + aShell (or LADB), turn on Wireless Debugging, then paste the Shell command:\n"
                        + SHELL_GRANT_CMD + "\n\n"
                        + "2) Or on PC via USB:\n"
                        + ADB_GRANT_CMD;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Nav Bar Permission (Optional)")
                .setMessage(msg)
                .setPositiveButton("Copy PC Cmd", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        copyText("adb_grant", ADB_GRANT_CMD, "Copied PC ADB command");
                    }
                })
                .setNeutralButton("Copy Shizuku Cmd", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        copyText("shell_grant", SHELL_GRANT_CMD, "Copied Shizuku command");
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void copyText(String label, String text, String toastMsg) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();
        }
    }

    private void requestPinQsTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            StatusBarManager sbm = getSystemService(StatusBarManager.class);
            if (sbm != null) {
                sbm.requestAddTileService(
                        new ComponentName(this, GestureTileService.class),
                        getString(R.string.tile_label),
                        Icon.createWithResource(this, R.drawable.ic_gesture),
                        getMainExecutor(),
                        new Consumer<Integer>() {
                            @Override
                            public void accept(Integer result) {
                                if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                                    GesturePrefs.setTileAdded(MainActivity.this, true);
                                    Toast.makeText(MainActivity.this, "Quick Settings tile added", Toast.LENGTH_SHORT).show();
                                } else if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                                    GesturePrefs.setTileAdded(MainActivity.this, true);
                                    Toast.makeText(MainActivity.this, "Already in Quick Settings", Toast.LENGTH_SHORT).show();
                                }
                                refreshState();
                            }
                        });
                return;
            }
        }
        Toast.makeText(this, "Edit Control Center -> add Glide", Toast.LENGTH_LONG).show();
    }

    private ScrollView makeTabScroll() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        return sv;
    }

    private LinearLayout makeTabColumn() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(UiKit.dp(this, 18), UiKit.dp(this, 6), UiKit.dp(this, 18), UiKit.dp(this, 14));
        return col;
    }

    private ActionRow addActionRow(LinearLayout parent, final String label, final String key, final GestureAction def) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 14), UiKit.dp(this, 14), UiKit.dp(this, 14));
        GradientDrawable empty = new GradientDrawable();
        empty.setColor(Color.TRANSPARENT);
        empty.setCornerRadius(UiKit.dp(this, 12));
        row.setBackground(UiKit.makeRipple(this, empty, "#16FFFFFF", 12));

        TextView k = new TextView(this);
        k.setText(label);
        k.setTextSize(14f);
        k.setTextColor(Color.parseColor("#E4E4E7"));
        k.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(k);

        ImageView ic = new ImageView(this);
        LinearLayout.LayoutParams iclp = new LinearLayout.LayoutParams(UiKit.dp(this, 16), UiKit.dp(this, 16));
        iclp.rightMargin = UiKit.dp(this, 7);
        ic.setLayoutParams(iclp);
        row.addView(ic);

        final TextView v = new TextView(this);
        v.setTextSize(13.5f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(v);

        final ActionRow holder = new ActionRow(ic, v);
        UiKit.attachTouchFeedback(row);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                HapticHelper.pulse(MainActivity.this, false);
                showActionPicker(label, key, def, holder);
            }
        });
        parent.addView(row);
        return holder;
    }

    private void showActionPicker(String title, final String key, final GestureAction def, final ActionRow target) {
        final GestureAction[] actions = GestureAction.values();
        final GestureAction cur = GesturePrefs.getAction(this, key, def);

        BaseAdapter adapter = new BaseAdapter() {
            @Override public int getCount() { return actions.length; }
            @Override public Object getItem(int position) { return actions[position]; }
            @Override public long getItemId(int position) { return position; }
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                GestureAction item = actions[position];
                boolean selected = (item == cur);

                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(UiKit.dp(MainActivity.this, 20), UiKit.dp(MainActivity.this, 13),
                        UiKit.dp(MainActivity.this, 20), UiKit.dp(MainActivity.this, 13));

                ImageView iv = new ImageView(MainActivity.this);
                iv.setImageResource(item.iconRes);
                iv.setColorFilter(selected ? UiKit.APP_ACCENT : Color.parseColor("#8A8A94"));
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(UiKit.dp(MainActivity.this, 20), UiKit.dp(MainActivity.this, 20));
                ilp.rightMargin = UiKit.dp(MainActivity.this, 14);
                iv.setLayoutParams(ilp);
                row.addView(iv);

                TextView tv = new TextView(MainActivity.this);
                tv.setText(item.label);
                tv.setTextSize(15f);
                tv.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                tv.setTextColor(Color.parseColor(selected ? "#FAFAFA" : "#D4D4D8"));
                tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(tv);

                if (selected) {
                    View dot = new View(MainActivity.this);
                    GradientDrawable gd = new GradientDrawable();
                    gd.setShape(GradientDrawable.OVAL);
                    gd.setColor(UiKit.APP_ACCENT);
                    dot.setBackground(gd);
                    dot.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(MainActivity.this, 8), UiKit.dp(MainActivity.this, 8)));
                    row.addView(dot);
                }
                return row;
            }
        };

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setAdapter(adapter, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        GestureAction chosen = actions[which];
                        GesturePrefs.setAction(MainActivity.this, key, chosen);
                        if (target != null) {
                            target.icon.setImageResource(chosen.iconRes);
                            target.value.setText(chosen.label + "  ›");
                        }
                        if (phonePreview != null) phonePreview.invalidate();
                        dialog.dismiss();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private TextView addStatusRow(
            LinearLayout parent, View dot, String label, String sub,
            View.OnClickListener click, View.OnLongClickListener longClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 13), UiKit.dp(this, 14), UiKit.dp(this, 13));
        GradientDrawable empty = new GradientDrawable();
        empty.setColor(Color.TRANSPARENT);
        empty.setCornerRadius(UiKit.dp(this, 12));
        row.setBackground(UiKit.makeRipple(this, empty, "#16FFFFFF", 12));

        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(UiKit.dp(this, 8), UiKit.dp(this, 8));
        dlp.rightMargin = UiKit.dp(this, 12);
        dot.setLayoutParams(dlp);
        row.addView(dot);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(14f);
        t.setTextColor(Color.parseColor("#E4E4E7"));
        col.addView(t);
        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextSize(11.5f);
        s.setTextColor(Color.parseColor("#71717A"));
        col.addView(s);
        row.addView(col);

        TextView status = new TextView(this);
        status.setTextSize(13f);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(status);

        UiKit.attachTouchFeedback(row);
        row.setOnClickListener(click);
        if (longClick != null) row.setOnLongClickListener(longClick);
        parent.addView(row);
        return status;
    }

    private interface SliderSaver {
        void save(int value);
    }

    private void addSlider(
            LinearLayout parent, int slot, String title, final int min, int max,
            int initial, final String unit, final SliderSaver saver) {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setPadding(0, UiKit.dp(this, 2), 0, UiKit.dp(this, 2));

        TextView lbl = new TextView(this);
        lbl.setText(title);
        lbl.setTextSize(14f);
        lbl.setTextColor(Color.parseColor("#E4E4E7"));
        lbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(lbl);

        final TextView val = new TextView(this);
        val.setText(initial + unit);
        val.setTextSize(13f);
        val.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(val);
        parent.addView(top);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, initial - min));
        sb.setPadding(0, UiKit.dp(this, 2), 0, UiKit.dp(this, 12));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int v = min + progress;
                val.setText(v + unit);
                if (fromUser) saver.save(v);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        sliders[slot] = sb;
        sliderValViews[slot] = val;
        parent.addView(sb);
    }
}
