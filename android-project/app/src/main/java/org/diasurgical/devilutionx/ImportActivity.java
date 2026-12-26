package org.diasurgical.devilutionx;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Shortcut trampoline that opens the Nightmare File Manager and immediately
 * launches the Android multi-file picker for MPQ / HSV / SV / INI files.
 */
public class ImportActivity extends Activity {
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		Intent intent = new Intent(this, DataActivity.class);
		intent.putExtra(DataActivity.EXTRA_OPEN_MANAGER, true);
		intent.putExtra(DataActivity.EXTRA_AUTO_PICKER, true);
		startActivity(intent);
		finish();
	}
}
