package eu.siacs.conversations.ui.fragment.settings;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.preference.PreferenceFragmentCompat;

import eu.siacs.conversations.R;

public class UpdatesSettingsFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences(
            @Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.preferences_updates, rootKey);
    }

    @Override
    public void onStart() {
        super.onStart();
        requireActivity().setTitle(R.string.updates_screen_title);
    }
}
