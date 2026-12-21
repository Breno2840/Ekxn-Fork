package eu.siacs.conversations.ui.fragment.settings;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.util.TypedValue;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import eu.siacs.conversations.BuildConfig;
import eu.siacs.conversations.R;
import eu.siacs.conversations.ui.AboutActivity;
import eu.siacs.conversations.utils.AccountUtils;

public class MainSettingsFragment extends Fragment {

    private int colorOnSurface;
    private int colorOnSurfaceVariant;
    private int colorPrimary;
    private int colorSurface;
    private int colorOutline;

    public MainSettingsFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull android.view.LayoutInflater inflater,
            @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        final var context = requireContext();
        colorOnSurface = MaterialColors.getColor(requireViewContext(), com.google.android.material.R.attr.colorOnSurface, 0xff202124);
        colorOnSurfaceVariant = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurfaceVariant, 0xff666666);
        colorPrimary = MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, 0xff52796f);
        colorSurface = MaterialColors.getColor(context, com.google.android.material.R.attr.colorSurfaceContainerLow, 0xfff4f5f2);
        colorOutline = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOutlineVariant, 0xffdddddd);

        final ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(20), dp(12), dp(20), dp(28));
        scroll.setBackgroundColor(MaterialColors.getColor(context, com.google.android.material.R.attr.colorSurface, 0xfffafafa));

        final LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView heading = text(getString(R.string.title_activity_settings), 28, colorOnSurface, true);
        content.addView(heading, margins(0, 4, 0, 4));
        final TextView intro = text(getString(R.string.settings_home_description), 14, colorOnSurfaceVariant, false);
        content.addView(intro, margins(0, 0, 0, 20));

        addCategory(content, R.string.settings_group_account,
                new SettingItem(R.drawable.ic_person_24dp, R.string.action_accounts,
                        R.string.manage_accounts_settings_summary, null, true));

        addCategory(content, R.string.settings_group_experience,
                new SettingItem(R.drawable.ic_touch_app_24dp, R.string.pref_title_interface,
                        R.string.settings_summary_interface, new InterfaceSettingsFragment()));

        addCategory(content, R.string.settings_group_privacy_security,
                new SettingItem(R.drawable.ic_security_24dp, R.string.pref_title_security,
                        R.string.settings_summary_security, new SecuritySettingsFragment()),
                new SettingItem(R.drawable.ic_privacy_tip_24dp, R.string.pref_privacy,
                        R.string.settings_summary_privacy, new PrivacySettingsFragment()),
                new SettingItem(R.drawable.ic_lightbulb_24dp, R.string.pref_presence_settings,
                        R.string.pref_presence_settings_summary, new AvailabilitySettingsFragment()));

        addCategory(content, R.string.settings_group_notifications_media,
                new SettingItem(R.drawable.ic_notifications_24dp, R.string.notifications,
                        R.string.settings_summary_notifications, new NotificationsSettingsFragment()),
                new SettingItem(R.drawable.ic_attachment_24dp, R.string.pref_attachments,
                        R.string.settings_summary_attachments, new AttachmentsSettingsFragment()));

        final SettingItem connection = new SettingItem(R.drawable.ic_settings_ethernet_24dp,
                R.string.pref_connection_options, R.string.pref_connection_summary_w_cd,
                new ConnectionSettingsFragment());
        if (ConnectionSettingsFragment.hideChannelDiscovery()) {
            connection.summary = R.string.pref_connection_summary;
        }
        final SettingItem backup = new SettingItem(R.drawable.ic_archive_24dp,
                R.string.backup_and_restore, R.string.settings_summary_backup,
                new BackupSettingsFragment());
        if (getString(R.string.default_push_server).length() > 0) {
            addCategory(content, R.string.settings_group_connection_data, connection, backup,
                    new SettingItem(R.drawable.ic_cloud_sync_24dp, R.string.unified_push_distributor,
                            R.string.unified_push_summary, new UpSettingsFragment()));
        } else {
            addCategory(content, R.string.settings_group_connection_data, connection, backup);
        }

        addCategory(content, R.string.settings_group_about,
                new SettingItem(R.drawable.ic_description_24dp,
                        R.string.title_activity_about_x, R.string.settings_about_summary, null, false, true));

        return scroll;
    }

    private android.content.Context requireViewContext() {
        return requireContext();
    }

    private void addCategory(LinearLayout parent, int title, SettingItem... items) {
        final var context = requireContext();
        final TextView categoryTitle = text(getString(title), 14, colorPrimary, true);
        categoryTitle.setLetterSpacing(0.015f);
        parent.addView(categoryTitle, margins(dp(2), 8, 0, 8));

        final MaterialCardView card = new MaterialCardView(context);
        card.setRadius(dp(20));
        card.setCardElevation(0);
        card.setCardBackgroundColor(colorSurface);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(colorOutline);
        card.setUseCompatPadding(false);

        final LinearLayout rows = new LinearLayout(context);
        rows.setOrientation(LinearLayout.VERTICAL);
        card.addView(rows, new MaterialCardView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < items.length; i++) {
            final SettingItem item = items[i];
            rows.addView(createRow(item));
            if (i < items.length - 1) {
                final View divider = new View(context);
                divider.setBackgroundColor(colorOutline);
                final LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
                dividerParams.setMargins(dp(68), 0, dp(16), 0);
                rows.addView(divider, dividerParams);
            }
        }
        parent.addView(card, margins(0, 0, 0, 8));
    }

    private View createRow(SettingItem item) {
        final var context = requireContext();
        final LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(16), dp(13), dp(14), dp(13));
        row.setMinimumHeight(dp(76));
        final TypedValue selectableBackground = new TypedValue();
        if (context.getTheme().resolveAttribute(
                android.R.attr.selectableItemBackground, selectableBackground, true)) {
            row.setBackgroundResource(selectableBackground.resourceId);
        }
        row.setClickable(true);
        row.setFocusable(true);
        row.setContentDescription(itemTitle(item));

        final ImageView icon = new ImageView(context);
        icon.setImageResource(item.icon);
        icon.setColorFilter(colorPrimary);
        final LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(24), dp(24));
        iconParams.setMargins(0, 0, dp(16), 0);
        row.addView(icon, iconParams);

        final LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setGravity(Gravity.CENTER_VERTICAL);
        final TextView title = text(itemTitle(item), 15, colorOnSurface, true);
        labels.addView(title);
        final TextView summary = text(getString(item.summary), 12, colorOnSurfaceVariant, false);
        summary.setMaxLines(2);
        summary.setEllipsize(android.text.TextUtils.TruncateAt.END);
        final LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = dp(3);
        labels.addView(summary, summaryParams);
        row.addView(labels, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        final ImageView arrow = new ImageView(context);
        arrow.setImageResource(R.drawable.ic_navigate_next_24dp);
        arrow.setColorFilter(colorOnSurfaceVariant);
        row.addView(arrow, new LinearLayout.LayoutParams(dp(20), dp(20)));

        row.setOnClickListener(v -> open(item));
        return row;
    }

    private String itemTitle(SettingItem item) {
        return item.about
                ? getString(R.string.title_activity_about_x, BuildConfig.APP_NAME)
                : getString(item.title);
    }

    private void open(SettingItem item) {
        if (item.manageAccounts) {
            AccountUtils.launchManageAccounts(requireActivity());
            return;
        }
        if (item.about) {
            startActivity(new Intent(requireContext(), AboutActivity.class));
            return;
        }
        if (item.fragment != null) {
            final String title = getString(item.title);
            requireActivity().setTitle(title);
            getParentFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.fragment_container, item.fragment)
                    .addToBackStack(title)
                    .commit();
        }
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        final TextView view = new TextView(requireContext());
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setIncludeFontPadding(false);
        return view;
    }

    private LinearLayout.LayoutParams margins(int left, int top, int right, int bottom) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(left, top, right, bottom);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onStart() {
        super.onStart();
        requireActivity().setTitle(R.string.title_activity_settings);
    }

    private static final class SettingItem {
        final int icon;
        final int title;
        int summary;
        final androidx.fragment.app.Fragment fragment;
        final boolean manageAccounts;
        final boolean about;

        SettingItem(int icon, int title, int summary, androidx.fragment.app.Fragment fragment) {
            this(icon, title, summary, fragment, false, false);
        }

        SettingItem(int icon, int title, int summary, androidx.fragment.app.Fragment fragment,
                boolean manageAccounts) {
            this(icon, title, summary, fragment, manageAccounts, false);
        }

        SettingItem(int icon, int title, int summary, androidx.fragment.app.Fragment fragment,
                boolean manageAccounts, boolean about) {
            this.icon = icon;
            this.title = title;
            this.summary = summary;
            this.fragment = fragment;
            this.manageAccounts = manageAccounts;
            this.about = about;
        }
    }
}
